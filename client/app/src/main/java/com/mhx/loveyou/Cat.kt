package com.mhx.loveyou
import android.app.*
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.TextView
import org.json.JSONObject
import kotlin.concurrent.thread
import kotlin.math.hypot

class Cat : Service() {
    private val h = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var cat: TextView? = null
    private lateinit var lp: WindowManager.LayoutParams
    @Volatile private var alive = true
    private var last = -1; private var tick = 0; private var petted = -1; private var reset = -1L; private var tap = 0L
    private val open = Runnable { startActivity(Intent(this, Main::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    override fun onBind(i: Intent?): IBinder? = null
    private fun params(flags: Int) = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)

    override fun onCreate() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("c", "Love", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "c").setSmallIcon(R.drawable.icon).setContentTitle("LOVE YOU 💗")
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, Main::class.java), PendingIntent.FLAG_IMMUTABLE)).build())
        wm = getSystemService(WindowManager::class.java)
        val v = TextView(this).apply { gravity = Gravity.CENTER }; cat = v; lp = params(0); wm.addView(v, lp)
        v.setOnTouchListener(object : View.OnTouchListener {
            var x = 0f; var y = 0f; var ox = 0; var oy = 0; var moved = false
            override fun onTouch(view: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { x = e.rawX; y = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                    MotionEvent.ACTION_MOVE -> { val dx = e.rawX - x; val dy = e.rawY - y; if (hypot(dx, dy) > 20) moved = true
                        if (moved) { lp.x = ox + dx.toInt(); lp.y = oy + dy.toInt(); wm.updateViewLayout(v, lp) } }
                    MotionEvent.ACTION_UP -> if (!moved) {
                        if (e.eventTime - tap < 300) { h.removeCallbacks(open); burst("😻 purr…"); thread { runCatching { Api.post(this@Cat, "pet") } } }
                        else h.postDelayed(open, 310)
                        tap = e.eventTime }
                }
                return true
            }
        })
        thread { while (alive) {
            try { val d = Api.post(this, "sync", JSONObject().put("after", maxOf(last, 0))); h.post { if (alive) show(d) }; Thread.sleep(1200) }
            catch (e: Exception) { SystemClock.sleep(5000) }
        } }
    }
    private fun show(d: JSONObject) {
        val v = cat ?: return; val p = Api.prefs(this); val mood = d.optString("mood")
        val st = (p.getString("pet", "🐱|") ?: "🐱|").split("|")
        if (reset >= 0 && d.optLong("reset") != reset) { lp.x = 0; lp.y = 0; wm.updateViewLayout(v, lp); p.edit().putInt("size", 48).putInt("alpha", 100).apply() }
        reset = d.optLong("reset")
        if (petted >= 0 && d.optInt("petted") > petted) burst("💞")
        petted = d.optInt("petted")
        var pet = if (st[0] == "🐱") when (mood) { "angry" -> "😾"; "sad" -> "😿"; else -> "😺" } else st[0] + when (mood) { "angry" -> "💢"; "sad" -> "💧"; else -> "" }
        pet += mapOf("miss" to "🥺", "sleepy" to "💤", "busy" to "💼", "hungry" to "🍜")[mood] ?: ""
        if (st.size > 1 && st[1].isNotEmpty()) pet = st[1] + "\n" + pet
        val un = d.optInt("unread"); v.text = (if (un > 0) "💌$un\n" else "") + pet
        v.textSize = p.getInt("size", 48) * 0.75f; v.alpha = p.getInt("alpha", 100) / 100f
        v.background = GradientDrawable().apply { cornerRadius = 100f; setColor(Color.parseColor(p.getString("glow", "#ff8fb1")) and 0x66ffffff) }
        v.setPadding(12, 6, 12, 6)
        tick++
        v.animate().rotation(if (tick % 6 == 0) 360f else if (tick % 2 == 0) 8f else -8f).translationY(if (tick % 2 == 0) -8f else 0f)
            .translationX(if (tick % 8 < 4) 18f else -18f).setDuration(900).withEndAction { v.rotation %= 360 }.start()
        val e = d.optJSONArray("emoji")
        if (last >= 0 && e != null && e.length() > 0) burst(e.getJSONArray(e.length() - 1).getString(1))
        last = d.optInt("last")
    }
    private fun burst(s: String) {
        val t = TextView(this).apply { text = s; textSize = 110f; scaleX = .2f; scaleY = .2f }
        // Untouchable with alpha <= 0.8 lets touches pass through on Android 12+
        wm.addView(t, params(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE).apply { alpha = .8f })
        t.animate().scaleX(1f).scaleY(1f).setDuration(700).start()
        h.postDelayed({ if (t.isAttachedToWindow) wm.removeView(t) }, 2600)
    }
    override fun onDestroy() { alive = false; cat?.let { if (it.isAttachedToWindow) wm.removeView(it) } }
}
