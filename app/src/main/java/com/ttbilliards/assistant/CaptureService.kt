
package com.ttbilliards.assistant

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.content.pm.ServiceInfo

class CaptureService : Service() {

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL = "aim_capture"
    }

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var overlay: AimOverlay? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        try {
            val channel = NotificationChannel(
                CHANNEL,
                "桌球辅助",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)

            val notification = Notification.Builder(this, CHANNEL)
                .setContentTitle("TT桌球辅助正在运行")
                .setContentText("正在分析游戏画面")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()

            startForeground(
                101,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )

            val resultCode = intent?.getIntExtra(
                EXTRA_RESULT_CODE, 0
            ) ?: 0

            val data: Intent? =
                if (Build.VERSION.SDK_INT >= 33) {
                    intent?.getParcelableExtra(
                        EXTRA_RESULT_DATA,
                        Intent::class.java
                    )
                } else {
                    @Suppress("DEPRECATION")
                    intent?.getParcelableExtra(EXTRA_RESULT_DATA)
                }

            if (data == null || resultCode == 0) {
                stopSelf()
                return START_NOT_STICKY
            }

            val manager = getSystemService(
                Context.MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(resultCode, data)

            worker = HandlerThread("AimFrameWorker").also {
                it.start()
            }
            handler = Handler(worker!!.looper)

            projection?.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        stopSelf()
                    }
                },
                handler
            )

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels

            overlay = AimOverlay(this)
            overlay?.show()

            reader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                2
            )

            reader?.setOnImageAvailableListener(
                { source ->
                    var image: Image? = null
                    var bitmap: Bitmap? = null

                    try {
                        image = source.acquireLatestImage()

                        if (image != null) {
                            bitmap = imageToBitmap(image)

                            val line =
                                AimLineDetector.detect(bitmap)

                            overlay?.updateLine(line)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e(
                            "TTAimAssistant",
                            "画面识别失败",
                            e
                        )
                    } finally {
                        bitmap?.recycle()
                        image?.close()
                    }
                },
                handler
            )

            display = projection?.createVirtualDisplay(
                "TTAimCapture",
                width,
                height,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader?.surface,
                null,
                handler
            )

            return START_NOT_STICKY

        } catch (e: Exception) {
            android.util.Log.e(
                "TTAimAssistant",
                "启动失败",
                e
            )
            stopSelf()
            return START_NOT_STICKY
        }
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride

        val rowPadding =
            rowStride - pixelStride * image.width

        val padded = Bitmap.createBitmap(
            image.width + rowPadding / pixelStride,
            image.height,
            Bitmap.Config.ARGB_8888
        )

        buffer.rewind()
        padded.copyPixelsFromBuffer(buffer)

        val result = Bitmap.createBitmap(
            padded,
            0,
            0,
            image.width,
            image.height
        )

        padded.recycle()
        return result
    }

    override fun onDestroy() {
        overlay?.remove()
        display?.release()
        reader?.close()
        projection?.stop()
        worker?.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
