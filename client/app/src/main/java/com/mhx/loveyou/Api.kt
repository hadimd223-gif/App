package com.mhx.loveyou
import android.content.Context
import org.json.JSONObject
import java.net.*
object Api {
    const val SERVER = "https://zkeftuyj7t.apps.bot-hosting.cloud"
    fun prefs(c: Context) = c.getSharedPreferences("love", 0)
    private fun open(c: Context, path: String, type: String) = (URL("$SERVER/love/$path").openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000; readTimeout = 30000; doOutput = true
        setRequestProperty("Content-Type", type)
        setRequestProperty("X-Room", prefs(c).getString("code", ""))
        setRequestProperty("X-Key", prefs(c).getString("key", ""))
    }
    private fun read(h: HttpURLConnection): JSONObject {
        val ok = h.responseCode < 400
        val j = JSONObject((if (ok) h.inputStream else h.errorStream).bufferedReader().readText())
        if (!ok) throw ApiError(h.responseCode, j.optString("error", "Request failed"))
        return j
    }
    fun post(c: Context, op: String, body: JSONObject = JSONObject()): JSONObject {
        val h = open(c, op, "application/json")
        h.outputStream.use { it.write(body.toString().toByteArray()) }
        return read(h)
    }
    fun upload(c: Context, bytes: ByteArray, mime: String): String {
        val h = open(c, "upload", "multipart/form-data; boundary=mhxlove")
        h.outputStream.use {
            it.write("--mhxlove\r\nContent-Disposition: form-data; name=\"f\"; filename=\"f\"\r\nContent-Type: $mime\r\n\r\n".toByteArray())
            it.write(bytes); it.write("\r\n--mhxlove--\r\n".toByteArray())
        }
        return read(h).getString("name")
    }
}
class ApiError(val code: Int, msg: String) : Exception(msg)
