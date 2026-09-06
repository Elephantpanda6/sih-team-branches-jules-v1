package com.example.sihscrap.camera

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class CameraXAnalyzer(private val interpreter: Interpreter) : ImageAnalysis.Analyzer {

    private var lastAnalyzedTimestamp = 0L
    private val bufferSize = 224 * 224
    private val inputBuffer: ByteBuffer = ByteBuffer.allocateDirect(bufferSize).apply {
        order(ByteOrder.nativeOrder())
    }

    override fun analyze(image: ImageProxy) {
        val currentTimestamp = System.currentTimeMillis()
        if (currentTimestamp - lastAnalyzedTimestamp >= 1500) {
            try {
                if (image.format == android.graphics.ImageFormat.YUV_420_888) {
                    val yPlane = image.planes[0].buffer
                    inputBuffer.rewind()
                    
                    val limit = minOf(yPlane.remaining(), bufferSize)
                    val bytes = ByteArray(limit)
                    yPlane.get(bytes)
                    inputBuffer.put(bytes)
                    
                    if(limit < bufferSize) {
                         inputBuffer.put(ByteArray(bufferSize - limit))
                    }

                    val categoryOutput = Array(1) { FloatArray(4) }
                    val rustOutput = Array(1) { FloatArray(1) }
                    val outputs = mapOf(0 to categoryOutput, 1 to rustOutput)
                    
                    inputBuffer.rewind()
                    val inputs = arrayOf(inputBuffer)
                    interpreter.runForMultipleInputsOutputs(inputs, outputs)

                    lastAnalyzedTimestamp = currentTimestamp
                }
            } finally {
                image.close()
            }
        } else {
            image.close()
        }
    }
}
