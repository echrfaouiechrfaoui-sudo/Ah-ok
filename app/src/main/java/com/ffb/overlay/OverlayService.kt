package com.ffb.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.*
import android.widget.FrameLayout
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var root: FrameLayout
    private lateinit var draw: DrawView
    private lateinit var aimBtn: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { draw.invalidate(); handler.postDelayed(this, 8) }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        root = FrameLayout(this)
        draw = DrawView(this)
        root.addView(draw, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT)
        wm.addView(root, p)

        aimBtn = TextView(this).apply {
            text = "A"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.DKGRAY)
            setOnClickListener { toggleAim() }
        }
        val bp = WindowManager.LayoutParams(
            72, 72,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT)
        bp.gravity = Gravity.TOP or Gravity.START
        bp.x = 24; bp.y = 300
        wm.addView(aimBtn, bp)

        handler.post(tick)
    }

    private fun toggleAim() {
        val on = Shm.nativeGetCfg(Shm.AIM_ON) < 1f
        val v = if (on) 1f else 0f
        Shm.nativeSetCfg(Shm.AIM_ON, v)
        Shm.nativeSetCfg(Shm.AIM_KEY, v)
        aimBtn.setBackgroundColor(if (on) Color.RED else Color.DKGRAY)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        runCatching { wm.removeView(root) }
        runCatching { wm.removeView(aimBtn) }
        super.onDestroy()
    }
}

class DrawView(ctx: Context) : View(ctx) {
    private val buf = FloatArray(64 * 9)
    private val boxP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 60, 60); style = Paint.Style.STROKE; strokeWidth = 3f
    }
    private val hpBg = Paint().apply { color = Color.rgb(30, 30, 30) }
    private val hpFg = Paint().apply { color = Color.rgb(40, 220, 60) }
    private val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.CYAN; strokeWidth = 1.5f
    }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 26f; typeface = Typeface.DEFAULT_BOLD
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val n = Shm.nativeReadSnaps(buf)
        if (n <= 0) return
        val names = Shm.nativeReadNames()
        val w = width.toFloat()
        val showBox = Shm.nativeGetCfg(Shm.ESP_BOX) > 0.5f
        val showHp = Shm.nativeGetCfg(Shm.ESP_HP) > 0.5f
        val showName = Shm.nativeGetCfg(Shm.ESP_NAME) > 0.5f
        val showDist = Shm.nativeGetCfg(Shm.ESP_DIST) > 0.5f
        val showLine = Shm.nativeGetCfg(Shm.ESP_LINE) > 0.5f

        for (i in 0 until n) {
            val o = i * 9
            val shx = buf[o]; val shy = buf[o + 1]
            val scx = buf[o + 2]; val scy = buf[o + 3]
            val sfx = buf[o + 4]; val sfy = buf[o + 5]
            val hp = buf[o + 6]; val maxhp = buf[o + 7]; val dist = buf[o + 8]

            val h = sfy - shy
            if (h < 8f) continue
            val bw = h * 0.45f

            if (showBox) c.drawRect(shx - bw / 2, shy, shx + bw / 2, sfy, boxP)

            if (showHp) {
                val bx = shx - bw / 2 - 10
                c.drawRect(bx, shy, bx + 6, sfy, hpBg)
                val r = (hp / maxhp).coerceIn(0f, 1f)
                c.drawRect(bx, sfy - h * r, bx + 6, sfy, hpFg)
            }

            if (showName && i < names.size && names[i].isNotEmpty()) {
                c.drawText(names[i], shx - bw / 2, shy - 10, txt)
            }
            if (showDist) c.drawText("${dist.toInt()}m", shx - bw / 2, sfy + 24, txt)
            if (showLine) c.drawLine(w / 2, 0f, shx, shy, lineP)
        }
    }
}
