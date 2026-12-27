package com.asmrhelper.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri

/** Local files and Android document URIs only. Call on an IO worker. */
internal fun embeddedArtwork(context: Context, path: String, limit: Int): Bitmap? {
    if (path.isBlank() || path.startsWith("http",ignoreCase=true)) return null
    val reader = MediaMetadataRetriever()
    val data = try {
        when {
            path.startsWith("content://") -> reader.setDataSource(context, Uri.parse(path))
            path.startsWith("file:") -> reader.setDataSource(Uri.parse(path).path ?: return null)
            else -> reader.setDataSource(path)
        }
        reader.embeddedPicture ?: return null
    } finally {
        runCatching { reader.release() }
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds=true }
    BitmapFactory.decodeByteArray(data,0,data.size,options)
    val longest = maxOf(options.outWidth,options.outHeight)
    if (longest <= 0) return null
    options.inJustDecodeBounds=false
    options.inSampleSize=1
    while (longest/options.inSampleSize > limit) options.inSampleSize *= 2
    return BitmapFactory.decodeByteArray(data,0,data.size,options)
}
