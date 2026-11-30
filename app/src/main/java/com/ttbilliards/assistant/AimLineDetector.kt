package com.ttbilliards.assistant

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.sqrt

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

        // 球桌中央区域，按屏幕比例定位
        val left = (w * 0.24f).toInt()
        val right = (w * 0.82f).toInt()
        val top = (h * 0.36f).toInt()
        val bottom = (h * 0.82f).toInt()

        // 寻找母球附近的白色短虚线
        val cx = (w * 0.42f).toInt()
        val cy = (h * 0.47f).toInt()

        var bestScore = 0
        var bestX = 0
        var bestY = 0

        for (y in top until bottom step 2) {
            for (x in left until right step 2) {
                val color = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(color)
                val g = android.graphics.Color.green(color)
                val b = android.graphics.Color.blue(color)

                val brightness = (r + g + b) / 3
                val white = brightness > 190 &&
                    abs(r - g) < 45 &&
                    abs(g - b) < 45

                if (!white) continue

                val distance = sqrt(
                    ((x - cx) * (x - cx) +
                     (y - cy) * (y - cy)).toFloat()
                )

                if (distance > w * 0.24f) continue

                val score = (255 - abs(brightness - 230)) -
                    (distance / 8).toInt()

                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        // 尚未找到可靠的虚线方向时，不绘制错误辅助线
        if (bestScore < 20) return null

        return null
    }
}
