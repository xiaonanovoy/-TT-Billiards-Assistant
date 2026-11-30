
package com.ttbilliards.assistant

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.roundToInt

data class AimLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float
)

object AimLineDetector {

    private data class Point(
        val x: Int,
        val y: Int
    )

    fun detect(bitmap: Bitmap): AimLine? {
        val width = bitmap.width
        val height = bitmap.height

        // 只分析球桌大致所在区域
        val left = (width * 0.18f).toInt()
        val right = (width * 0.82f).toInt()
        val top = (height * 0.30f).toInt()
        val bottom = (height * 0.82f).toInt()

        val points = ArrayList<Point>()

        // 缩小采样量，减少手机运算负担
        for (y in top until bottom step 3) {
            for (x in left until right step 3) {
                val color = bitmap.getPixel(x, y)

                val r = Color.red(color)
                val g = Color.green(color)
                val b = Color.blue(color)

                val isWhite =
                    r > 205 &&
                    g > 205 &&
                    b > 205 &&
                    kotlin.math.abs(r - g) < 35 &&
                    kotlin.math.abs(g - b) < 35

                if (isWhite) {
                    points.add(Point(x, y))
                }
            }
        }

        if (points.size < 20) return null

        // 霍夫直线投票
        val diagonal = sqrt(
            (width * width + height * height).toDouble()
        ).toInt()

        val rhoMax = diagonal
        val rhoCount = rhoMax * 2 + 1

        val angles = 180
        val accumulator = Array(angles) {
            IntArray(rhoCount)
        }

        val cosTable = DoubleArray(angles)
        val sinTable = DoubleArray(angles)

        for (a in 0 until angles) {
            val theta = a * PI / 180.0
            cosTable[a] = cos(theta)
            sinTable[a] = sin(theta)
        }

        // 每个白色像素为可能的直线投票
        for (point in points) {
            for (a in 0 until angles) {
                val rho = (
                    point.x * cosTable[a] +
                    point.y * sinTable[a]
                ).roundToInt()

                val index = rho + rhoMax

                if (index in 0 until rhoCount) {
                    accumulator[a][index]++
                }
            }
        }

        // 找出得票最多的直线
        var bestAngle = -1
        var bestRho = 0
        var bestVotes = 0

        for (a in 0 until angles) {
            for (r in 0 until rhoCount) {
                if (accumulator[a][r] > bestVotes) {
                    bestVotes = accumulator[a][r]
                    bestAngle = a
                    bestRho = r - rhoMax
                }
            }
        }

        if (bestAngle < 0 || bestVotes < 12) return null

        val c = cosTable[bestAngle]
        val s = sinTable[bestAngle]

        // 收集距离最佳直线较近的白色像素
        val inliers = points.filter { point ->
            val distance = kotlin.math.abs(
                point.x * c + point.y * s - bestRho
            )
            distance < 5.0
        }

        if (inliers.size < 12) return null

        // 计算直线方向上的两个端点
        val dx = -s
        val dy = c

        val projections = inliers.map { point ->
            point.x * dx + point.y * dy
        }

        val minProjection = projections.minOrNull() ?: return null
        val maxProjection = projections.maxOrNull() ?: return null

        if (maxProjection - minProjection < 35) return null

        val centerX = bestRho * c
        val centerY = bestRho * s

        return AimLine(
            (centerX + dx * minProjection).toFloat(),
            (centerY + dy * minProjection).toFloat(),
            (centerX + dx * maxProjection).toFloat(),
            (centerY + dy * maxProjection).toFloat()
        )
    }
}
