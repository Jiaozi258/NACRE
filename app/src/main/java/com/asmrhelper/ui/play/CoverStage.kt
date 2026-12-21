package com.asmrhelper.ui.play

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14.*
import android.opengl.GLES20.*
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.*

internal val LocalCoverPlayer = staticCompositionLocalOf<PlayViewModel?> { null }

@Composable
internal fun CoverStage(source: Bitmap, style: CoverEdition) {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    if (!lifecycle.isAtLeast(Lifecycle.State.RESUMED)) return
    val player = LocalCoverPlayer.current
    val ctx = LocalContext.current
    val low = remember(ctx) { ctx.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true }
    val cap = if (low) 384 else 640
    key(source, style) {
        if (style.reactive && player != null) {
            DisposableEffect(player) {
                player.coverMeter(true)
                onDispose { player.coverMeter(false) }
            }
        }
        Box(Modifier.fillMaxSize().clipToBounds()) {
            AndroidView(
                factory = { c -> SleeveView(c).apply { bind(source, style, player, low) } },
                modifier = Modifier.layout { measurable, bounds ->
                    val side = bounds.maxWidth.coerceIn(1, cap)
                    val tile = measurable.measure(Constraints.fixed(side, side))
                    layout(bounds.maxWidth, bounds.maxHeight) {
                        tile.placeWithLayer(0, 0) {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = bounds.maxWidth.toFloat() / side
                            scaleY = scaleX
                        }
                    }
                },
                onRelease = { it.release() },
                update = {}
            )
        }
    }
}

/** TextureView keeps clipping, vinyl rotation and player gestures in the same composition.
 *  The ordinary Coil image stays below it until there is a successful buffer swap. */
private class SleeveView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private var worker: CoverWorker? = null
    private var session: ((SurfaceTexture) -> CoverWorker)? = null
    init {
        isOpaque = false
        surfaceTextureListener = this
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun bind(cover: Bitmap, style: CoverEdition, player: PlayViewModel?, low: Boolean) {
        val app = context.applicationContext
        session = { surface ->
            CoverWorker(app, cover, style, surface, low, player) { failed ->
                post { if (worker === failed) alpha = 0f }
            }
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, w: Int, h: Int) {
        worker?.end {}
        // Keep drawing until TextureView latches its first frame, even with 8-bit alpha.
        alpha = .01f
        worker = session?.invoke(surface)?.also { it.start() }
    }
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, w: Int, h: Int) = Unit
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        if (worker?.visible == true && alpha < 1f) alpha = 1f
    }
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        val old = worker ?: return true
        worker = null
        old.end { surface.release() }
        return false
    }
    fun release() {
        session = null
        worker?.end {}
        worker = null
    }
}

