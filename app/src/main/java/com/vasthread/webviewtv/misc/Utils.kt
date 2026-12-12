package com.vasthread.webviewtv.misc

import android.net.TrafficStats
import android.os.Looper

private val mainLooper by lazy { Looper.getMainLooper() }

fun adjustValue(value: Int, size: Int, next: Boolean): Int {
    if (size <= 0) return 0
    return if (next) {
        if (value + 1 >= size) 0 else value + 1
    } else {
        if (value - 1 < 0) size - 1 else value - 1
    }
}

fun isMainThread() = Looper.myLooper() == mainLooper

private val myUid by lazy { application.applicationInfo.uid }

fun getTrafficBytes(): Long {
    return TrafficStats.getUidRxBytes(myUid) + TrafficStats.getUidTxBytes(myUid)
}