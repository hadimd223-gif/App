package com.mhx.loveyou
import android.Manifest
import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.io.File
import java.net.URL
import kotlin.concurrent.thread

class Main : Activity() {
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var root: LinearLayout
    private var list: LinearLayout? = null
    private var status: TextView? = null
    private var sig = ""; private var jar = false; private var points = 0
    private var rec: MediaRecorder? = null; private var player: MediaPlayer? = null
    private val voice by lazy { File(cacheDir, "v.m4a") }
    private val poll = object : Runnable { override fun run() { if (list != null) call("sync"); ui.postDelayed(this, 1500) } }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun shape(color: String) = GradientDrawable().apply { setColor(Color.parseColor(color)); cornerRadius = dp(18).toFloat() }
    private fun text(s: String, size: Float = 15f) = TextView(this).apply { text = s; textSize = size; setTextColor(Color.WHITE); setPadding(dp(4), dp(4), dp(4), dp(4)) }
    private fun button(s: String, f: () -> Unit) = Button(this).apply { text = s; isAllCaps = false; setTextColor(Color.WHITE); background = shape("#8d2f5c"); setOnClickListener { f() } }
    private fun input(h: String) = EditText(this).apply { hint = h; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY) }
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = shape("#22FFFFFF"); setPadding(dp(10), dp(10), dp(10), dp(10))
        root.addView(this, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }
    private fun row(parent: LinearLayout, views: List<View>) {
        val r = LinearLayout(this)
        views.forEach { r.addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }) }
        parent.addView(r)
    }
    private fun toast(s: String?) = Toast.makeText(this, s ?: "Network error", Toast.LENGTH_SHORT).show()
    private fun bg(work: () -> Unit) { thread { try { work() } catch (e: Exception) { ui.post {
        if (e is ApiError && e.code == 401) { Api.prefs(this).edit().remove("key").apply(); welcome() }
        toast(e.message) } } } }
    private fun call(op: String, body: JSONObject = JSONObject()) = bg { val d = Api.post(this, op, body); ui.post { draw(d) } }
    private fun send(type: String, value: String, lock: Int = 0) = call("send", JSONObject().put("type", type).put("text", value).put("lock", lock))

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(24)) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.parseColor("#3b0b27")); fitsSystemWindows = true; addView(root) })
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        if (Api.prefs(this).getString("key", "").isNullOrEmpty()) welcome() else home()
    }
    override fun onResume() { super.onResume(); ui.post(poll) }
    override fun onPause() { super.onPause(); ui.removeCallbacks(poll); stopRecording(false) }
    override fun onDestroy() { player?.release(); super.onDestroy() }

    private fun header() { root.removeAllViews(); list = null; status = null; root.addView(text("Love You 💗", 32f).apply { gravity = Gravity.CENTER }) }
    private fun welcome() {
        header()
        val c = card(); val code = input("6-digit room code").apply { inputType = 2 }
        c.addView(button("Create Room") { enter("create", "") })
        c.addView(code)
        c.addView(button("Join Room") { enter("join", code.text.toString()) })
    }
    private fun enter(op: String, code: String) = bg {
        val d = Api.post(this, op, JSONObject().put("code", code))
        ui.post { Api.prefs(this).edit().putString("code", d.getString("code")).putString("key", d.getString("key")).apply(); home() }
    }

    private fun home() {
        header(); sig = ""
        status = text("Connecting…").also { card().addView(it) }
        card().also { row(it, listOf(button("Start Cat") { startCat() }, button("Stop Cat") { stopService(Intent(this, Cat::class.java)) })) }
        val moods = card()
        listOf("Happy" to "happy", "Sad" to "sad", "Angry" to "angry", "Miss You" to "miss", "Sleepy" to "sleepy", "Busy" to "busy", "Hungry" to "hungry")
            .map { m -> button(m.first) { call("mood", JSONObject().put("mood", m.second)); toast("Mood: ${m.first}") } }
            .chunked(4).forEach { row(moods, it) }
        val em = card()
        row(em, listOf("❤️", "🥰", "😘", "🤗", "🌹", "🫂").map { e -> button(e) { send("emoji", e) } })
        val any = input("Any emoji"); row(em, listOf(any, button("Send Emoji") { if (any.text.isNotEmpty()) { send("emoji", any.text.toString()); any.setText("") } }))
        val w = card()
        val msg = input("Write a letter or reply"); w.addView(msg)
        val lock = Spinner(this).apply { adapter = ArrayAdapter(this@Main, android.R.layout.simple_spinner_dropdown_item, listOf("Open now", "After 1 hour", "After 1 day", "After 7 days")) }
        w.addView(lock)
        val mic = button("Hold to Talk") {}
        mic.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) startRecording(mic)
            else if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL) { stopRecording(true); mic.text = "Hold to Talk" }
            true
        }
        row(w, listOf(button("Send") { if (msg.text.isNotBlank()) { send("text", msg.text.toString(), intArrayOf(0, 1, 24, 168)[lock.selectedItemPosition]); msg.setText("") } },
            button("Photo / Video") { startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/mp4", "video/webm")), 1) }, mic))
        row(w, listOf(button("Memory Jar") { jar = !jar; sig = "" }, button("Customize") { customize() }))
        list = card()
        call("sync")
    }

    private fun draw(d: JSONObject) {
        val l = list ?: return
        points = d.optInt("points")
        (root.parent as View).setBackgroundColor(Color.parseColor(mapOf("noir" to "#10070d", "rose" to "#7a2445")[d.optString("theme")] ?: "#3b0b27"))
        val who = if (!d.optBoolean("joined")) "Waiting for partner…" else if (d.optBoolean("online")) "● Online" else "○ Offline"
        status?.text = "Room ${Api.prefs(this).getString("code", "")} · $who · Mood: ${d.optString("mood")}\n✦ $points points · ${d.optInt("streak")} day streak" +
            d.optString("notice").let { if (it.isEmpty()) "" else "\n📢 $it" }
        if (d.optInt("unread") > 0) bg { Api.post(this, "seen") }
        val items = d.getJSONArray("msg"); val s = "$items${d.optInt("seen")}"
        if (s == sig) return
        sig = s; l.removeAllViews()
        for (i in items.length() - 1 downTo 0) {
            val m = items.getJSONObject(i); val v = m.getString("text"); val type = m.getString("type"); val mine = m.optBoolean("me")
            if (jar && !m.optBoolean("star") && !v.startsWith("🔒")) continue
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(if (mine) "#66e0688a" else "#22FFFFFF"); setPadding(dp(8), dp(6), dp(8), dp(6)) }
            val url = "${Api.SERVER}/love/file/$v"
            when (type) {
                "img" -> ImageView(this).also { iv -> iv.adjustViewBounds = true; iv.maxHeight = dp(260); box.addView(iv)
                    bg { val bytes = URL(url).readBytes(); val o = BitmapFactory.Options().apply { inSampleSize = if (bytes.size > 1_500_000) 4 else 1 }
                        val bm = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o); ui.post { iv.setImageBitmap(bm) } } }
                "video" -> box.addView(button("Play Video") { try { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(url), "video/*")) } catch (e: Exception) { toast("No video player") } })
                "audio" -> box.addView(button("Play Voice") { play(url) })
                else -> box.addView(text(v, 17f))
            }
            if (mine) box.addView(text(if (d.optInt("seen") >= m.getInt("id")) "♥ Seen" else "✉ Not seen yet", 12f))
            val id = JSONObject().put("id", m.getInt("id"))
            row(box, listOfNotNull(button(if (m.optBoolean("star")) "★ Saved" else "☆ Save") { call("star", id) }, if (mine) button("Delete") { call("delete", id) } else null))
            l.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
    }

    private fun play(url: String) {
        player?.release()
        player = MediaPlayer().apply { setDataSource(url); setOnPreparedListener { it.start() }; setOnErrorListener { _, _, _ -> toast("Cannot play"); true }; prepareAsync() }
    }
    private fun startRecording(b: Button) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 0) return requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 3)
        try {
            rec = MediaRecorder().apply { setAudioSource(MediaRecorder.AudioSource.MIC); setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC); setOutputFile(voice.path); prepare(); start() }
            b.text = "Release to Send"
        } catch (e: Exception) { rec?.release(); rec = null; toast("Microphone unavailable") }
    }
    private fun stopRecording(sendIt: Boolean) {
        val r = rec ?: return; rec = null
        val ok = try { r.stop(); true } catch (e: Exception) { false }
        r.release()
        if (ok && sendIt) bg { val n = Api.upload(this, voice.readBytes(), "audio/mp4"); ui.post { send("audio", n) } }
    }
    override fun onActivityResult(q: Int, r: Int, data: Intent?) {
        val uri = data?.data ?: return
        if (q != 1 || r != RESULT_OK) return
        val mime = contentResolver.getType(uri) ?: return
        toast("Uploading…")
        bg {
            val size = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1
            if (size > 25 * 1024 * 1024) throw Exception("Maximum file size is 25 MB")
            val n = Api.upload(this, contentResolver.openInputStream(uri)!!.use { it.readBytes() }, mime)
            ui.post { send(if (mime.startsWith("video")) "video" else "img", n) }
        }
    }

    private fun customize() {
        val p = Api.prefs(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(10), dp(20), 0) }
        fun pick(items: List<String>, cur: Int) = Spinner(this).apply { adapter = ArrayAdapter(this@Main, android.R.layout.simple_spinner_dropdown_item, items); setSelection(maxOf(cur, 0)); box.addView(this) }
        fun slider(label: String, min: Int, max: Int, cur: Int) = SeekBar(this).apply { box.addView(TextView(this@Main).apply { text = label }); this.min = min; this.max = max; progress = cur; box.addView(this) }
        val old = (p.getString("pet", "🐱|") ?: "🐱|").split("|")
        val pets = listOf("🐱", "🐈", "🐰", "🐼", "🧸", "🦄").filterIndexed { i, _ -> points >= i * 25 }
        val accs = listOf("None", "🎀", "👑", "🌸", "🎩", "🕶️")
        val colors = listOf("#ff8fb1", "#b28dff", "#7fd8ff", "#ffd36b")
        val pet = pick(pets, pets.indexOf(old[0])); val acc = pick(accs, accs.indexOf(old.getOrElse(1) { "" }))
        val glow = pick(listOf("Pink", "Purple", "Blue", "Gold"), colors.indexOf(p.getString("glow", colors[0])))
        val size = slider("Size", 30, 90, p.getInt("size", 48)); val alpha = slider("Visibility", 20, 100, p.getInt("alpha", 100))
        AlertDialog.Builder(this).setTitle("Customize").setView(box).setNegativeButton("Cancel", null).setPositiveButton("Save") { _, _ ->
            val a = if (acc.selectedItemPosition == 0) "" else accs[acc.selectedItemPosition]
            p.edit().putString("pet", "${pets[pet.selectedItemPosition]}|$a").putString("glow", colors[glow.selectedItemPosition])
                .putInt("size", size.progress).putInt("alpha", alpha.progress).apply()
        }.show()
    }
    private fun startCat() {
        if (!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        else startForegroundService(Intent(this, Cat::class.java))
    }
}
