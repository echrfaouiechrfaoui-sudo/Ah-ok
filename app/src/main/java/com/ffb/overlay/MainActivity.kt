package com.ffb.overlay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*
import java.io.File

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val ll = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 160, 64, 64)
            setBackgroundColor(Color.BLACK)
        }

        ll.addView(TextView(this).apply {
            text = "p2077king"; textSize = 30f; setTextColor(Color.WHITE)
        })

        status = TextView(this).apply {
            setTextColor(Color.LTGRAY); textSize = 14f; text = "locked"
        }
        ll.addView(status)

        if (!Auth.isUnlocked(this)) {
            val ed = EditText(this).apply {
                hint = "KEY"
                setTextColor(Color.WHITE)
                setHintTextColor(Color.DKGRAY)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            }
            val btn = Button(this).apply {
                text = "UNLOCK"
                setOnClickListener {
                    if (Auth.unlock(this@MainActivity, ed.text.toString())) recreate()
                    else Toast.makeText(this@MainActivity, "wrong key", Toast.LENGTH_SHORT).show()
                }
            }
            ll.addView(ed); ll.addView(btn)
            setContentView(ll)
            return
        }

        status.text = "unlocked · device bound"
        ll.addView(Button(this).apply {
            text = "START"
            setOnClickListener { startCheat() }
        })
        setContentView(ll)
        extractOffsets()
    }

    private fun extractOffsets() {
        val dir = File(filesDir, "offsets").apply { mkdirs() }
        listOf("com.dts.freefireth.txt", "com.dts.freefiremax.txt").forEach { name ->
            val out = File(dir, name)
            if (!out.exists()) runCatching {
                assets.open("offsets/$name").use { i -> out.outputStream().use { o -> i.copyTo(o) } }
            }
        }
    }

    private fun startCheat() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
            return
        }
        val dm = resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels

        Thread {
            val nativeDir = applicationInfo.nativeLibraryDir
            val cmd = buildString {
                append("setenforce 0 2>/dev/null; ")
                append("cp $nativeDir/libffb_daemon.so /data/local/tmp/ffb_daemon; ")
                append("chmod 755 /data/local/tmp/ffb_daemon; ")
                append("mkdir -p /data/local/tmp/ffb_offsets; ")
                append("cp ${filesDir}/offsets/*.txt /data/local/tmp/ffb_offsets/ 2>/dev/null; ")
                append("chmod 644 /data/local/tmp/ffb_offsets/*.txt 2>/dev/null; ")
                append("pkill -f ffb_daemon 2>/dev/null; ")
                append("nohup /data/local/tmp/ffb_daemon $w $h >/data/local/tmp/ffb.log 2>&1 &")
            }
            val out = Root.su(cmd)
            runOnUiThread {
                val ok = Shm.nativeOpen()
                startService(Intent(this, OverlayService::class.java))
                status.text = "shm=$ok · ${out.trim().take(60)}"
            }
        }.start()
    }
}
