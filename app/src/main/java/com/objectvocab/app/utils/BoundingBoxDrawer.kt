package com.objectvocab.app.utils

import android.graphics.*

object BoundingBoxDrawer {

    fun drawBoundingBoxes(bitmap: Bitmap, detections: List<Detection>): Bitmap {

        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableBitmap)

        val boxPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            isAntiAlias = true
        }

        val textBackgroundPaint = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.WHITE
            textSize = 40f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        detections.forEachIndexed { index, detection ->
            val box = detection.boundingBox
            val label = YOLOv8ObjectDetector.getLabel(detection.labels[0].index) ?: "Unknown"
            val confidence = (detection.labels[0].confidence * 100).toInt()

            val color = Color.rgb(0, 255, 87)
            boxPaint.color = color
            textBackgroundPaint.color = color

            val rect = RectF(box.left, box.top, box.right, box.bottom)
            canvas.drawRect(rect, boxPaint)

            val labelText = "$label ${confidence}%"

            val textBounds = Rect()
            textPaint.getTextBounds(labelText, 0, labelText.length, textBounds)

            val textX = box.left
            val textY = maxOf(box.top - 10f, textBounds.height().toFloat() + 20f)

            val backgroundRect = RectF(
                textX,
                textY - textBounds.height() - 20f,
                textX + textBounds.width() + 20f,
                textY + 5f
            )
            canvas.drawRect(backgroundRect, textBackgroundPaint)

            canvas.drawText(labelText, textX + 10f, textY - 10f, textPaint)
        }

        return mutableBitmap
    }

    private fun getColorForIndex(index: Int): Int {

        return Color.rgb(0, 255, 87)
    }
}
