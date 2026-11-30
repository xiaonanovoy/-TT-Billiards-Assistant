
package com.ttbilliards.assistant

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class AimLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float
)

object AimLineDetector {

    private data class Candidate(
        val angle: Double,
        val score: Int
    )

    fun detect(bitmap: Bitmap): AimLine? {
        val w = bitmap.width
        val h = bitmap.height

        if (w < 100 || h < 100) return null

        // 根据之前提供的游戏截图初步定位母球
        val cx = w * 0.424
        val cy = h * 0.474

        val scale = w / 691.0

        // 搜索范围：从母球附近向外
        val minRadius = (25 * scale).toInt().coerceAtLeast(8)
        val maxRadius = (210 * scale).toInt().coerceAtLeast(40)

        var best: Candidate? = null

        // 搜索各个方向
        for (degree in 0 until 360) {
            val angle = Math.toRadians(degree.toDouble())
            val dx = cos(angle)
            val dy = sin(angle)

            var runs = 0
            var gaps = 0
            var shortSegments = 0
            var longSegments = 0
            var currentRun = 0
            var currentGap = 0
            var totalWhite = 0

            fun finishRun() {
                if (currentRun > 0) {
                    runs++
                    totalWhite += currentRun

                    if (currentRun in 2..18) {
                        shortSegments++
                    } else if (currentRun > 28) {
                        longSegments++
                    }
                }
                currentRun = 0
            }

            fun finishGap() {
                if (currentGap in 3..35) {
                    gaps++
                }
                currentGap = 0
            }

            var radius = minRadius

            while (radius <= maxRadius) {
                var whiteFound = false

                // 检查线段附近的多个像素，容忍轻微偏移
                for (offset in -2..2) {
                    val px = (
                        cx + dx * radius -
                            dy * offset * scale
                    ).toInt()

                    val py = (
                        cy + dy * radius +
                            dx * offset * scale
                    ).toInt()

                    if (px !in 0 until w || py !in 0 until h) {
                        continue
                    }

                    val color = bitmap.getPixel(px, py)
                    val red = Color.red(color)
                    val green = Color.green(color)
                    val blue = Color.blue(color)

                    val isWhite =
                        red > 180 &&
                        green > 180 &&
                        blue > 180 &&
                        abs(red - green) < 50 &&
                        abs(green - blue) < 50

                    if (isWhite) {
                        whiteFound = true
                        break
                    }
                }

                if (whiteFound) {
                    if (currentGap > 0) {
                        finishGap()
                    }
                    currentRun++
                } else {
                    if (currentRun > 0) {
                        finishRun()
                    }
                    currentGap++
                }

                radius += 2
            }

            finishRun()

            val score =
                shortSegments * 12 +
                gaps * 9 +
                min(totalWhite, 100) / 5 -
                longSegments * 25

            // 至少需要两段短线和一个间隔
            if (shortSegments >= 2 && gaps >= 1) {
                if (best == null || score > best.score) {
                    best = Candidate(angle, score)
                }
            }
        }

        val result = best ?: return null

        // 置信度不足时不画线，避免错误方向
        if (result.score < 30) return null

        val dx = cos(result.angle)
        val dy = sin(result.angle)

        // 球桌边缘的初步比例范围
        val left = w * 0.195
        val right = w * 0.81
        val top = h * 0.31
        val bottom = h * 0.81

        var distance = Double.POSITIVE_INFINITY

        if (dx > 0.0001) {
            distance = min(distance, (right - cx) / dx)
        }

        if (dx < -0.0001) {
            distance = min(distance, (left - cx) / dx)
        }

        if (dy > 0.0001) {
            distance = min(distance, (bottom - cy) / dy)
        }

        if (dy < -0.0001) {
            distance = min(distance, (top - cy) / dy)
        }

        if (!distance.isFinite() || distance <= 0) {
            return null
        }

        val endX = cx + dx * distance
        val endY = cy + dy * distance

        return AimLine(
            startX = cx.toFloat(),
            startY = cy.toFloat(),
            endX = endX.toFloat(),
            endY = endY.toFloat()
        )
    }
}
