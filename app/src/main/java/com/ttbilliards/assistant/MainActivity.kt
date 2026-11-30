
package com.ttbilliards.assistant

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val captureRequest = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
        }

        val title = TextView(this).apply {
            text = "TT桌球辅助 1.0\n\n请先授权悬浮窗权限"
            textSize = 20f
        }

        val overlay = Button(this).apply {
            text = "1. 授权悬浮窗"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "悬浮窗权限已开启",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val start = Button(this).apply {
            text = "2. 开始屏幕识别"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(
                        this@MainActivity,
                        "请先开启悬浮窗权限",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                val manager = getSystemService(
                    Context.MEDIA_PROJECTION_SERVICE
                ) as MediaProjectionManager

                startActivityForResult(
                    manager.createScreenCaptureIntent(),
                    captureRequest
                )
            }
        }

        val stop = Button(this).apply {
            text = "停止辅助"
            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, CaptureService::class.java)
                )
            }
        }

        layout.addView(title)
        layout.addView(overlay)
        layout.addView(start)
        layout.addView(stop)

        setContentView(layout)
    }

    @Deprecated("使用系统屏幕捕获授权回调")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == captureRequest &&
            resultCode == RESULT_OK &&
            data != null
        ) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, data)
            }

            startForegroundService(service)

            Toast.makeText(
                this,
                "屏幕识别已启动",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
