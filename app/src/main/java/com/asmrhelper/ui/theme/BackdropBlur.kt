package com.asmrhelper.ui.theme

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * Full-bleed images only. Measure the image and its blur layer at one third
 * resolution, then enlarge the filtered result. Foreground artwork stays sharp.
 */
internal fun Modifier.backdropBlur(radius: Dp): Modifier {
    if (Build.VERSION.SDK_INT < 31) return this
    return layout { measurable, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight || w < 3 || h < 3) {
            val p = measurable.measure(constraints)
            layout(p.width,p.height) { p.place(0,0) }
        } else {
            val p = measurable.measure(Constraints.fixed(w/3,h/3))
            layout(w,h) {
                p.placeWithLayer(0,0) {
                    transformOrigin = TransformOrigin(0f,0f)
                    scaleX=w.toFloat()/p.width
                    scaleY=h.toFloat()/p.height
                }
            }
        }
    }.blur(radius/3f)
}
