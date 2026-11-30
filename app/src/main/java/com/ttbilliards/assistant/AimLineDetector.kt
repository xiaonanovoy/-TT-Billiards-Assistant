
package com.ttbilliards.assistant

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

data class AimLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float
)

object AimLineDetector {

    fun detect(bitmap: Bitmap): AimLine? {
        val width = bitmap.width
        val height = bitmap.height

        val points = ArrayList<Pair<Float, Float>>()

        val step = 3

        for (y in height / 5 until height * 4 / 5 step step) {
            for (x in width / 10 until width * 9 / 10 step step) {

                val color = bitmap.getPixel(x, y)

                val r = Color.red(color)
                val g = Color.green(color)
                val b = Color.blue(color)

                val bright = r > 215 && g > 215 && b > 215
                val similar = abs(r - g) < 25 &&
                    abs(g - b) < 25

                if (bright && similar) {
                    points.add(Pair(x.toFloat(), y.toFloat()))
                }
            }
        }

        if (points.size < 30) return null

        val first = points.first()
        val last = points.last()

        return AimLine(
            first.first,
            first.second,
            last.first,
            last.second
        )
    }
}
