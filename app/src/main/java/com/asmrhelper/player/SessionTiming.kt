package com.asmrhelper.player

/** SystemUI extrapolates position between state changes. Only repair visible drift. */
internal class SessionTiming {
    private var stamp = -1L
    private var position = 0L
    private var speed = 0f

    fun update(now:Long, progress:Long, rate:Float, force:Boolean):Boolean {
        val elapsed = now-stamp
        val delta = progress-position-(elapsed*speed).toLong()
        if (!force && stamp>=0 && speed==rate && delta in -750L..750L &&
            (rate==0f && position==progress || rate!=0f && elapsed in 0L..9999L)) return false
        stamp=now
        position=progress
        speed=rate
        return true
    }
}
