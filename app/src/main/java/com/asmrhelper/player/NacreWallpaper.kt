package com.asmrhelper.player

import android.app.KeyguardManager
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.*
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import coil.Coil
import coil.request.ImageRequest
import com.asmrhelper.domain.model.PlayerState
import com.asmrhelper.util.embeddedArtwork
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

/** No player, playback service or polling is started by binding the wallpaper. */
internal object WallpaperTrack {
    data class Art(val remote:String?,val local:String?)
    val active = MutableStateFlow<Art?>(null)
    private var last: com.asmrhelper.domain.model.Audio? = null
    fun post(state:PlayerState?) {
        val audio = state?.currentAudio?.takeIf {
            state.isPlaying && !state.isPrivacyMode && it.sourceId!="xima"
        }
        if (audio===last) return
        last=audio
        active.value=audio?.let { Art(it.coverUrl?.takeIf(String::isNotBlank),
            it.filePath.takeUnless { p -> p.isBlank() || p.startsWith("http",true) }) }
    }
}

internal fun canPaintAlbum(preview:Boolean,lockOnly:Boolean,includesLock:Boolean,locked:Boolean,
                           enabled:Boolean,visibleInfo:Boolean) =
    enabled && visibleInfo && (preview || lockOnly || (includesLock && locked))

class NacreWallpaper : WallpaperService() {
    override fun onCreateEngine():Engine = CoverEngine()

    private inner class CoverEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val prefs = getSharedPreferences("asmr_settings",MODE_PRIVATE)
        private val scope = CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
        private var drawing:Job?=null
        private var ready=false
        private var visible=false
        private var shown:Bitmap?=null
        private var showingAlbum=false
        private val changes=object:BroadcastReceiver() {
            override fun onReceive(context:Context,intent:Intent) { refresh() }
        }

        override fun onCreate(holder:SurfaceHolder) {
            super.onCreate(holder)
            setTouchEventsEnabled(false)
            setOffsetNotificationsEnabled(false)
            prefs.registerOnSharedPreferenceChangeListener(this)
            ContextCompat.registerReceiver(this@NacreWallpaper,changes,IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },ContextCompat.RECEIVER_NOT_EXPORTED)
            scope.launch { WallpaperTrack.active.collect { refresh() } }
        }

        override fun onSharedPreferenceChanged(p:SharedPreferences,key:String?) {
            if (key==null || key.startsWith("wall_") || key=="show_on_lockscreen" || key=="privacy_mode") refresh()
        }

        override fun onSurfaceChanged(holder:SurfaceHolder,format:Int,width:Int,height:Int) {
            super.onSurfaceChanged(holder,format,width,height)
            ready=width>0 && height>0
            if (ready) { paintFrame();refresh() }
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            paintFrame()
        }

        override fun onVisibilityChanged(visible:Boolean) {
            this.visible=visible
            refresh()
        }

        override fun onSurfaceDestroyed(holder:SurfaceHolder) {
            ready=false
            drawing?.cancel()
            shown=null
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            ready=false
            scope.cancel()
            shown=null
            prefs.unregisterOnSharedPreferenceChangeListener(this)
            unregisterReceiver(changes)
            super.onDestroy()
        }

        private fun albumAllowed():Boolean {
            val flags=if(Build.VERSION.SDK_INT>=34) wallpaperFlags else
                WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM
            val locked=getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==true
            return canPaintAlbum(isPreview,flags==WallpaperManager.FLAG_LOCK,
                (flags and WallpaperManager.FLAG_LOCK)!=0,locked,prefs.getBoolean("wall_follow",false),
                prefs.getBoolean("show_on_lockscreen",false) && !prefs.getBoolean("privacy_mode",false))
        }

        private fun refresh() {
            drawing?.cancel()
            if (!ready || !visible) { shown=null;showingAlbum=false;return }
            val art=if (albumAllowed()) WallpaperTrack.active.value else null
            val uri=prefs.getString("wall_photo",null)
            if (art==null && (showingAlbum || uri==null)) {
                shown=null
                showingAlbum=false
                paintFrame()
            }
            drawing=scope.launch {
                val image=withContext(Dispatchers.IO) {
                    val cover=art?.remote?.let { load(it) } ?: art?.local?.let {
                        runCatching { embeddedArtwork(this@NacreWallpaper,it,1280) }.getOrNull()
                    }
                    cover ?: uri?.let { load(it) }
                }
                if (art!=null && !albumAllowed()) { shown=null;paintFrame();return@launch }
                showingAlbum=art!=null
                shown=image
                paintFrame()
            }
        }

        private suspend fun load(location:String):Bitmap? {
            val request=ImageRequest.Builder(this@NacreWallpaper).data(location)
                .size(1080,1440).scale(coil.size.Scale.FIT).allowHardware(false)
                .memoryCachePolicy(coil.request.CachePolicy.DISABLED).build()
            return Coil.imageLoader(this@NacreWallpaper).execute(request).drawable?.toBitmap()
        }

        private fun paintFrame() {
            if (!ready || !surfaceHolder.surface.isValid) return
            val canvas=runCatching { surfaceHolder.lockCanvas() }.getOrNull() ?: return
            try {
                val w=canvas.width.toFloat()
                val h=canvas.height.toFloat()
                canvas.drawColor(0xFF182334.toInt())
                val image=if (showingAlbum && !albumAllowed()) null else shown
                if (image!=null && !image.isRecycled) {
                    val scale=maxOf(w/image.width,h/image.height)
                    val dx=(w-image.width*scale)/2
                    val dy=(h-image.height*scale)/2
                    canvas.drawBitmap(image,null,RectF(dx,dy,w-dx,h-dy),Paint(Paint.FILTER_BITMAP_FLAG))
                }
                val dim=prefs.getInt("wall_dim",30).coerceIn(0,80)
                canvas.drawARGB(dim*255/100,0,0,0)
            } finally { surfaceHolder.unlockCanvasAndPost(canvas) }
        }
    }
}
