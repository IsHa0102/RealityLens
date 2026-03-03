package com.example.realitylens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.CheckBox
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.widget.Toast

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var insightText: TextView
    private lateinit var scanButton: Button
    private lateinit var historyButton: Button
    private lateinit var confidenceBar: ProgressBar
    private lateinit var confidenceText: TextView
    private lateinit var voiceToggle: CheckBox
    private lateinit var cameraExecutor: ExecutorService

    private var tts: TextToSpeech? = null

    private var latestLabel: String? = null
    private var latestConfidence: Float = 0f

    private val funFacts: MutableMap<String, String> = mutableMapOf()

    private fun loadFunFactsFromJson() {
        try {
            val inputStream = assets.open("funfacts.json")
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val jsonObject = org.json.JSONObject(jsonString)

            funFacts.clear()
            val keys = jsonObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = jsonObject.getString(key)
                funFacts[key.lowercase()] = value
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        loadFunFactsFromJson()
        previewView = findViewById(R.id.previewView)
        insightText = findViewById(R.id.insightText)
        scanButton = findViewById(R.id.scanButton)
        historyButton = findViewById(R.id.historyButton)
        confidenceBar = findViewById(R.id.confidenceBar)
        confidenceText = findViewById(R.id.confidenceText)
        voiceToggle = findViewById(R.id.voiceToggle)

        cameraExecutor = Executors.newSingleThreadExecutor()

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                100
            )
        }

        scanButton.setOnClickListener {
            val label = latestLabel
            if (label == null) {
                insightText.text = "I couldn't clearly see anything. Hold the object steady and try again."
                confidenceBar.progress = 0
                confidenceText.text = "Confidence: --"
            } else {
                val confidencePercentRaw = latestConfidence * 100
                val confidencePercent = String.format("%.1f", confidencePercentRaw)
                val key = label.lowercase()
                val fact = funFacts[key] ?: "Everyday objects all have stories—this one just hasn’t been added yet."

                // Update UI text
                insightText.text = "Looks like: $label ($confidencePercent%)\nFun fact: $fact"

                // Update confidence bar and label
                val progress = confidencePercentRaw.toInt().coerceIn(0, 100)
                confidenceBar.progress = progress
                confidenceText.text = "Confidence: $confidencePercent%"

                // Save history entry with screenshot
                val imagePath = captureAndSaveFrame()
                HistoryStore.entries.add(
                    HistoryEntry(
                        label = label,
                        confidencePercent = confidencePercent,
                        fact = fact,
                        imagePath = imagePath,
                        timestamp = System.currentTimeMillis()
                    )
                )

                // Speak out the result if enabled
               if (voiceToggle.isChecked) {
    val toSpeak = "Looks like $label. $fact"
    Toast.makeText(this, "Speaking: $label", Toast.LENGTH_SHORT).show()
    tts?.speak(toSpeak, TextToSpeech.QUEUE_FLUSH, null, "realitylens_tts")
}
            }
        }

        historyButton.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({

            val cameraProvider = cameraProviderFuture.get()

            // Preview Use Case
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            // Analyzer Use Case
            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            // ML Kit Image Labeler
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)

            imageAnalyzer.setAnalyzer(cameraExecutor) { imageProxy ->

                val mediaImage = imageProxy.image
                if (mediaImage != null) {

                    val image = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees
                    )

                    labeler.process(image)
                        .addOnSuccessListener { labels ->
                            if (labels.isNotEmpty()) {
                                val top = labels[0]
                                latestLabel = top.text
                                latestConfidence = top.confidence
                            } else {
                                latestLabel = null
                                latestConfidence = 0f
                            }
                        }
                        .addOnFailureListener { e ->
                            e.printStackTrace()
                            runOnUiThread {
                                insightText.text = "Detection error: ${e.localizedMessage}"
                            }
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                } else {
                    imageProxy.close()
                }
            }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageAnalyzer
            )

        }, ContextCompat.getMainExecutor(this))
    }

    private fun allPermissionsGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        tts?.shutdown()
    }

    private fun captureAndSaveFrame(): String? {
        val bitmap: Bitmap = previewView.bitmap ?: return null

        return try {
            val dir = File(filesDir, "history")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
