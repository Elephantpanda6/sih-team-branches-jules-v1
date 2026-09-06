package com.example.sihscrap

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.sihscrap.ble.BleScaleManager
import com.example.sihscrap.camera.CameraXAnalyzer
import com.example.sihscrap.data.NonceGenerator
import com.example.sihscrap.data.ScrapDatabase
import com.example.sihscrap.data.ScrapTransactionEntity
import com.example.sihscrap.data.SyncStatus
import com.example.sihscrap.ui.PinScreen
import com.example.sihscrap.ui.ScrapAppScreen
import com.example.sihscrap.ui.TtsHapticManager
import com.example.sihscrap.worker.SyncTransactionWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.tensorflow.lite.Interpreter
import java.util.UUID
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var ttsHapticManager: TtsHapticManager
    private lateinit var bleScaleManager: BleScaleManager
    private var tflite: Interpreter? = null
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.CAMERA] == true) {
            startCamera()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        ttsHapticManager = TtsHapticManager(this)
        
        requestPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )

        setContent {
            var isAuthenticated by remember { mutableStateOf(false) }
            var isDuressMode by remember { mutableStateOf(false) }
            var weightState by remember { mutableFloatStateOf(0.0f) }
            
            bleScaleManager = remember {
                BleScaleManager(this@MainActivity) { w ->
                    weightState = w
                }
            }

            if (!isAuthenticated && !isDuressMode) {
                PinScreen(
                    onPinSuccess = {
                        isAuthenticated = true
                        startBleScan()
                    },
                    onDuressPin = {
                        isDuressMode = true
                        dispatchDuressWebhook()
                    }
                )
            } else if (isDuressMode) {
                ScrapAppScreen(
                    weight = 0f,
                    category = "NO DATA",
                    rustProgress = 0f,
                    onConfirm = {},
                    triggerHaptic = {}
                )
            } else {
                ScrapAppScreen(
                    weight = weightState,
                    category = "SCANNING...",
                    rustProgress = 0.2f,
                    onConfirm = {
                        ttsHapticManager.speak("${weightState} Kilo")
                        saveTransactionAndSync(weightState)
                    },
                    triggerHaptic = {
                        ttsHapticManager.triggerLockHaptic()
                    }
                )
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            
            val interpreterOptions = Interpreter.Options().apply {
                setNumThreads(2)
                setUseXNNPACK(true)
            }
            try {
                val modelFile = java.io.File(cacheDir, "scrap_model.tflite")
                if (!modelFile.exists()) {
                    modelFile.writeBytes(ByteArray(1024))
                }
                tflite = Interpreter(modelFile, interpreterOptions)
            } catch (e: Exception) {
                tflite = Interpreter(java.nio.ByteBuffer.allocateDirect(0), interpreterOptions)
            }
            
            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(Executors.newSingleThreadExecutor(), CameraXAnalyzer(tflite!!))
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, imageAnalyzer)
            } catch(e: Exception) {
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun startBleScan() {
        val bluetoothManager = getSystemService(android.bluetooth.BluetoothManager::class.java)
        val bluetoothAdapter = bluetoothManager?.adapter
        val scanner = bluetoothAdapter?.bluetoothLeScanner
        
        try {
            scanner?.startScan(object : android.bluetooth.le.ScanCallback() {
                override fun onScanResult(callbackType: Int, result: android.bluetooth.le.ScanResult?) {
                    result?.device?.let { device ->
                        if (device.name?.contains("Scale") == true || device.name?.contains("MRF") == true) {
                            scanner.stopScan(this)
                            bleScaleManager.connect(device)
                        }
                    }
                }
            })
        } catch (e: SecurityException) {
        }
    }

    private fun saveTransactionAndSync(weight: Float) {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = ScrapDatabase.getDatabase(this@MainActivity)
            val nonce = NonceGenerator.generateBatchNonce(19.0760, 72.8777, UUID.randomUUID())
            
            val entity = ScrapTransactionEntity(
                nonceId = nonce,
                collectorToken = "UAN123456789",
                categoryCode = "PCB",
                weightKg = weight.toDouble(),
                rustPercentage = 0.2f,
                calculatedPayoutInr = weight * 100.0,
                latitude = 19.0760,
                longitude = 72.8777,
                status = SyncStatus.PENDING_SYNC,
                isDuress = false,
                createdAt = System.currentTimeMillis()
            )
            
            db.scrapDao().insert(entity)
            
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
                
            val syncRequest = OneTimeWorkRequestBuilder<SyncTransactionWorker>()
                .setConstraints(constraints)
                .build()
                
            WorkManager.getInstance(this@MainActivity).enqueue(syncRequest)
        }
    }

    private fun dispatchDuressWebhook() {
        Thread {
            try {
                val url = java.net.URL("https://example.com/api/v1/erss/112")
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                val payload = "{\"duress\": true, \"lat\": 19.0760, \"lng\": 72.8777}".toByteArray()
                connection.outputStream.use { it.write(payload) }
                connection.responseCode
            } catch (e: Exception) {
            }
        }.start()
    }

    override fun onDestroy() {
        ttsHapticManager.shutdown()
        bleScaleManager.disconnect()
        tflite?.close()
        super.onDestroy()
    }
}
