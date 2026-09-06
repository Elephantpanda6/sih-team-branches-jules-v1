# SIHScrap — Smart Materials Recovery & Scrap Intake System

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-brightgreen.svg)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin%201.9.20-blue.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20(Material3)-orange.svg)](https://developer.android.com/jetpack/compose)
[![ML](https://img.shields.io/badge/ML-TensorFlow%20Lite%202.14-FF6F00.svg)](https://www.tensorflow.org/lite)
[![Protobuf](https://img.shields.io/badge/Serialization-Protocol%20Buffers%20v3-4285F4.svg)](https://protobuf.dev)

**SIHScrap** is an edge-first, offline-resilient Android application engineered for informal waste pickers, scrap collectors, and Material Recovery Facilities (MRFs). Developed for the **Smart India Hackathon (SIH)**, the application integrates on-device computer vision, hardware weighing scale integration over Bluetooth Low Energy (BLE), cryptographic anti-tamper nonces, and ultra-low-bandwidth sync to digitize and safeguard scrap intake transactions in field conditions.

---

## 🏗️ System Architecture

```mermaid
flowchart TD
    subgraph EdgeDevice ["Android Field Device (SIHScrap)"]
        A[PIN Screen / Duress Gate] -->|Valid PIN: 1234| B[Main Dashboard]
        A -->|Duress PIN: 9999| D[Silent Emergency Webhook\nERSS 112 + GPS]

        subgraph Sensors ["Hardware & Sensor Inputs"]
            BLE[BLE Smart Scale\nIEEE-11073 GATT 0x181D] -->|Real-time Weight| B
            CAM[CameraX YUV_420_888] -->|224x224 Y-Luma Stream| TFL[On-Device TFLite Model\nCategory + Rust Detection]
            TFL -->|Inference Output| B
        end

        subgraph UX ["Accessible Multimodal UX"]
            B -->|Hold 2s to Confirm| HAP[Waveform Haptic Feedback]
            B -->|Audio Readout| TTS[Text-to-Speech\nHindi / Marathi]
        end

        subgraph LocalStore ["Offline-First Persistence"]
            B -->|Transaction Details| NONCE[SHA-256 Nonce Generator\nGPS + UUID + Epoch + Entropy]
            NONCE --> ROOM[Room SQLite DB\nStatus: PENDING_SYNC]
        end

        subgraph SyncEngine ["Background Synchronization"]
            ROOM --> WM[WorkManager Job\nRequires Network Connection]
            WM --> PROTO[Protobuf Serializer\nScrapIntakePayload < 310B]
        end
    end

    subgraph Cloud ["Central Processing & Backend"]
        PROTO -->|HTTP POST application/x-protobuf| API["/api/v1/transactions/ingest"]
        API --> DB[(Central Registry / MRF Ledger)]
    end
```

---

## 🌟 Key Features

### 1. ⚖️ Hardware Scale Integration (BLE GATT)
- Automatically scans for and connects to peripheral scales matching names like `"Scale"` or `"MRF"`.
- Subscribes to the standard Bluetooth SIG **Weight Scale Service** (`0x181D`) and **Weight Measurement Characteristic** (`0x2A98`).
- Decodes **IEEE-11073 16-bit SFLOAT** payload structures (extracting 12-bit signed mantissa and 4-bit two's-complement exponent) for real-time decimal precision without manual weight tampering.

### 2. 🧠 On-Device Edge ML (TensorFlow Lite & CameraX)
- Integrates `androidx.camera` with a zero-copy direct buffer analysis pipeline.
- Throttled inference execution (every 1500 ms) using **XNNPACK** multi-threaded execution to prevent thermal throttling on low-spec field smartphones.
- **Dual-Head Output**:
  - **Classification**: Recognizes scrap types (e.g., PCB, Mobile Phones, Brass, Copper, Lithium-Ion, Lead Batteries).
  - **Regression**: Measures corrosion/rust degradation percentage to calculate payout deductions accurately.

### 3. 🚨 Operator Safety & Silent Duress Protocol
- Dual-PIN authentication entry barrier:
  - **Standard PIN (`1234`)**: Unlocks full scanning and intake features.
  - **Duress PIN (`9999`)**: Activates decoy operational screen while silently transmitting an emergency distress alert via background thread to the emergency dispatch backend (`/api/v1/erss/112`) with active GPS coordinates.

### 4. 📴 Offline-First Resilience & Protobuf Sync
- Complete offline intake workflow backed by **Room SQLite**.
- Every record is queued locally with `SyncStatus.PENDING_SYNC`.
- Transactions serialize into binary **Protocol Buffers** (`ScrapIntakePayload`), maintaining a payload footprint under **310 bytes**—optimized for unreliable 2G/3G connectivity in rural or industrial collection points.
- Managed by Android **WorkManager** with automatic exponential backoff and network reconnection triggers.

### 5. 🗣️ Multimodal Accessibility for Waste Pickers
- **Text-to-Speech (TTS)**: Verbal readouts in regional Indian languages (**Hindi** `hi-IN` with automatic fallback to **Marathi** `mr-IN`) confirming weights and transactions for low-literacy operators.
- **Waveform Haptics**: Rich vibration patterns (`VibrationEffect.createWaveform`) confirm transaction lock-in.
- **Hold-to-Confirm Interaction**: 2-second press-and-hold button prevents accidental taps in chaotic field environments.

### 6. 🛡️ Cryptographic Nonce & Anti-Replay Security
- Prevents double-spending, fake intake receipts, and replay attacks across disconnected nodes.
- Each transaction generates a cryptographic SHA-256 hash derived from:
  $$\text{Nonce} = \text{SHA-256}(\text{Latitude}, \text{Longitude} : \text{Device UUID} : \text{Epoch Timestamp} : \text{Random Hex Entropy})$$

---

## 📁 Repository Structure

```
.
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml          # Permissions (Camera, BLE, Location, Internet)
│   │   ├── java/com/example/sihscrap/
│   │   │   ├── MainActivity.kt          # Lifecycle, permission flow, Compose host
│   │   │   ├── ble/
│   │   │   │   └── BleScaleManager.kt   # BLE GATT connection & IEEE-11073 SFLOAT parser
│   │   │   ├── camera/
│   │   │   │   └── CameraXAnalyzer.kt   # Camera frame buffer & TFLite multi-output runner
│   │   │   ├── data/
│   │   │   │   ├── NonceGenerator.kt    # SHA-256 batch cryptographic nonce generator
│   │   │   │   ├── ScrapDao.kt          # Room Database Access Object
│   │   │   │   ├── ScrapDatabase.kt     # Room Database singleton instance
│   │   │   │   └── ScrapTransactionEntity.kt # Transaction entity definition & SyncStatus
│   │   │   ├── ui/
│   │   │   │   ├── PinScreen.kt         # Numpad authentication & duress trigger
│   │   │   │   ├── ScrapAppScreen.kt    # Main dashboard, category grid, hold-to-confirm
│   │   │   │   └── TtsHapticManager.kt  # Multilingual TTS & tactile waveform engine
│   │   │   └── worker/
│   │   │       └── SyncTransactionWorker.kt # WorkManager Protobuf sync daemon
│   │   ├── proto/
│   │   │   └── scrap_payload.proto      # Protocol Buffer contract for transaction intake
│   │   └── res/                         # Strings, themes, and application icons
│   └── build.gradle.kts                 # App dependencies, KSP, and Protobuf compiler tasks
├── gradle/wrapper/                      # Gradle wrapper binaries & properties
├── build.gradle.kts                     # Root build configuration
├── settings.gradle.kts                  # Project settings & dependency repositories
└── README.md                            # Project documentation
```

---

## 🛠️ Tech Stack & Dependencies

| Category | Technology | Purpose |
|---|---|---|
| **Language** | Kotlin 1.9.20 | Modern, type-safe development |
| **UI Framework** | Jetpack Compose (BOM 2023.10.01) + Material3 | Modern reactive UI |
| **Local Database** | Android Room 2.6.1 + KSP | SQLite abstraction for offline storage |
| **Camera & Vision** | CameraX 1.3.0 | Hardware camera abstraction & frame analysis |
| **Edge ML** | TensorFlow Lite 2.14.0 (with XNNPACK) | On-device scrap categorization & rust detection |
| **Serialization** | Protocol Buffers (Lite) 3.24.4 | Low-overhead network payloads (<310 bytes) |
| **Background Sync** | Android WorkManager 2.9.0 | Guaranteed background transaction uploading |
| **Hardware Link** | Android BLE (Bluetooth Low Energy) | Real-time weight data ingest from smart scales |
| **Accessibility** | Android TTS & VibratorManager | Regional voice feedback (Hindi/Marathi) & haptics |

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio**: Hedgehog (2023.1.1) or newer
- **Android SDK**: Compile SDK 34, Min SDK 24
- **JDK**: Java 17 (recommended for Gradle 8.x)
- **Physical Device**: Required for testing Bluetooth Low Energy (BLE) peripheral discovery and CameraX streams.

### Build and Install
1. **Clone the repository:**
   ```bash
   git clone https://github.com/Elephantpanda6/sih-team-branches-jules-v1.git
   cd sih-team-branches-jules-v1
   ```

2. **Compile the Protocol Buffer schemas & build debug APK:**
   - **Linux / macOS:**
     ```bash
     ./gradlew assembleDebug
     ```
   - **Windows:**
     ```cmd
     gradlew.bat assembleDebug
     ```

3. **Install to connected device:**
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 🧪 Testing the Prototype

1. **Authentication:**
   - Enter `1234` on the numeric keypad to unlock standard operation.
   - Enter `9999` to simulate an operator coercion / duress alarm.
2. **Scale Connection:**
   - Power on a compatible BLE scale broadcasting service `0x181D`.
   - The device automatically detects and locks onto scales advertising `"Scale"` or `"MRF"`.
3. **Hold-to-Confirm:**
   - Press and hold the green confirmation button for 2 seconds to trigger haptic feedback, voice announcement, and local database storage.
4. **Offline Synchronization:**
   - Enable Airplane mode, submit transactions, and verify records in Room with status `PENDING_SYNC`.
   - Re-enable data connectivity to observe WorkManager transmitting protobuf payloads to the ingestion endpoint.

---

## 📄 License
This project was developed for the **Smart India Hackathon (SIH)**.
