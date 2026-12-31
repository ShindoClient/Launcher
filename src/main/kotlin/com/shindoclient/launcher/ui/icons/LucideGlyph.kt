package com.shindoclient.launcher.ui.icons

@JvmInline
value class LucideGlyph(val codePoint: Int) {
    val text: String get() = codePoint.toChar().toString()
}
