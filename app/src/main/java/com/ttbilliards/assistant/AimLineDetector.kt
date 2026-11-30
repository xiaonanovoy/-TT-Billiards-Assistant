
package com.ttbilliards.assistant

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.*

data class AimLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float
)

object AimLineDetector {

    private data class Result(
        val angle: Double,
        val score: Int
    )

    fun detect(bitmap: Bitmap): AimLine? {
        val w = bitmap.width
        val h = bitmap.height

        // 按之前提供的游戏截图进行初步定位
        val cx = w * 0.424f
        val cy = h * 0.474f
        val scale = w / 691f

        val minRadius = (25 * scale).toInt().coerceAtLeast(8)
        val maxRadius = (210 * scale).toInt().coerceAtLeast(40)

        var best: Result? = null

        // 搜索360度方向
        for (degree in 0 until 360 step 1) {
            val a = Math.toRadians(degree.toDouble())
            val dx = cos(a)
            val dy = sin(a)

            var runs = 0
            var currentRun = 0
            var longestRun = 0
            var shortRunScore = 0
            var previousWhite = false
            var gap = 0
            var validGaps = 0

            var r = minRadius
            while (r <= maxRadius) {
                var found = false

                // 横向检查几像素，容忍细线偏移
                for (offset in -2..2) {
                    val x = (cx + dx * r - dy * offset * scale).toInt()
                    val y = (cy + dy * r + dx * offset * scale).toInt()

                    if (x in 0 until w && y in 0 until h) {
                        val c = bitmap.getPixel(x, y)
                        val red = Color.red(c)
                        val green = Color.green(c)
                        val blue = Color.blue(c)

                        if (red > 175 && green > 175 && blue > 175 &&
                            abs(red - green) < 55 &&
                            abs(green - blue) < 55
                        ) {
                            found = true
                            break
                        }
                    }
                }

                if (found) {
                    if (!previousWhite && gap in 3..35) {
                        validGaps++
                    }
                    currentRun++
                    gap = 0
                } else {
                    if (previousWhite && currentRun > 0) {
                        runs++
                        longestRun = max(longestRun, currentRun)

                        if (currentRun in 2..18) {
                            shortRunScore += 10
                        } else if (currentRun > 30) {
                            shortRunScore -= 25
                        }
                    }
                    currentRun = 0
                    gap++
                }

                previousWhite = found
                r += 2
            }

            if (currentRun > 0) {
                runs++
                longestRun = max(longestRun, currentRun)
                if (currentRun in 2..18) {
                    shortRunScore += 10
                }
            }

            // 多段短线和间隔越明显，得分越高
            val score = shortRunScore + validGaps * 8 + runs * 3 -
                if (longestRun > 35) 60 else 0

            if (runs >= 2 && validGaps >= 1 &&
                (best == null || score > best!!.score)
            ) {
                best = Result(a, score)
            }
        }

        val result = best ?: return null
        if (result.score < 25) return null

        val dx = cos(result.angle).toFloat()
        val dy = sin(result.angle).toFloat()

        // 球桌边界，按屏幕比例估算
        val left = w * 0.195f
        val right = w * 0.81f
        val top = h * 0.31f
        val bottom = h * 0.81f

        var distance = Float.MAX_VALUE

        if (dx > 0) distance = min(distance, (right - cx) / dx)
        if (dx < 0) distance = min(distance, (left - cx) / dx)
        if (dy > 0) distance = min(distance, (bottom - cy) / dy)
        if (dy < 0) distance = min(distance, (top - cy) / dy)

        if (!distance.isFinite() || distance <= 0) return null

        return AimLine(
            cx,
            cy,
            cx + dx * distance,
            cy + dy * distance
        )
    }
}
