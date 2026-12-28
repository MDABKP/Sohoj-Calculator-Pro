package com.mycalc.app

import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.view.ViewTreeObserver
import android.view.Window
import androidx.compose.runtime.*

/** অ্যাপ চালু হতে কত সময় লাগল (অ্যাবাউট পেজে দেখায়) */
object StartTime {
    var text by mutableStateOf("")
        private set
    private var done = false

    fun measure(window: Window) {
        if (done || Build.VERSION.SDK_INT < 24) return
        done = true
        val start = Process.getStartElapsedRealtime()
        val load = SystemClock.elapsedRealtime() - start
        val view = window.decorView
        view.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                view.viewTreeObserver.removeOnPreDrawListener(this)
                view.post {
                    text = "অ্যাপ লোড $load মি.সে. · প্রথম দৃশ্য ${SystemClock.elapsedRealtime() - start} মি.সে."
                }
                return true
            }
        })
    }
}
