
package com.ttbilliards.assistant

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class AimOverlay(private val context: Context) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private val lineView = AimLineView(context)

    private var added = false

    fun show() {
        if (added) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        windowManager.addView(lineView, params)
        added = true
    }

    fun updateLine(line: AimLine?) {
        lineView.line = line
        lineView.postInvalidate()
    }

    fun remove() {
        if (added) {
            windowManager.removeView(lineView)
            added = false
        }
    }

    private class AimLineView(context: Context) : View(context) {

        var line: AimLine? = null

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            strokeWidth = 5f
            style = Paint.Style.STROKE
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val current = line ?: return

            canvas.drawLine(
                current.startX,
                current.startY,
                current.endX,
                current.endY,
                paint
            )
        }
    }
}
