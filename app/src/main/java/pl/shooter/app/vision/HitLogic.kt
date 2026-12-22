package pl.shooter.app.vision

data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX get() = (left + right) / 2
    val centerY get() = (top + bottom) / 2
}

object HitLogic {
    /** Strefa celownika: środek kadru ± [zone] szerokości/wysokości. */
    const val ZONE = 0.15f

    /** Trafienie: środek kadru leży w ramce telefonu albo środek ramki leży w strefie celownika. */
    fun isHit(boxes: List<Box>, width: Int, height: Int, zone: Float = ZONE): Boolean {
        val cx = width / 2f
        val cy = height / 2f
        return boxes.any { b ->
            val framed = cx in b.left..b.right && cy in b.top..b.bottom
            val near = kotlin.math.abs(b.centerX - cx) <= zone * width && kotlin.math.abs(b.centerY - cy) <= zone * height
            framed || near
        }
    }
}
