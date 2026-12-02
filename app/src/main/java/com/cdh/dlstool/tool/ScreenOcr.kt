package com.cdh.dlstool.tool

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ScreenOcr {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun read(bitmap: Bitmap, scaleX: Float, scaleY: Float): ScreenText {
        return withContext(Dispatchers.Default) {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = try {
                Tasks.await(recognizer.process(image))
            } catch (_: Exception) {
                return@withContext ScreenText(emptyList())
            }
            val hits = buildList {
                for (block in result.textBlocks) {
                    for (line in block.lines) {
                        for (element in line.elements) {
                            val box = element.boundingBox ?: continue
                            add(box.toHit(element.text, scaleX, scaleY))
                        }
                        val lineBox = line.boundingBox ?: continue
                        add(lineBox.toHit(line.text, scaleX, scaleY))
                    }
                }
            }
            ScreenText(hits)
        }
    }

    fun close() {
        recognizer.close()
    }
}

private fun Rect.toHit(text: String, scaleX: Float, scaleY: Float): TextHit {
    return TextHit(
        text = text,
        left = left * scaleX,
        top = top * scaleY,
        right = right * scaleX,
        bottom = bottom * scaleY,
    )
}
