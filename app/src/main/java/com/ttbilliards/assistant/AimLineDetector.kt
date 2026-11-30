
package com.ttbilliards.assistant

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class AimLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float
)

object AimLineDetector {

    private data class Ball(
        val x: Double,
        val y: Double,
        val radius: Double
    )

    private data class Direction(
        val angle: Double,
        val score: Int
    )

    private var previousAngle: Double? = null
    private var previousX: Double? = null
    private var previousY: Double? = null

    private fun isWhite(bitmap: Bitmap, x: Int, y: Int): Boolean {
        if (x !in 0 until bitmap.width || y !in 0 until bitmap.height) {
            return false
        }

        val c = bitmap.getPixel(x, y)
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)

        return r > 205 && g > 205 && b > 205 &&
            abs(r - g) < 38 &&
            abs(g - b) < 38
    }

    fun detect(bitmap: Bitmap): AimLine? {
        val w = bitmap.width
        val h = bitmap.height

        if (w < 100 || h < 100) return null

        val step = 3
        val gw = w / step
        val gh = h / step

        val visited = BooleanArray(gw * gh)
        val queue = IntArray(gw * gh)
        val balls = ArrayList<Ball>()

        val left = (gw * 0.195).toInt()
        val right = (gw * 0.81).toInt()
        val top = (gh * 0.31).toInt()
        val bottom = (gh * 0.81).toInt()

        for (y in top until bottom) {
            for (x in left until right) {
                val index = y * gw + x

                if (visited[index]) continue

                val px = x * step
                val py = y * step

                if (!isWhite(bitmap, px, py)) {
                    visited[index] = true
                    continue
                }

                var head = 0
                var tail = 0
                queue[tail++] = index
                visited[index] = true

                var minX = x
                var maxX = x
                var minY = y
                var maxY = y
                var sumX = 0.0
                var sumY = 0.0
                var count = 0

                while (head < tail) {
                    val current = queue[head++]
                    val cx = current % gw
                    val cy = current / gw

                    count++
                    sumX += cx
                    sumY += cy

                    minX = min(minX, cx)
                    maxX = max(maxX, cx)
                    minY = min(minY, cy)
                    maxY = max(maxY, cy)

                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue

                            val nx = cx + dx
                            val ny = cy + dy

                            if (nx !in left until right ||
                                ny !in top until bottom) continue

                            val ni = ny * gw + nx
                            if (visited[ni]) continue

                            visited[ni] = true

                            if (isWhite(bitmap, nx * step, ny * step)) {
                                queue[tail++] = ni
                            }
                        }
                    }
                }

                val bw = maxX - minX + 1
                val bh = maxY - minY + 1
                val ratio = bw.toDouble() / max(1, bh)

                if (count in 12..350 &&
                    bw in 4..24 &&
                    bh in 4..24 &&
                    ratio in 0.65..1.5
                ) {
                    balls.add(
                        Ball(
                            sumX / count * step,
                            sumY / count * step,
                            (bw + bh) * step / 4.0
                        )
                    )
                }
            }
        }

        if (balls.isEmpty()) return null

        var bestBall: Ball? = null
        var bestDirection: Direction? = null

        for (ball in balls) {
            for (degree in 0 until 360 step 2) {
                val angle = Math.toRadians(degree.toDouble())
                val dx = cos(angle)
                val dy = sin(angle)

                var run = 0
                var bestRun = 0

                val start = (ball.radius + 3).toInt()
                val end = (ball.radius + w * 0.16).toInt()

                for (distance in start..end step 2) {
                    var found = false

                    for (offset in -2..2) {
                        val px = (
                            ball.x + dx * distance -
                                dy * offset * step
                            ).toInt()

                        val py = (
                            ball.y + dy * distance +
                                dx * offset * step
                            ).toInt()

                        if (isWhite(bitmap, px, py)) {
                            found = true
                            break
                        }
                    }

                    if (found) {
                        run++
                        bestRun = max(bestRun, run)
                    } else {
                        run = 0
                    }
                }

                if (bestRun >= (w * 0.012).toInt().coerceAtLeast(7)) {
                    val score = bestRun

                    if (bestDirection == null ||
                        score > bestDirection!!.score
                    ) {
                        bestDirection = Direction(angle, score)
                        bestBall = ball
                    }
                }
            }
        }

        val ball = bestBall ?: return null
        val direction = bestDirection ?: return null

        var angle = direction.angle

        val oldAngle = previousAngle
        val oldX = previousX
        val oldY = previousY

        if (oldAngle != null && oldX != null && oldY != null) {
            val moved = sqrt(
                (ball.x - oldX) * (ball.x - oldX) +
                    (ball.y - oldY) * (ball.y - oldY)
            )

            if (moved < w * 0.08) {
                var difference = angle - oldAngle

                while (difference > Math.PI) difference -= Math.PI * 2
                while (difference < -Math.PI) difference += Math.PI * 2

                if (abs(difference) < Math.toRadians(25.0)) {
                    angle = oldAngle + difference * 0.65
                }
            }
        }

        previousAngle = angle
        previousX = ball.x
        previousY = ball.y

        val dx = cos(angle)
        val dy = sin(angle)

        val tableLeft = w * 0.195
        val tableRight = w * 0.81
        val tableTop = h * 0.31
        val tableBottom = h * 0.81

        var distance = Double.POSITIVE_INFINITY

        if (dx > 0.0001) {
            distance = min(distance, (tableRight - ball.x) / dx)
        }
        if (dx < -0.0001) {
            distance = min(distance, (tableLeft - ball.x) / dx)
        }
        if (dy > 0.0001) {
            distance = min(distance, (tableBottom - ball.y) / dy)
        }
        if (dy < -0.0001) {
            distance = min(distance, (tableTop - ball.y) / dy)
        }

        if (!distance.isFinite() || distance <= 0) return null

        return AimLine(
            startX = ball.x.toFloat(),
            startY = ball.y.toFloat(),
            endX = (ball.x + dx * distance).toFloat(),
            endY = (ball.y + dy * distance).toFloat()
        )
    }
}
