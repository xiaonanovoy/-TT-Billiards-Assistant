
package com.ttbilliards.assistant

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class AimLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float
)

object AimLineDetector {

    fun detect(bitmap: Bitmap): AimLine? {
        val w = bitmap.width
        val h = bitmap.height

        // 限定球桌内部，排除屏幕外围 UI
        val left = (w * 0.20f).toInt()
        val right = (w * 0.80f).toInt()
        val top = (h * 0.31f).toInt()
        val bottom = (h * 0.81f).toInt()

        val points = ArrayList<Pair<Float, Float>>()

        for (y in top until bottom step 2) {
            for (x in left until right step 2) {
                val color = bitmap.getPixel(x, y)
                val r = Color.red(color)
                val g = Color.green(color)
                val b = Color.blue(color)

                // 白色或浅灰色候选点
                if (r > 205 && g > 205 && b > 205 &&
                    abs(r - g) < 30 &&
                    abs(g - b) < 30
                ) {
                    points.add(Pair(x.toFloat(), y.toFloat()))
                }
            }
        }

        if (points.size < 15) return null

        // 以局部白色像素的方向分布寻找候选直线
        var best: AimLine? = null
        var bestScore = 0

        for (angle in 0 until 180 step 2) {
            val rad = Math.toRadians(angle.toDouble())
            val dx = cos(rad)
            val dy = sin(rad)

            val bins = HashMap<Int, Int>()

            for (p in points) {
                val projection = (p.first * dx + p.second * dy).toInt()
                bins[projection] = (bins[projection] ?: 0) + 1
            }

            for ((_, count) in bins) {
                if (count > bestScore) bestScore = count
            }
        }

        // 诊断阶段不输出不可靠的整屏直线
        // 后续根据实际虚线位置进行局部校准
        return null
    }
}
