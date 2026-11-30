
package com.ttbilliards.assistant

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.WindowManager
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
                .setContentText("正在进行屏幕识别")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()

            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    101,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(101, notification)
            }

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

            // Android 14+ 要求先注册回调
            projection?.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        stopSelf()
                    }
                },
                Handler(Looper.getMainLooper())
            )

            val metrics = resources.displayMetrics

            reader = ImageReader.newInstance(
                metrics.widthPixels,
                metrics.heightPixels,
                PixelFormat.RGBA_8888,
                2
            )

            display = projection?.createVirtualDisplay(
                "TTAimCapture",
                metrics.widthPixels,
                metrics.heightPixels,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader?.surface,
                null,
                null
            )

            overlay = AimOverlay(this)
            overlay?.show()

            return START_NOT_STICKY

        } catch (e: Exception) {
            android.util.Log.e(
                "TTAimAssistant",
                "屏幕捕获启动失败",
                e
            )
            stopSelf()
            return START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        overlay?.remove()
        display?.release()
        reader?.close()
        projection?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
