package com.objectvocab.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import org.tensorflow.lite.gpu.GpuDelegateFactory
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class Label(
    val index: Int,
    val confidence: Float
)

data class BoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class Detection(
    val labels: List<Label>,
    val boundingBox: BoundingBox,
    val trackingId: Int = -1
)

class YOLOv8ObjectDetector(
    private val context: Context,
    private val modelPath: String = "yolov8m-oiv7.tflite",
    private val labelsPath: String = "labels.txt",
    private val confidenceThreshold: Float = 0.55f,
    private val nmsIouThreshold: Float = 0.5f,
    private val maxResults: Int = 10
) {
    companion object {
        private const val TAG = "YOLOv8Detector"
        private const val NUM_CLASSES = 601
        private const val YOLO_INPUT_SIZE = 640

        private val labels = mutableListOf<String>()

        fun loadLabels(context: Context) {
            try {
                labels.clear()
                context.assets.open("labels.txt").bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) labels.add(trimmed)
                    }
                }
                Log.d(TAG, "Loaded ${labels.size} labels from labels.txt (OIV7 format with 601 classes)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load labels.txt", e)
            }
        }

        fun getLabel(index: Int): String? {
            return if (index in labels.indices) labels[index] else null
        }
    }

    private var interpreter: Interpreter? = null
    private var gpuDelegate: GpuDelegate? = null
    private lateinit var imageProcessor: ImageProcessor
    private lateinit var inputImage: TensorImage
    private var inputSize: Int = YOLO_INPUT_SIZE
    private var usingGpu: Boolean = false

    init {
        try {

            loadLabels(context)

            val modelBuffer = FileUtil.loadMappedFile(context, modelPath)
            interpreter = createInterpreter(modelBuffer)

            val inputTensor = interpreter!!.getInputTensor(0)
            val inputShape = inputTensor.shape()
            inputSize = inputShape[1]

            Log.d(TAG, "Model input shape: ${inputShape.joinToString()}")
            Log.d(TAG, "→ Auto detected INPUT_SIZE = $inputSize (YOLOv8)")

            imageProcessor = ImageProcessor.Builder()
                .add(ResizeOp(inputSize, inputSize, ResizeOp.ResizeMethod.BILINEAR))
                .add(NormalizeOp(0f, 255f))
                .build()

            inputImage = TensorImage(org.tensorflow.lite.DataType.FLOAT32)

            val outputTensor = interpreter!!.getOutputTensor(0)
            val outputShape = outputTensor.shape()
            Log.d(TAG, "Model output shape: ${outputShape.joinToString()}")
            Log.d(TAG, "Expected output: [1, 6300, 84] (YOLOv8 format)")

            Log.d(TAG, "YOLOv8 model loaded successfully from $modelPath (backend=${if (usingGpu) "GPU" else "CPU"})")
            Log.d(TAG, "Loaded ${labels.size} labels")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading model", e)
            throw RuntimeException("Failed to load YOLOv8 model", e)
        }
    }

    private fun createInterpreter(modelBuffer: ByteBuffer): Interpreter {
        val compatList = CompatibilityList()
        try {
            if (compatList.isDelegateSupportedOnThisDevice) {
                val delegateOptions = compatList.bestOptionsForThisDevice.apply {
                    isPrecisionLossAllowed = true
                    inferencePreference = GpuDelegateFactory.Options.INFERENCE_PREFERENCE_FAST_SINGLE_ANSWER
                    setSerializationParams(
                        context.codeCacheDir.absolutePath,
                        modelPath.replace(".", "_") + "_fast"
                    )
                }
                val delegate = GpuDelegate(delegateOptions)
                val gpuOptions = Interpreter.Options().apply {
                    addDelegate(delegate)
                }
                val gpuInterpreter = Interpreter(modelBuffer, gpuOptions)
                gpuDelegate = delegate
                usingGpu = true
                Log.d(TAG, "GPU Delegate enabled successfully (FP16 + serialized cache)")
                return gpuInterpreter
            } else {
                Log.d(TAG, "GPU Delegate not supported on this device, falling back to CPU")
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to enable GPU Delegate, falling back to CPU: ${e.message}")
            try {
                gpuDelegate?.close()
            } catch (_: Throwable) {
            }
            gpuDelegate = null
            usingGpu = false
        } finally {
            compatList.close()
        }

        val cpuOptions = Interpreter.Options().apply {
            val cores = Runtime.getRuntime().availableProcessors().coerceIn(4, 6)
            setNumThreads(cores)
            setUseXNNPACK(true)
        }
        usingGpu = false
        Log.d(TAG, "Using CPU XNNPACK backend")
        return Interpreter(modelBuffer, cpuOptions)
    }

    private fun isImageValid(bitmap: Bitmap): Boolean {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return false

        val stepX = (width / 32).coerceAtLeast(1)
        val stepY = (height / 32).coerceAtLeast(1)

        var sumBrightness = 0.0
        var sumSquaredBrightness = 0.0
        var count = 0

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xff
                val g = (pixel shr 8) and 0xff
                val b = pixel and 0xff
                val brightness = (r + g + b) / 3.0
                sumBrightness += brightness
                sumSquaredBrightness += brightness * brightness
                count++
                x += stepX
            }
            y += stepY
        }

        if (count == 0) return false
        val meanBrightness = sumBrightness / count
        val variance = (sumSquaredBrightness / count - meanBrightness * meanBrightness).coerceAtLeast(0.0)
        val stdDev = kotlin.math.sqrt(variance)

        if (meanBrightness < 20.0) return false
        if (stdDev < 5.0 && meanBrightness < 50.0) return false
        return true
    }

    fun detect(bitmap: Bitmap): List<Detection> {
        Log.d(TAG, ">>> detect() called with bitmap ${bitmap.width}x${bitmap.height}")

        try {

            val argbBitmap = if (bitmap.config == Bitmap.Config.ARGB_8888) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, true)
            }

            Log.d(TAG, ">>> Bitmap converted to ARGB_8888: ${argbBitmap.width}x${argbBitmap.height}")

            if (!isImageValid(argbBitmap)) {
                Log.w(TAG, "Image validation failed - returning empty list")
                return emptyList()
            }

            inputImage.load(argbBitmap)
            Log.d(TAG, ">>> Image loaded to tensor")

            val tensorImage = imageProcessor.process(inputImage)
            Log.d(TAG, ">>> Image processed")

            val outputTensor = interpreter!!.getOutputTensor(0)
            val outputShape = outputTensor.shape()

            Log.d(TAG, ">>> Output tensor shape: ${outputShape.joinToString()}")
            Log.d(TAG, ">>> Output tensor num bytes: ${outputTensor.numBytes()}")

            val outputBuffer = ByteBuffer.allocateDirect(outputTensor.numBytes())
            outputBuffer.order(ByteOrder.nativeOrder())
            Log.d(TAG, ">>> Output buffer created")

            Log.d(TAG, ">>> Running YOLOv8 inference...")
            interpreter!!.run(tensorImage.buffer, outputBuffer)
            Log.d(TAG, ">>> Inference completed successfully")

            val totalFloats = outputTensor.numBytes() / 4
            Log.d(TAG, ">>> Total output floats: $totalFloats")
            Log.d(TAG, ">>> If [1, 6300, 84]: expected = ${1 * 6300 * 84}")

            val result = parseYOLOOutput(outputBuffer, argbBitmap.width, argbBitmap.height, outputShape)
            Log.d(TAG, ">>> Parse completed, returned ${result.size} detections")

            val nmsResult = applyNMS(result)
            Log.d(TAG, ">>> NMS applied, ${nmsResult.size} detections remaining")

            return nmsResult
        } catch (e: Exception) {
            Log.e(TAG, ">>> EXCEPTION in detect(): ${e.message}", e)
            e.printStackTrace()
            return emptyList()
        }
    }

    private fun parseYOLOOutput(outputBuffer: ByteBuffer, imageWidth: Int, imageHeight: Int, outputShape: IntArray): List<Detection> {
        val detections = mutableListOf<Detection>()

        outputBuffer.rewind()
        val output = FloatArray(outputBuffer.remaining() / 4)
        outputBuffer.asFloatBuffer().get(output)

        val numChannels = outputShape[1]
        val numLocations = outputShape[2]
        val effectiveClasses = minOf(NUM_CLASSES, (numChannels - 4).coerceAtLeast(0))

        val rawLogitThreshold = kotlin.math.ln(confidenceThreshold / (1f - confidenceThreshold))

        val bestRawScore = FloatArray(numLocations) { Float.NEGATIVE_INFINITY }
        val bestClassIdx = IntArray(numLocations) { -1 }

        for (classIdx in 0 until effectiveClasses) {
            val rowOffset = (4 + classIdx) * numLocations
            for (locIdx in 0 until numLocations) {
                val rawScore = output[rowOffset + locIdx]
                if (rawScore > rawLogitThreshold && rawScore > bestRawScore[locIdx]) {
                    bestRawScore[locIdx] = rawScore
                    bestClassIdx[locIdx] = classIdx
                }
            }
        }

        val detectionList = mutableListOf<Quad<Float, Int, Int, Int>>()
        for (locIdx in 0 until numLocations) {
            val classIdx = bestClassIdx[locIdx]
            if (classIdx >= 0) {
                val prob = 1f / (1f + kotlin.math.exp(-bestRawScore[locIdx]))
                detectionList.add(Quad(prob, locIdx, classIdx, 4 + classIdx))
            }
        }

        val topDetections = detectionList
            .sortedByDescending { it.first }
            .take(maxResults)

        for ((confidence, locIdx, maxClassIndex, _) in topDetections) {

            val x = output[0 * numLocations + locIdx]
            val y = output[1 * numLocations + locIdx]
            val w = output[2 * numLocations + locIdx]
            val h = output[3 * numLocations + locIdx]

            Log.d(TAG, "Raw YOLO coords: x=$x, y=$y, w=$w, h=$h (inputSize=$inputSize)")

            val scaleX = imageWidth.toFloat() / inputSize.toFloat()
            val scaleY = imageHeight.toFloat() / inputSize.toFloat()

            val centerX = x * scaleX
            val centerY = y * scaleY
            val width = w * scaleX
            val height = h * scaleY

            val left = (centerX - width / 2f).coerceIn(0f, imageWidth.toFloat())
            val top = (centerY - height / 2f).coerceIn(0f, imageHeight.toFloat())
            val right = (centerX + width / 2f).coerceIn(0f, imageWidth.toFloat())
            val bottom = (centerY + height / 2f).coerceIn(0f, imageHeight.toFloat())

            Log.d(TAG, "Scaled coords: left=$left, top=$top, right=$right, bottom=$bottom")
            Log.d(TAG, "   Image size: ${imageWidth}x${imageHeight}, Scale: $scaleX x $scaleY")

            val boxWidth = right - left
            val boxHeight = bottom - top
            val boxArea = boxWidth * boxHeight
            val imageArea = imageWidth.toFloat() * imageHeight.toFloat()
            val areaRatio = boxArea / imageArea

            if (areaRatio > 0.9f) {
                Log.d(TAG, "SKIPPED: Detection covers ${(areaRatio * 100).toInt()}% of image - likely false positive")
                continue
            }

            val labelName = getLabel(maxClassIndex) ?: "Unknown"

            detections.add(
                Detection(
                    labels = listOf(
                        Label(
                            index = maxClassIndex,
                            confidence = confidence
                        )
                    ),
                    boundingBox = BoundingBox(
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom
                    ),
                    trackingId = locIdx
                )
            )

            Log.d(TAG, "DETECTED: $labelName ($confidence) at [$left, $top, $right, $bottom] - Area: ${(areaRatio * 100).toInt()}%")
        }

        return detections
    }

    private fun calculateIoU(box1: BoundingBox, box2: BoundingBox): Float {
        val x1_left = maxOf(box1.left, box2.left)
        val y1_top = maxOf(box1.top, box2.top)
        val x1_right = minOf(box1.right, box2.right)
        val y1_bottom = minOf(box1.bottom, box2.bottom)

        if (x1_right <= x1_left || y1_bottom <= y1_top) {
            return 0f
        }

        val intersectionArea = (x1_right - x1_left) * (y1_bottom - y1_top)
        val box1Area = (box1.right - box1.left) * (box1.bottom - box1.top)
        val box2Area = (box2.right - box2.left) * (box2.bottom - box2.top)
        val unionArea = box1Area + box2Area - intersectionArea

        return if (unionArea > 0) intersectionArea / unionArea else 0f
    }

    private fun applyNMS(detections: List<Detection>): List<Detection> {
        if (detections.isEmpty()) return emptyList()

        val sorted = detections.sortedByDescending { it.labels[0].confidence }.toMutableList()
        val result = mutableListOf<Detection>()

        while (sorted.isNotEmpty()) {
            val current = sorted.removeAt(0)
            result.add(current)

            val iterator = sorted.iterator()
            while (iterator.hasNext()) {
                val other = iterator.next()
                val iou = calculateIoU(current.boundingBox, other.boundingBox)
                if (iou > nmsIouThreshold) {
                    iterator.remove()
                }
            }
        }

        return result
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun close() {
        try {
            interpreter?.close()
            interpreter = null
            gpuDelegate?.close()
            gpuDelegate = null
            Log.d(TAG, "Interpreter and delegates closed")
        } catch (e: Exception) {
            Log.e(TAG, "Error closing interpreter", e)
        }
    }
}
