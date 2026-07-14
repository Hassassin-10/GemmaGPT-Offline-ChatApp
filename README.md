# GemmaGPT — Offline Android AI Assistant

> **100% offline** · Powered by **Gemma 3n E4B** · Built with Jetpack Compose + MediaPipe

GemmaGPT is a production-ready AI chat application that runs entirely on your Android device. No internet connection is required after model setup. Your conversations never leave your phone.

## Screenshots

<table align="center">
  <tr>
    <td align="center">
      <img src="public/home.jpg" alt="Home Screen" width="280"/>
      <br>
      <b>🏠 Home</b>
    </td>
    <td align="center">
      <img src="public/chat.jpg" alt="Chat Screen" width="280"/>
      <br>
      <b>💬 Chat</b>
    </td>
  </tr>

  <tr>
    <td align="center">
      <img src="public/model.jpg" alt="Model Manager" width="280"/>
      <br>
      <b>🧠 Model Manager</b>
    </td>
    <td align="center">
      <img src="public/settings.jpg" alt="Settings" width="280"/>
      <br>
      <b>⚙️ Settings</b>
    </td>
  </tr>

  <tr>
    <td align="center" colspan="2">
      <img src="public/start.jpg" alt="Splash Screen" width="280"/>
      <br>
      <b>🚀 Splash Screen</b>
    </td>
  </tr>
</table>


## Features

| Feature                              | Status |
| ------------------------------------ | ------ |
| Streaming chat with stop button      | ✅ P0  |
| Multimodal image Q&A                 | ✅ P0  |
| File analysis (PDF, TXT, MD, code)   | ✅ P0  |
| Conversation persistence (Room)      | ✅ P0  |
| Multiple chat sessions + search      | ✅ P0  |
| Model import via SAF (.task)         | ✅ P0  |
| Light / Dark / AMOLED + Material You | ✅ P0  |
| Offline RAG Knowledge Base           | ✅ P1  |
| Voice input (push-to-talk)           | ✅ P1  |
| Markdown rendering                   | ✅ P1  |
| Export conversations                 | ✅ P1  |

---

## Minimum Requirements

| Requirement            | Value                            |
| ---------------------- | -------------------------------- |
| Android version        | 8.0 (API 26)                     |
| Target SDK             | Android 15 (API 35)              |
| RAM (recommended)      | 8 GB+ for Gemma 3n E4B           |
| Storage                | ~5 GB for model                  |
| SoC (best performance) | Snapdragon 8 Gen 2 or equivalent |

---



## Model Download Instructions

### Gemma 3n E2B — LiteRT-LM (Recommended)

1. Visit: **https://huggingface.co/google/gemma-3n-E2B-it-litert-lm**
2. Accept the Google / Gemma license agreement
3. Download the `.litertlm` file (~2–3 GB)
4. Transfer to your Android device (or download directly via browser on the device)

> **Note:** This model uses the LiteRT-LM runtime (`com.google.ai.edge.litertlm`),  
> which is the recommended successor to MediaPipe LLM Inference as of 2026.

---

## Import the Model

1. Open GemmaGPT → tap the **memory icon** (top-right)
2. Tap **"Import Model (.task)"**
3. Navigate to your downloaded `.task` file
4. Wait for the copy to complete
5. Restart the app — the model will load on splash screen

---

## RAG Knowledge Base Setup (Optional)

The Knowledge Base feature requires the **MiniLM-L6-v2** embedding model:

1. Download from: **https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2/resolve/main/onnx/model.onnx** (convert to .tflite using TFLite converter)
   - Or download a pre-converted version from community resources
2. Rename the file to `minilm_l6.tflite`
3. Place it in: `app/src/main/assets/minilm_l6.tflite`
4. Rebuild the app

Without this model, you can still import documents, but RAG-based context injection will be disabled.

---

## Build Instructions

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK 35
- Kotlin 2.2.0

### Steps

```bash
# 1. Clone the repository
git clone <your-repo-url>
cd GemmaGPT

# 2. Open in Android Studio
# File → Open → select the GemmaGPT directory

# 3. Sync Gradle
# Android Studio will auto-sync. If not: File → Sync Project with Gradle Files

# 4. Build debug APK
./gradlew assembleDebug

# 5. Install on device
./gradlew installDebug
```

### Release Build

```bash
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

---

## Architecture

```
app/
├── ai/                    ← GemmaEngine, VisionPipeline, EmbeddingEngine
├── rag/                   ← Chunker, VectorStore, Retriever
├── data/
│   ├── local/             ← Room (entities, DAOs, TypeConverters, AppDatabase)
│   ├── repository/        ← Repository implementations
│   └── worker/            ← IndexingWorker (WorkManager)
├── domain/
│   ├── model/             ← Pure Kotlin data classes
│   ├── repository/        ← Repository interfaces
│   └── usecase/           ← Business logic
├── presentation/
│   ├── chat/              ← Chat screen + ViewModel
│   ├── home/              ← Home screen + ViewModel
│   ├── knowledgebase/     ← KB screen + ViewModel
│   ├── modelmanager/      ← Model Manager screen + ViewModel
│   ├── settings/          ← Settings screen + ViewModel
│   ├── splash/            ← Splash screen + ViewModel
│   └── theme/             ← Material3 theme + typography
├── navigation/            ← Route + AppNavHost
├── di/                    ← Hilt modules
└── utils/                 ← FileUtils, DateUtils
```

---

## Performance Targets

| Metric              | Target                         |
| ------------------- | ------------------------------ |
| First token latency | ≤ 2s (Snapdragon 8 Gen 2, GPU) |
| Scroll FPS          | 60fps with 200+ messages       |
| Image preprocessing | < 500ms                        |
| LLM memory release  | After 5 min in background      |

---

## Troubleshooting

**"Model not loaded" on splash screen**
→ Open Model Manager and import your `.task` file first.

**App crashes on model load**
→ Your device may have insufficient RAM. Try Gemma 2B instead of 3n E4B.

**RAG not working**
→ Add `minilm_l6.tflite` to `assets/` and rebuild. See RAG setup above.

**GPU backend falls back to CPU**
→ Normal on non-Snapdragon devices. CPU inference is slower but functional.

---

## License

This project is for personal/educational use. Gemma models are subject to Google's [Gemma Terms of Use](https://ai.google.dev/gemma/terms).
