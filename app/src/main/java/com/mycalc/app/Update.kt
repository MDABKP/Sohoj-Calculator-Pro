package com.mycalc.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

private const val REPO = "MDABKP/Sohoj-Calculator-Pro"
private const val PAGE = "https://github.com/$REPO/releases/latest"

/** আপডেট দেখা, নামানো ও ইনস্টল। পেজ বন্ধ করলেও অবস্থা থেকে যায় */
object Updater {
    enum class Check { IDLE, BUSY, LATEST, FAILED }

    var state by mutableStateOf(Check.IDLE)
    /** নতুন ভার্সনের নম্বর, না থাকলে ০ */
    var found by mutableStateOf(0)
    var message by mutableStateOf("")
    var button by mutableStateOf("")
    var downloading by mutableStateOf(false)
    var browser by mutableStateOf(false)

    private val main = Handler(Looper.getMainLooper())
    private val reset = Runnable { state = Check.IDLE }

    fun look(version: String) {
        if (state == Check.BUSY || downloading) return
        main.removeCallbacks(reset)
        state = Check.BUSY
        message = ""
        thread {
            val latest = runCatching { fromApi() }.recoverCatching { fromPage() }.getOrNull()
            val current = version.substringAfter('.').toIntOrNull()
            main.post {
                if (latest != null && current != null && latest > current) {
                    found = latest
                    message = "চাপলে অ্যাপের ভেতরেই নামবে, তারপর \"ইনস্টল\" চাপুন।"
                    button = "নতুন ভার্সন ডাউনলোড করুন"
                    state = Check.IDLE
                } else {
                    if (latest == null || current == null) {
                        state = Check.FAILED
                        message = "আপডেট দেখা যায়নি। ইন্টারনেট চালু আছে কিনা দেখে পরে চেষ্টা করুন।"
                    } else state = Check.LATEST
                    main.postDelayed(reset, 3000)
                }
            }
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10000
        readTimeout = 30000
        useCaches = false
    }

    private fun number(tag: String) = tag.filter { it.isDigit() }.toInt()

    private fun fromApi(): Int {
        val c = open("https://api.github.com/repos/$REPO/releases/latest")
        try {
            c.setRequestProperty("Accept", "application/vnd.github+json")
            check(c.responseCode == 200)
            return number(JSONObject(c.inputStream.bufferedReader().readText()).getString("tag_name"))
        } finally {
            c.disconnect()
        }
    }

    /** API-তে সীমা পড়লে রিলিজ পাতার ঠিকানা থেকে নম্বর */
    private fun fromPage(): Int {
        val c = open(PAGE)
        try {
            check(c.responseCode == 200)
            val url = c.url.toString()
            check("/releases/tag/" in url)
            return number(url.substringAfterLast('/'))
        } finally {
            c.disconnect()
        }
    }

    fun openPage(context: Context) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PAGE))) }
    }

    fun install(context: Context) {
        if (downloading) return
        // Android 7-এর নিচে ব্রাউজার দিয়ে নামাতে হয়
        if (Build.VERSION.SDK_INT < 24) return openPage(context)
        val app = context.applicationContext
        val n = found
        downloading = true
        button = "নামানো হচ্ছে…"
        thread {
            val result = runCatching { download(app, n) }
            main.post {
                downloading = false
                result.mapCatching { apk -> show(context, apk) }
                    .onSuccess { allowed ->
                        button = "ইনস্টল করুন"
                        message = if (allowed) "ইনস্টলের পর্দায় \"ইনস্টল\" বা \"আপডেট\" চাপুন।"
                        else "অনুমতি চালু করে ফিরে এসে আবার বোতামটি চাপুন।"
                    }
                    .onFailure {
                        button = "আবার চেষ্টা করুন"
                        message = "অ্যাপের ভেতরে নামানো যায়নি।"
                        browser = true
                    }
            }
        }
    }

    private fun download(app: Context, n: Int): File {
        val apk = File(app.cacheDir, "update-$n.apk")
        // আগে পুরো নামানো থাকলে আবার নামায় না
        if (valid(app, apk)) return apk
        val part = File(app.cacheDir, "update.part")
        val c = open("https://github.com/$REPO/releases/download/v$n/Sohoj-Calculator-Pro-v0.$n.apk")
        try {
            check(c.responseCode == 200)
            val total = c.contentLength.toLong()
            var got = 0L
            var last = -1
            val buffer = ByteArray(65536)
            c.inputStream.use { input ->
                part.outputStream().use { out ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        got += read
                        val percent = if (total > 0) (got * 100 / total).toInt() else -1
                        if (percent != last) {
                            last = percent
                            if (percent >= 0) main.post { if (downloading) button = "নামানো হচ্ছে… $percent%" }
                        }
                    }
                }
            }
            check(total <= 0 || got == total)
        } finally {
            c.disconnect()
        }
        apk.delete()
        check(part.renameTo(apk) && valid(app, apk))
        return apk
    }

    /** ফাইলটি এই অ্যাপেরই কিনা (স্বাক্ষর Android নিজে যাচাই করে) */
    private fun valid(app: Context, apk: File) =
        apk.exists() && app.packageManager.getPackageArchiveInfo(apk.path, 0)?.packageName == app.packageName

    /** অনুমতি না থাকলে অনুমতির পর্দা খুলে false দেয় */
    private fun show(context: Context, apk: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
            )
            return false
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        return true
    }
}
