package com.stargazer.silo.util

import java.util.Locale

fun Long.formatDuration(): String {
    if (this <= 0) return "--:--"
    val totalSeconds = this / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun Long.formatClock(): String {
    if (this < 0) return "0:00"
    val totalSeconds = this / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun Long.formatSize(): String {
    if (this <= 0) return "—"
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        this >= gb -> String.format(Locale.US, "%.2f GB", this / gb)
        this >= mb -> String.format(Locale.US, "%.1f MB", this / mb)
        this >= kb -> String.format(Locale.US, "%.0f KB", this / kb)
        else -> "$this B"
    }
}

fun Long.formatRelative(): String {
    val diff = System.currentTimeMillis() - this
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 60 * 24 -> "${minutes / 60}h ago"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)}d ago"
        else -> "${minutes / (60 * 24 * 7)}w ago"
    }
}