private class CoverWorker(
    private val app: Context, private val cover: Bitmap, private val style: CoverEdition,
    private val surface: SurfaceTexture, private val low: Boolean, private val player: PlayViewModel?,
    private val failed: (CoverWorker) -> Unit
) : Runnable {
    private val thread = HandlerThread("Nacre-cover")
    private lateinit var queue: Handler
    @Volatile private var closed = false
    @Volatile var visible = false
        private set
    private var display = EGL_NO_DISPLAY
    private var window = EGL_NO_SURFACE
    private var context = EGL_NO_CONTEXT
    private var program = 0
    private var clock = 0
    private var sound = 0
    private var layer = -1
    private var count = 0
    private var startTime = 0L
    private val bands = FloatArray(3)
    private val screen = IntArray(2)
    private var interval = if (low) 50L else 33L

    fun start() {
        thread.start()
        queue = Handler(thread.looper)
        queue.postDelayed(this, 90L)
    }
    fun end(after: () -> Unit) {
        closed = true
        queue.removeCallbacks(this)
        if (!queue.post { dispose(); after(); thread.quitSafely() }) after()
    }

    override fun run() {
        if (closed) return
        try {
            if (program == 0) {
                if (cover.isRecycled || !SleeveCheck.accepts(style, cover)) {
                    failed(this)
                    return
                }
                if (closed) return
                prepare()
                startTime = SystemClock.uptimeMillis()
            }
            if (closed) return
            val now = SystemClock.uptimeMillis()
            eglQuerySurface(display, window, EGL_WIDTH, screen, 0)
            eglQuerySurface(display, window, EGL_HEIGHT, screen, 1)
            glViewport(0, 0, screen[0], screen[1])
            val energy = if (style.reactive) player?.meterFrames?.value?.energy else null
            for (i in bands.indices) {
                val level = ((energy?.getOrNull(i) ?: 0f) * 2.4f).coerceIn(0f, 1f)
                bands[i] += (level - bands[i]) * if (level > bands[i]) .65f else .15f
            }
            glUniform3fv(sound, 1, bands, 0)
            glUniform1f(clock, ((now-startTime) % 3600000L) * .001f)
            if (style.sculpted) glClear(GL_DEPTH_BUFFER_BIT)
            glUniform1i(layer, 0)
            glDrawArrays(GL_TRIANGLES, 0, 6)
            if (count > 0) {
                for (pass in (if (style == CoverEdition.DIVER) 3 else 2)..3) {
                    glUniform1i(layer, pass)
                    glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_SHORT, 0)
                }
            }
            check(glGetError() == GL_NO_ERROR)
            visible = true
            check(eglSwapBuffers(display, window))
            val elapsed = SystemClock.uptimeMillis() - now
            if (elapsed > 45) interval = 50L
            if (!closed) queue.postDelayed(this, max(3L, interval - elapsed))
        } catch (failure: Exception) {
            visible = false
            if (!closed) {
                Log.w("CoverStage", "Static fallback for sleeve " + style.id, failure)
                failed(this)
            }
            dispose()
        }
    }
    private fun dispose() {
        if (display == EGL_NO_DISPLAY) return
        eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT)
        if (window != EGL_NO_SURFACE) eglDestroySurface(display, window)
        if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context)
        eglTerminate(display)
        eglReleaseThread()
        display = EGL_NO_DISPLAY
    }
    private fun asset(name: String) = app.assets.open("coverfx/$name").bufferedReader().use { it.readText().replace("\r\n", "\n") }

    private fun prepare() {
        display = eglGetDisplay(EGL_DEFAULT_DISPLAY)
        check(eglInitialize(display, null, 0, null, 0))
        val attrib = intArrayOf(EGL_SURFACE_TYPE,EGL_WINDOW_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,
            EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_ALPHA_SIZE,8,
            EGL_DEPTH_SIZE,if (style.sculpted) 16 else 0,EGL_NONE)
        val configs = arrayOfNulls<android.opengl.EGLConfig>(1)
        check(eglChooseConfig(display, attrib, 0, configs, 0, 1, screen, 0) && screen[0] > 0)
        context = eglCreateContext(display, configs[0], EGL_NO_CONTEXT, intArrayOf(EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE), 0)
        window = eglCreateWindowSurface(display, configs[0], surface, intArrayOf(EGL_NONE), 0)
        check(eglMakeCurrent(display, window, window, context))
        if (closed) return
        val fs = if (style.sculpted) "#define MODEL " + style.id + "\n" + asset("sculpt.frag")
        else {
            val body = asset("materials.glsl").substringAfter("// @"+style.id+"\n","").substringBefore("// @")
            check(body.isNotBlank())
            asset("paper.frag").replace("/*material*/", body)
        }
        val vs = if (style.sculpted) "#define MODEL " + style.id + "\n" + asset("sculpt.vert") else asset("paper.vert")
        program = glCreateProgram()
        fun attach(type: Int, source: String) {
            val shader = glCreateShader(type)
            glShaderSource(shader, source)
            glCompileShader(shader)
            glGetShaderiv(shader, GL_COMPILE_STATUS, screen, 0)
            check(screen[0] != 0) { glGetShaderInfoLog(shader) }
            glAttachShader(program, shader)
            glDeleteShader(shader)
        }
        attach(GL_VERTEX_SHADER, vs)
        attach(GL_FRAGMENT_SHADER, fs)
        glBindAttribLocation(program, 0, "pos")
        glBindAttribLocation(program, 1, "normal")
        glLinkProgram(program)
        glGetProgramiv(program, GL_LINK_STATUS, screen, 0)
        check(screen[0] != 0) { glGetProgramInfoLog(program) }
        glUseProgram(program)
        clock = glGetUniformLocation(program, "time")
        sound = glGetUniformLocation(program, "energy")
        glGenTextures(1,screen,0)
        glBindTexture(GL_TEXTURE_2D,screen[0])
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE)
        val side = min(cover.width, if (low) 384 else 768)
        val scaled = Bitmap.createScaledBitmap(cover,side,side,true)
        val texture = if (scaled.config == Bitmap.Config.ARGB_8888) scaled else scaled.copy(Bitmap.Config.ARGB_8888, false)
        GLUtils.texImage2D(GL_TEXTURE_2D,0,texture,0)
        if (closed) return
        val mesh = SleeveMesh.create(style)
        val stride = 6 * 4
        glGenBuffers(2,screen,0)
        glBindBuffer(GL_ARRAY_BUFFER, screen[0])
        glBufferData(GL_ARRAY_BUFFER, mesh.vertices.remaining()*4, mesh.vertices, GL_STATIC_DRAW)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0,3,GL_FLOAT,false,stride,0)
        if (style.sculpted) {
            layer = glGetUniformLocation(program,"layer")
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_BLEND)
            glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA)
            glEnableVertexAttribArray(1)
            glVertexAttribPointer(1,3,GL_FLOAT,false,stride,12)
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,screen[1])
            count = mesh.indices.remaining()
            glBufferData(GL_ELEMENT_ARRAY_BUFFER,count*2,mesh.indices,GL_STATIC_DRAW)
            glUniform1f(glGetUniformLocation(program,"cool"), if (SleeveCheck.cool(cover)) 1f else 0f)
        }
    }
}
