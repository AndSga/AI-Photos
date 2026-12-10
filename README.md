# AI-Photos

An Android application designed to detect AI-generated and manipulated images directly on-device by combining deep learning inference (**EfficientNet-B0** via ONNX Runtime) with frequency-domain artifact analysis (**2D Fast Fourier Transform**).

## Key Features

- **On-Device Neural Inference:** Runs a pre-trained `EfficientNet-B0` model in ONNX format locally on the device (`OnnxClassifier`), ensuring low latency and zero cloud dependency for image classification.
- **Frequency-Domain Analysis (FFT):** Computes and renders the 2D Fast Fourier Transform spectrum (`FftRenderer`) to highlight periodic artifacts and high-frequency anomalies typical of synthetic image generation.
- **Unified Image Forensics Pipeline:** Aggregates spatial/model predictions and spectral features into a structured evaluation (`ImageAnalyzer`, `AnalysisResult`).
- **Local User Authentication & OTP Flow:** Implements a full local account management system backed by SQLite (`DBHelper`), including sign-up, login, password recovery, and OTP verification.

## Project Structure

```text
app/src/main/
├── assets/models/
│   └── EfficientNet-B0.onnx          # Pre-trained ONNX model for on-device inference
├── java/com/andrea/aiphotos/
│   ├── model/
│   │   └── User.java                 # User entity model
│   ├── utils/
│   │   ├── AnalysisResult.java       # Data container for classification & spectral scores
│   │   ├── FftRenderer.java          # 2D FFT computation and spectrum visualization
│   │   ├── ImageAnalyzer.java        # Core analysis pipeline coordinating ML and FFT
│   │   ├── OnnxClassifier.java       # ONNX Runtime session management and tensor preprocessing
│   │   └── Utils.java                # Shared helper utilities
│   ├── BaseActivity.java             # Base activity configuration and shared UI logic
│   ├── MainActivity.java             # Entry point & user login
│   ├── SignUpActivity.java           # User registration
│   ├── ForgotPwdActivity.java        # Password reset request
│   ├── OtpVerifyActivity.java        # One-Time Password verification screen
│   ├── OtpCode.java                  # OTP generation/validation logic
│   ├── NewPwdActivity.java           # New password setup
│   ├── InsertActivity.java           # Image selection / upload interface
│   ├── CheckActivity.java            # Detailed forensics & classification results view
│   └── DBHelper.java                 # SQLite database schema and CRUD operations
└── res/                              # XML layouts, drawables, themes, and string resources
```

## Tech Stack

**Language:** Java

**Platform:** Android SDK

**Build System:** Gradle (Kotlin DSL with Version Catalog libs.versions.toml)

**Machine Learning:** ONNX Runtime (EfficientNet-B0.onnx)

**Signal Processing:** Custom 2D Fast Fourier Transform (FftRenderer)

**Local Storage:** Android SQLite (DBHelper)

## Getting Started

### Prerequisites

Android Studio (Ladybug or newer recommended)

JDK 17 (or the version configured in gradle/gradle-daemon-jvm.properties)

Android device or emulator

### Installation & Build

Clone the repository:

```Bash
git clone [https://github.com/AndSga/AI-Photos.git](https://github.com/AndSga/AI-Photos.git)
cd AI-Photos
```

Open the project in Android Studio and let Gradle sync the dependencies defined in gradle/libs.versions.toml.

Build and run the debug APK on a connected device or emulator:

```Bash
./gradlew assembleDebug
