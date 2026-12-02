package com.cdh.dlstool.tool

data class TextHit(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val centerX: Float
        get() = (left + right) / 2f

    val centerY: Float
        get() = (top + bottom) / 2f
}

data class ScreenTap(
    val x: Float,
    val y: Float,
)

class ScreenText(
    val hits: List<TextHit>,
) {
    fun has(label: String): Boolean = findButton(label) != null

    fun findButton(label: String): TextHit? {
        val wanted = label.normalized()
        return hits.firstOrNull { it.text.normalized() == wanted }
    }
}

internal fun String.normalized(): String = uppercase().filter { it.isLetter() }
