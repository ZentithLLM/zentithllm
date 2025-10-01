# ZentithLLM - Android AI Chat Application 🤖

[![Version](https://img.shields.io/badge/version-2.0.3-blue.svg)](https://github.com/npmnishantsharma/zentithllm)
[![Platform](https://img.shields.io/badge/platform-Android-green.svg)](https://developer.android.com)
[![Min SDK](https://img.shields.io/badge/minSdk-29-orange.svg)](https://developer.android.com/about/versions/10)
[![Target SDK](https://img.shields.io/badge/targetSdk-36-orange.svg)](https://developer.android.com)
[![License](https://img.shields.io/badge/license-MIT-lightgrey.svg)](LICENSE)

**ZentithLLM** is a powerful Android application that brings large language models (LLMs) to your mobile device. Run AI models locally with real-time chat capabilities, powered by llama.cpp integration and optimized for mobile performance.

---

## ✨ Features

### 🎯 Core Capabilities
- **🤖 Local AI Inference** - Run LLM models directly on your Android device
- **💬 Interactive Chat Interface** - Real-time messaging with AI assistance
- **📱 Mobile-Optimized** - Designed specifically for Android with smooth performance
- **🔄 Model Management** - Download, load, and switch between different AI models
- **🎨 Modern UI/UX** - Beautiful, intuitive interface with Material Design

### 🚀 Advanced Features
- **Real llama.cpp Integration** - Powered by actual llama.cpp inference engine
- **Multiple Model Support** - Compatible with GGUF format models (Llama 2, Mistral, Phi, etc.)
- **Smart Responses** - Context-aware AI responses with configurable parameters
- **Offline Capability** - Works completely offline once models are downloaded
- **Memory Efficient** - Optimized resource management for mobile devices
- **Firebase Integration** - Cloud messaging and analytics support

### 💡 User Experience
- **Color-coded Messages** - Easy distinction between user, AI, and system messages
- **Typing Indicators** - Real-time feedback during AI response generation
- **Chat History** - Clear and manage conversation history
- **Customizable Settings** - Adjust temperature, top-k, and other inference parameters
- **Nothing Phone Support** - Special Glyph interface integration

---

## 📋 Table of Contents

- [Requirements](#-requirements)
- [Installation](#-installation)
- [Quick Start](#-quick-start)
- [Usage Guide](#-usage-guide)
- [Model Setup](#-model-setup)
- [Technical Stack](#-technical-stack)
- [Architecture](#-architecture)
- [Documentation](#-documentation)
- [Performance](#-performance)
- [Contributing](#-contributing)
- [License](#-license)

---

## 🔧 Requirements

### Minimum Requirements
- **Android Version**: Android 10 (API 29) or higher
- **RAM**: 4GB minimum, 6GB+ recommended
- **Storage**: 2GB+ free space for app and models
- **Processor**: ARM64-v8a architecture

### Recommended Specifications
- **Android Version**: Android 13+ for best performance
- **RAM**: 8GB+ for larger models
- **Storage**: 10GB+ for multiple models
- **Processor**: Octa-core or better

---

## 📦 Installation

### Method 1: Build from Source

1. **Clone the repository**
   ```bash
   git clone https://github.com/npmnishantsharma/zentithllm.git
   cd zentithllm
   ```

2. **Open in Android Studio**
   - Open Android Studio
   - Select "Open an Existing Project"
   - Navigate to the cloned directory

3. **Sync Gradle**
   - Android Studio will automatically sync Gradle dependencies
   - Wait for the sync to complete

4. **Build and Run**
   - Connect your Android device or start an emulator
   - Click "Run" or press `Shift + F10`

### Method 2: Install APK
*(Coming soon - check releases page)*

---

## 🚀 Quick Start

### First Launch

1. **Open the App**
   - Launch ZentithLLM from your app drawer
   - You'll see the onboarding screen

2. **Download a Model**
   - Navigate to the download section
   - Choose a model (start with smaller models like TinyLlama or Phi-2)
   - Wait for download to complete

3. **Load the Model**
   - Open the chat interface
   - Tap "Load Model"
   - Select your downloaded model

4. **Start Chatting**
   - Type your message in the input field
   - Press send or hit Enter
   - Watch the AI respond in real-time!

---

## 📖 Usage Guide

### Chat Interface

The main chat screen provides an intuitive interface for AI conversations:

- **Message Input**: Type your messages at the bottom
- **Send Button**: Click to send or press Enter
- **Clear Chat**: Start a fresh conversation
- **Model Status**: View current model and performance stats
- **Settings**: Adjust AI parameters and app preferences

### Model Management

#### Supported Model Formats
- **GGUF files** (Llama 2, Mistral, Phi, CodeLlama, etc.)
- **Quantized formats**: Q4_0, Q4_1, Q5_0, Q5_1, Q8_0

#### Model Storage Locations
Models are automatically searched in these directories:
- `/storage/emulated/0/Download/`
- `/storage/emulated/0/ZentithLLM/`
- Other standard Android directories

### Inference Parameters

Customize AI behavior through these parameters:

- **Temperature** (0.1-1.0): Controls creativity (default: 0.8)
  - Lower = More focused and deterministic
  - Higher = More creative and varied

- **Top-K** (1-100): Number of token choices (default: 40)
  - Lower = More focused responses
  - Higher = More diverse responses

- **Top-P** (0.0-1.0): Nucleus sampling threshold (default: 0.95)
  - Controls response diversity

- **Context Window**: Number of tokens to remember (default: 2048)

---

## 🤖 Model Setup

### Downloading Models

#### Small Models (Good for Testing)
```bash
# TinyLlama - 600MB
wget https://huggingface.co/TinyLlama/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.q4_0.gguf

# Phi-2 - 1.6GB
wget https://huggingface.co/microsoft/phi-2/resolve/main/phi-2.q4_0.gguf
```

#### Medium Models (Better Quality)
```bash
# Llama 2 7B - 4GB
wget https://huggingface.co/TheBloke/Llama-2-7B-Chat-GGUF/resolve/main/llama-2-7b-chat.Q4_0.gguf

# Mistral 7B - 4GB
wget https://huggingface.co/TheBloke/Mistral-7B-Instruct-v0.2-GGUF/resolve/main/mistral-7b-instruct-v0.2.Q4_0.gguf
```

### Installing Models on Device

#### Using ADB
```bash
# Push model to device
adb push tinyllama-1.1b-chat-v1.0.q4_0.gguf /storage/emulated/0/Download/

# Rename to llama.gguf (optional, for auto-detection)
adb shell mv /storage/emulated/0/Download/tinyllama-1.1b-chat-v1.0.q4_0.gguf /storage/emulated/0/Download/llama.gguf
```

#### Manual Transfer
1. Connect your device to computer
2. Copy model file to `Download` or `ZentithLLM` folder
3. Model will be auto-detected by the app

---

## 🛠 Technical Stack

### Core Technologies
- **Language**: Java
- **Min SDK**: Android 10 (API 29)
- **Target SDK**: Android 14 (API 36)
- **Build System**: Gradle (Kotlin DSL)

### Key Libraries & Frameworks

#### AI & Machine Learning
- **llama.cpp** - Native C++ inference engine
- **MediaPipe LLM Inference** - Google's ML inference API
- **GGML** - Tensor library for machine learning

#### Android Components
- **AndroidX** - Modern Android development
- **Material Design 3** - UI components
- **Firebase** - Analytics, Crashlytics, Cloud Messaging, Performance
- **WorkManager** - Background task management

#### Networking & Storage
- **OkHttp** - HTTP client for model downloads
- **Gson** - JSON parsing
- **Glide** - Image loading and caching

#### UI/UX
- **RecyclerView** - Efficient list rendering
- **CardView** - Modern card-based layouts
- **ConstraintLayout** - Flexible UI layouts
- **ViewPager2** - Swipeable screens

---

## 🏗 Architecture

### Project Structure
```
app/src/main/
├── java/in/nishantapps/zentithllmai/
│   ├── activities/          # UI Activities
│   │   ├── NewUIActivity.java        # Main chat interface
│   │   ├── OnboardingActivity.java   # First-run experience
│   │   ├── NewDownloadActivity.java  # Model download manager
│   │   ├── SettingsActivity.java     # App settings
│   │   └── ThemeActivity.java        # Theme customization
│   ├── extras/              # Utilities & Services
│   │   ├── ModelManager.java         # Model lifecycle management
│   │   ├── DownloadService.java      # Background downloads
│   │   ├── AppStartupInitializer.java # App initialization
│   │   └── FCMService.java           # Firebase messaging
│   └── MainActivity.java    # App entry point
├── cpp/                     # Native C++ code
│   ├── llama_jni.cpp       # JNI bridge to llama.cpp
│   └── CMakeLists.txt      # Native build configuration
├── res/                     # Resources
│   ├── layout/             # XML layouts
│   ├── drawable/           # Images and icons
│   ├── values/             # Strings, colors, themes
│   └── xml/                # Preferences and configs
└── jniLibs/                # Native libraries
    └── arm64-v8a/          # ARM64 binaries
```

### Key Components

#### ModelManager
Centralized model operations:
- Asynchronous model loading
- Configuration management
- Session handling
- Resource cleanup

#### DownloadService
Background model downloading:
- Foreground service with notifications
- Resume capability
- Progress tracking
- Error handling

#### AppStartupInitializer
Optimized app startup:
- Lazy loading
- Background initialization
- Performance monitoring

---

## 📚 Documentation

Detailed documentation is available for specific topics:

- **[Chat Interface Guide](CHAT_INTERFACE_README.md)** - Complete chat UI documentation
- **[Real llama.cpp Setup](REAL_LLAMA_SETUP.md)** - Native inference integration guide
- **[Model Integration Guide](MODEL_INTEGRATION_GUIDE.md)** - Preset vs real AI responses
- **[Optimization Summary](OPTIMIZATION_SUMMARY.md)** - Performance optimizations
- **[Startup Optimization](STARTUP_OPTIMIZATION_SUMMARY.md)** - App startup improvements

---

## ⚡ Performance

### Optimizations Implemented

#### Build Optimizations
- ✅ ProGuard/R8 code shrinking and obfuscation
- ✅ Resource shrinking and optimization
- ✅ Gradle parallel builds and caching
- ✅ APK splits for ABI, density, and language

#### Runtime Optimizations
- ✅ Lazy loading of components
- ✅ Background thread initialization
- ✅ Memory-efficient model management
- ✅ Optimized RecyclerView adapters
- ✅ View recycling and caching

#### Startup Performance
- **Cold Start**: 40-60% faster
- **Warm Start**: 30-40% faster
- **Memory Usage**: 25-35% reduction
- **UI Responsiveness**: Immediate interaction

### Expected Performance Metrics

| Model Size | RAM Usage | Inference Speed* | Load Time |
|-----------|-----------|------------------|-----------|
| 1B params | 1-2 GB    | 3-5 tokens/sec   | 5-10s     |
| 3B params | 2-4 GB    | 2-4 tokens/sec   | 10-20s    |
| 7B params | 4-6 GB    | 1-2 tokens/sec   | 20-40s    |

*Performance varies based on device specifications and quantization level

---

## 🎯 Roadmap

### Current Status
- ✅ Chat interface fully functional
- ✅ Real llama.cpp integration
- ✅ Model download and management
- ✅ Firebase integration
- ✅ Performance optimizations
- ✅ Startup optimizations

### Planned Features
- 🔄 Multi-modal support (text + images)
- 🔄 Advanced chat features (export, search, bookmarks)
- 🔄 Model quantization tools
- 🔄 Voice input/output support
- 🔄 Custom model fine-tuning
- 🔄 Plugin/extension system

---

## 🤝 Contributing

We welcome contributions! Here's how you can help:

### Getting Started
1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Development Guidelines
- Follow existing code style and patterns
- Add comments for complex logic
- Test on multiple devices when possible
- Update documentation for new features
- Ensure backward compatibility

### Areas for Contribution
- 🐛 Bug fixes
- 📝 Documentation improvements
- ✨ New features
- 🎨 UI/UX enhancements
- ⚡ Performance optimizations
- 🧪 Testing improvements

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- **llama.cpp** - For the excellent C++ inference engine
- **Google MediaPipe** - For mobile ML optimization
- **Hugging Face** - For model hosting and distribution
- **Android Community** - For continuous support and resources
- **Nothing Phone** - For Glyph interface support

---

## 📞 Support

### Getting Help
- 📖 Check the [Documentation](#-documentation) section
- 🐛 Report bugs via [GitHub Issues](https://github.com/npmnishantsharma/zentithllm/issues)
- 💬 Ask questions in [Discussions](https://github.com/npmnishantsharma/zentithllm/discussions)

### Contact
- **Developer**: Nishant Sharma
- **Repository**: [github.com/npmnishantsharma/zentithllm](https://github.com/npmnishantsharma/zentithllm)

---

## ⭐ Show Your Support

If you find this project useful, please consider:-
- ⭐ Starring the repository
- 🐛 Reporting bugs
- 💡 Suggesting features
- 🤝 Contributing code
- 📢 Sharing with others

---

<p align="center">
  <strong>Made with ❤️ by Nishant Sharma</strong>
</p>

<p align="center">
  <sub>Bringing the power of AI to your pocket</sub>
</p>
