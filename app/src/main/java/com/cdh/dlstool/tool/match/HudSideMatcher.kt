package com.cdh.dlstool.tool.match

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

object HudSideMatcher {
    private const val REF_WIDTH = 932
    private const val THRESHOLD = 0.75
    private const val ROI_LEFT = 0.64f
    private const val ROI_TOP = 0.40f

    private val attack = ArrayList<Mat>()
    private val defense = ArrayList<Mat>()
    private var ready = false

    fun load(context: Context) {
        if (ready) return
        val names = listOf("atk_c", "atk_b", "atk_a", "def_c", "def_b", "def_a")
        for (name in names) {
            val bitmap = context.assets.open("hud/$name.png").use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)
            } ?: continue
            val mat = toBgr(bitmap)
            bitmap.recycle()
            if (name.startsWith("atk")) attack.add(mat) else defense.add(mat)
        }
        ready = attack.isNotEmpty() && defense.isNotEmpty()
        Log.i(TAG, "hud templates attack=${attack.size} defense=${defense.size}")
    }

    fun bestAttack(bitmap: Bitmap): Double = best(bitmap, attack)

    fun bestDefense(bitmap: Bitmap): Double = best(bitmap, defense)

    fun matched(score: Double): Boolean = score >= THRESHOLD

    private fun best(bitmap: Bitmap, templates: List<Mat>): Double {
        if (!ready || templates.isEmpty() || bitmap.width < 32 || bitmap.height < 32) return 0.0
        val left = (bitmap.width * ROI_LEFT).toInt().coerceIn(0, bitmap.width - 2)
        val top = (bitmap.height * ROI_TOP).toInt().coerceIn(0, bitmap.height - 2)
        val roi = Bitmap.createBitmap(bitmap, left, top, bitmap.width - left, bitmap.height - top)
        var peak = 0.0
        val scene = Mat()
        val result = Mat()
        try {
            for (scale in SCALES) {
                val targetW = ((roi.width.toFloat() / bitmap.width) * REF_WIDTH * scale).toInt().coerceAtLeast(8)
                val targetH = (roi.height * (targetW / roi.width.toFloat())).toInt().coerceAtLeast(8)
                val scaled = Bitmap.createScaledBitmap(roi, targetW, targetH, true)
                val rgba = Mat()
                Utils.bitmapToMat(scaled, rgba)
                if (scaled !== roi) scaled.recycle()
                Imgproc.cvtColor(rgba, scene, Imgproc.COLOR_RGBA2BGR)
                rgba.release()
                for (template in templates) {
                    if (template.cols() > scene.cols() || template.rows() > scene.rows()) continue
                    Imgproc.matchTemplate(scene, template, result, Imgproc.TM_CCOEFF_NORMED)
                    val score = Core.minMaxLoc(result).maxVal
                    if (score > peak) peak = score
                }
                if (peak >= THRESHOLD) break
            }
        } finally {
            roi.recycle()
            scene.release()
            result.release()
        }
        return peak
    }

    private fun toBgr(bitmap: Bitmap): Mat {
        val rgba = Mat()
        val bgr = Mat()
        Utils.bitmapToMat(bitmap, rgba)
        Imgproc.cvtColor(rgba, bgr, Imgproc.COLOR_RGBA2BGR)
        rgba.release()
        if (bgr.type() != CvType.CV_8UC3) {
            val converted = Mat()
            bgr.convertTo(converted, CvType.CV_8UC3)
            bgr.release()
            return converted
        }
        return bgr
    }

    private val SCALES = floatArrayOf(1f, 0.96f, 1.04f)

    private const val TAG = "DlsTool"
}
