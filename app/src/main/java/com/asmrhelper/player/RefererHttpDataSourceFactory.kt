package com.asmrhelper.player

import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource

/**
 * 为在线流请求注入 CDN 校验所需的 Referer 头。
 *
 * 网易云/QQ 的 CDN（music.126.net / *.qqmusic.qq.com 等）会校验 Referer，
 * 缺失时返回 403，导致「所有在线歌曲无法播放」。Media3 1.x 没有按 MediaItem
 * 设请求头的 API，只能在 HttpDataSource 层按 host 注入。本地 file:// 请求
 * 不经过 HttpDataSource，因此不受影响。
 *
 * @param baseFactory 已配置好 User-Agent 等全局默认头的底层工厂。
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class RefererHttpDataSourceFactory(
    private val baseFactory: DefaultHttpDataSource.Factory
) : HttpDataSource.Factory by baseFactory {

    override fun createDataSource(): HttpDataSource {
        val upstream = baseFactory.createDataSource()
        return object : HttpDataSource by upstream {
            private var original: DataSpec? = null
            private var cursor: BiliRange? = null

            override fun open(dataSpec: DataSpec): Long {
                val host = dataSpec.uri.host
                upstream.clearRequestProperty("Referer")
                upstream.clearRequestProperty("Range")
                if (!isBiliMedia(host) || dataSpec.httpMethod != DataSpec.HTTP_METHOD_GET) {
                    refererFor(host)?.let { upstream.setRequestProperty("Referer", it) }
                    return upstream.open(dataSpec)
                }
                upstream.setRequestProperty("Referer", "https://www.bilibili.com/")
                original = dataSpec
                val range = BiliRange(dataSpec.position, dataSpec.length)
                cursor = range
                nextChunk(range)
                return range.length
            }

            private fun nextChunk(range: BiliRange) {
                val builder = checkNotNull(original).buildUpon().setPosition(range.position)
                if (range.position == 0L) {
                    upstream.setRequestProperty("Range", range.header)
                    builder.setLength(androidx.media3.common.C.LENGTH_UNSET.toLong())
                } else {
                    upstream.clearRequestProperty("Range")
                    builder.setLength(range.requestSize)
                }
                val size = upstream.open(builder.build())
                when (upstream.responseCode) {
                    200 -> range.acceptFull(size)
                    206 -> range.accept(upstream.responseHeaders.entries.firstOrNull {
                        it.key.equals("Content-Range", ignoreCase = true)
                    }?.value?.firstOrNull())
                    else -> throw java.io.IOException("Unexpected media response")
                }
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                val range = cursor ?: return upstream.read(buffer, offset, length)
                if (length == 0) return 0
                if (range.done) return -1
                if (range.remaining == 0L) {
                    upstream.close()
                    nextChunk(range)
                }
                val count = upstream.read(buffer, offset, minOf(range.remaining, length.toLong()).toInt())
                range.advance(count)
                return count
            }

            override fun close() {
                cursor = null
                original = null
                upstream.close()
            }
        }
    }

    private fun refererFor(host: String?): String? = when {
        host == null -> null
        host == "music.126.net" || host.endsWith(".music.126.net") -> "https://music.163.com"
        host == "y.qq.com" || host.endsWith(".y.qq.com") ||
            host.endsWith(".qqmusic.qq.com") || host.endsWith(".tc.qq.com") -> "https://y.qq.com/"
        else -> null
    }
}
