# ZentithLLM - Architecture Overview

## 📋 Table of Contents
- [Executive Summary](#executive-summary)
- [System Architecture](#system-architecture)
- [Module Structure](#module-structure)
- [Core Components](#core-components)
- [Technology Stack](#technology-stack)
- [Data Flow](#data-flow)
- [Design Patterns](#design-patterns)
- [Performance Optimizations](#performance-optimizations)
- [Security Considerations](#security-considerations)

---

## Executive Summary

**ZentithLLM** is a sophisticated Android application that enables local AI inference on mobile devices. It combines two powerful AI inference engines:
- **MediaPipe LLM Inference** for `.task` model files
- **llama.cpp** for GGUF quantized models (Llama, Mistral, Phi, etc.)

### Key Characteristics
- **Application Type**: Native Android Mobile Application
- **Target SDK**: Android 14 (API 36)
- **Min SDK**: Android 10 (API 29)
- **Primary Language**: Java
- **Build System**: Gradle (Kotlin DSL)
- **Architecture**: Multi-module, layered architecture with MVVM patterns
- **Version**: 2.0.5 (Version Code: 15)

---

## System Architecture

### High-Level Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                     ZentithLLM Application                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │                 Presentation Layer                        │ │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐   │ │
│  │  │ Activities   │  │  Adapters    │  │  Fragments   │   │ │
│  │  │              │  │              │  │              │   │ │
│  │  │ • NewUI      │  │ • Message    │  │ • Bottom     │   │ │
│  │  │ • Settings   │  │ • ChatHist   │  │   Sheets     │   │ │
│  │  │ • Onboarding │  │ • Model      │  │              │   │ │
│  │  │ • Download   │  │ • Theme      │  │              │   │ │
│  │  └──────────────┘  └──────────────┘  └──────────────┘   │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │                  Business Logic Layer                     │ │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐   │ │
│  │  │  Managers    │  │   Handlers   │  │   Services   │   │ │
│  │  │              │  │              │  │              │   │ │
│  │  │ • Model      │  │ • Inference  │  │ • Download   │   │ │
│  │  │ • Chat       │  │ • Command    │  │ • FCM        │   │ │
│  │  │ • Theme      │  │              │  │              │   │ │
│  │  └──────────────┘  └──────────────┘  └──────────────┘   │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │                   AI Inference Layer                      │ │
│  │  ┌──────────────────────┐  ┌──────────────────────────┐  │ │
│  │  │  MediaPipe LLM       │  │    llama.cpp (Native)    │  │ │
│  │  │  (Java/Android)      │  │    (C++/JNI)             │  │ │
│  │  │                      │  │                          │  │ │
│  │  │  • LlmInference      │  │  • LLamaAndroid         │  │ │
│  │  │  • SessionOptions    │  │  • Native Libraries     │  │ │
│  │  │  • .task models      │  │  • GGUF models          │  │ │
│  │  └──────────────────────┘  └──────────────────────────┘  │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │                      Data Layer                           │ │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐   │ │
│  │  │SharedPrefs   │  │  File System │  │   Firebase   │   │ │
│  │  │              │  │              │  │              │   │ │
│  │  │ • Settings   │  │ • Models     │  │ • Analytics  │   │ │
│  │  │ • Configs    │  │ • Chats      │  │ • Crashlytics│   │ │
│  │  │ • State      │  │ • Logs       │  │ • Messaging  │   │ │
│  │  └──────────────┘  └──────────────┘  └──────────────┘   │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## Module Structure

### Project Modules

```
zentithllm/
├── app/                          # Main application module
│   ├── src/main/
│   │   ├── java/in/nishantapps/zentithllmai/
│   │   │   ├── activities/       # UI Activities
│   │   │   ├── adapters/         # RecyclerView Adapters
│   │   │   ├── extras/           # Utilities & Services
│   │   │   ├── managers/         # Business Logic Managers
│   │   │   ├── models/           # Data Models
│   │   │   ├── theme/            # Theme System
│   │   │   ├── tools/            # Developer Tools
│   │   │   └── utils/            # Utility Classes
│   │   ├── res/                  # Resources (layouts, drawables, etc.)
│   │   └── libs/                 # Third-party libraries (.aar, .jar)
│   └── build.gradle.kts
│
├── llama/                        # Native llama.cpp module
│   ├── src/main/
│   │   ├── cpp/                  # Native C++ code
│   │   │   ├── CMakeLists.txt
│   │   │   ├── llama-android.cpp # JNI bridge
│   │   │   └── android-16kb-toolchain.cmake
│   │   └── java/in/nishantapps/llama/
│   │       └── LLamaAndroid.java # Java interface to native code
│   └── build.gradle.kts
│
├── offlinetranslation/           # Dynamic feature (currently disabled)
│   └── build.gradle.kts
│
├── build.gradle.kts              # Root build configuration
├── settings.gradle.kts           # Module configuration
└── gradle/libs.versions.toml     # Dependency version catalog
```

### Module Dependencies

```mermaid
graph TD
    A[app] --> B[llama]
    A --> C[Firebase SDK]
    A --> D[MediaPipe Tasks]
    A --> E[AndroidX Libraries]
    B --> F[llama.cpp Git Repo]
    B --> G[NDK/CMake]
```

---

## File Communication Architecture

### Complete System Communication Flow

```mermaid
graph TB
    subgraph "Presentation Layer"
        A[NewUIActivity.java]
        B[SettingsActivity.java]
        C[NewDownloadActivity.java]
        D[OnboardingActivity.java]
        E[MessageAdapter.java]
        F[ChatHistoryAdapter.java]
        G[ModelSelectionBottomSheet.java]
    end
    
    subgraph "Business Logic Layer"
        H[ModelManager.java]
        I[ChatManager.java]
        J[InferenceHandler.java]
        K[CommandHandler.java]
        L[DownloadService.java]
        M[FCMService.java]
    end
    
    subgraph "AI Inference Layer"
        N[Llama.java]
        O[LLamaAndroid.java]
        P[llama-android.cpp]
        Q[MediaPipe LLM]
    end
    
    subgraph "Data Layer"
        R[SharedPreferences]
        S[File System]
        T[Firebase Services]
    end
    
    subgraph "Models"
        U[Message.java]
        V[ChatItem.java]
        W[Model.java]
    end
    
    subgraph "Utilities"
        X[AppLogger.java]
        Y[ThemeManager.java]
        Z[LanguageUtils.java]
    end
    
    %% Presentation → Business Logic
    A -->|loadModel| H
    A -->|handleInference| J
    A -->|saveChat| I
    A -->|processCommand| K
    A -->|startDownload| L
    A -->|updateTheme| Y
    
    B -->|updatePrefs| R
    B -->|toggleExperiment| H
    
    C -->|startService| L
    C -->|trackProgress| X
    
    D -->|checkFirstLaunch| R
    D -->|navigateTo| A
    
    E -->|displayMessage| U
    E -->|formatMarkdown| A
    
    F -->|loadChat| I
    F -->|displayChatItem| V
    
    G -->|selectModel| H
    G -->|notifySelection| A
    
    %% Business Logic → AI Inference
    H -->|load GGUF| N
    H -->|load .task| Q
    H -->|validateModel| S
    
    J -->|isUsingLlamaCpp?| H
    J -->|send to llama.cpp| N
    J -->|send to MediaPipe| Q
    J -->|streamTokens| A
    
    I -->|saveToFile| S
    I -->|loadFromFile| S
    I -->|createChatItem| V
    
    K -->|parseCommand| A
    K -->|executeModelCmd| H
    K -->|executeSystemCmd| A
    
    %% AI Inference → Native/External
    N -->|JNI call| O
    O -->|native invoke| P
    P -->|return tokens| O
    O -->|callback| N
    N -->|token stream| J
    
    Q -->|createSession| Q
    Q -->|generateAsync| Q
    Q -->|progressCallback| J
    
    %% Business Logic → Data
    H -->|loadConfig| R
    H -->|readModelFile| S
    H -->|logEvents| T
    
    I -->|writeJSON| S
    I -->|readJSON| S
    I -->|listChats| S
    
    L -->|download| S
    L -->|notifyProgress| A
    L -->|logDownload| X
    
    M -->|receiveMessage| T
    M -->|showNotification| A
    
    %% Utilities → All Layers
    X -->|log| S
    X -->|report| T
    
    Y -->|applyTheme| A
    Y -->|applyTheme| B
    Y -->|saveTheme| R
    
    Z -->|changeLanguage| A
    Z -->|changeLanguage| B
    Z -->|saveLanguage| R
    
    %% Data → Models
    S -->|deserialize| U
    S -->|deserialize| V
    S -->|deserialize| W
    R -->|load settings| H
    R -->|load settings| J
    
    style A fill:#e1f5ff
    style H fill:#fff4e6
    style N fill:#f3e5f5
    style R fill:#e8f5e9
    style X fill:#fce4ec
```

### Detailed Component Communication

#### 1. **NewUIActivity.java** Communication Map

```mermaid
graph LR
    UI[NewUIActivity.java]
    
    %% Managers
    UI -->|loadModel file| MM[ModelManager.java]
    UI -->|handleInference prompt| IH[InferenceHandler.java]
    UI -->|saveChat messages| CM[ChatManager.java]
    UI -->|processCommand input| CH[CommandHandler.java]
    
    %% Adapters
    UI -->|notifyDataChanged| MA[MessageAdapter.java]
    UI -->|updateChatList| CHA[ChatHistoryAdapter.java]
    
    %% Services
    UI -->|startDownload url| DS[DownloadService.java]
    UI -->|register receiver| BR[BroadcastReceiver]
    
    %% Models
    UI -->|create/update| MSG[Message.java]
    UI -->|load| CI[ChatItem.java]
    
    %% Utilities
    UI -->|log events| AL[AppLogger.java]
    UI -->|applyTheme| TM[ThemeManager.java]
    UI -->|changeLanguage| LU[LanguageUtils.java]
    UI -->|render markdown| MK[Markwon]
    UI -->|speak text| TTS[TextToSpeech]
    
    %% Data
    UI -->|read/write| SP[SharedPreferences]
    UI -->|read files| FS[File System]
    UI -->|track events| FB[Firebase Analytics]
    
    %% Bottom Sheets
    UI -->|show| MSB[ModelSelectionBottomSheet]
    UI -->|show| TTSB[TTSBottomSheet]
    UI -->|show| ROB[ResponseOptionsBottomSheet]
    
    %% Native
    UI -->|control glyph| GM[GlyphManager]
    
    %% Callbacks
    MM -->|onModelLoaded| UI
    IH -->|onTokenReceived| UI
    CM -->|onChatSaved| UI
    DS -->|onProgressUpdate| UI
```

#### 2. **ModelManager.java** Communication Map

```mermaid
graph LR
    MM[ModelManager.java]
    
    %% Input from
    UI[NewUIActivity.java] -->|loadModel file| MM
    CH[CommandHandler.java] -->|loadModel path| MM
    MSB[ModelSelectionBottomSheet] -->|selectModel| MM
    
    %% AI Engines
    MM -->|load GGUF| LLAMA[Llama.java]
    MM -->|load .task| MP[MediaPipe LLM]
    
    %% Data
    MM -->|readFile| FS[File System]
    MM -->|loadConfig| SP[SharedPreferences]
    MM -->|validateFile| FS
    
    %% Models
    MM -->|parse config| JSON[JSONObject]
    MM -->|create| MODEL[Model.java]
    
    %% Utilities
    MM -->|log| AL[AppLogger.java]
    MM -->|background thread| EX[AppStartupInitializer]
    
    %% Callbacks
    LLAMA -->|onLoadComplete| MM
    LLAMA -->|onLoadError| MM
    MP -->|onInitialized| MM
    
    %% Output to
    MM -->|callback onModelLoaded| UI
    MM -->|callback onModelError| UI
    MM -->|update UI refs| CV[CardView]
    MM -->|update UI refs| TV[TextView]
```

#### 3. **InferenceHandler.java** Communication Map

```mermaid
graph LR
    IH[InferenceHandler.java]
    
    %% Input from
    UI[NewUIActivity.java] -->|handleInference prompt| IH
    
    %% Checks
    IH -->|isModelReady?| MM[ModelManager.java]
    IH -->|isUsingLlamaCpp?| MM
    
    %% Route to engines
    IH -->|send GGUF| LLAMA[Llama.java]
    IH -->|send .task| MP[MediaPipe LLM]
    
    %% Session management
    IH -->|createSession| SESSION[LlmInferenceSession]
    IH -->|addQueryChunk| SESSION
    IH -->|generateAsync| SESSION
    
    %% Token handling
    LLAMA -->|token callback| IH
    SESSION -->|progressListener| IH
    
    %% Threading
    IH -->|submit task| EX[ExecutorService]
    IH -->|UI update| HANDLER[Handler]
    
    %% Models
    IH -->|update| MSG[Message.java]
    
    %% Utilities
    IH -->|log| AL[AppLogger.java]
    IH -->|calculate metrics| IH
    
    %% State
    IH -->|set/check| ATOMIC[AtomicBoolean stopRequested]
    
    %% Callbacks
    IH -->|onInferenceStart| UI
    IH -->|onTokenReceived| UI
    IH -->|onInferenceComplete| UI
    IH -->|onInferenceError| UI
    
    %% UI updates
    IH -->|change icon| ASK[ImageView askButton]
```

#### 4. **ChatManager.java** Communication Map

```mermaid
graph LR
    CM[ChatManager.java]
    
    %% Input from
    UI[NewUIActivity.java] -->|saveChat messages| CM
    UI -->|loadChat chatId| CM
    UI -->|createNewChat| CM
    UI -->|deleteChat chatId| CM
    CHA[ChatHistoryAdapter] -->|loadChat| CM
    
    %% File operations
    CM -->|writeJSON| FS[File System]
    CM -->|readJSON| FS
    CM -->|listFiles| FS
    CM -->|deleteFile| FS
    
    %% JSON handling
    CM -->|createObject| JSON[JSONObject]
    CM -->|createArray| JARR[JSONArray]
    CM -->|put message| JARR
    CM -->|parse| JSON
    
    %% Models
    CM -->|create from JSON| MSG[Message.java]
    CM -->|serialize| MSG
    CM -->|create| CI[ChatItem.java]
    
    %% UI Animation
    CM -->|animate title| HANDLER[Handler]
    CM -->|update| TV[TextView chatTitle]
    
    %% Utilities
    CM -->|log| AL[AppLogger.java]
    
    %% Callbacks
    CM -->|onChatSaved| UI
    CM -->|onChatLoaded| UI
    CM -->|onChatCleared| UI
    CM -->|onTitleUpdated| UI
    
    %% Generate metadata
    CM -->|timestamp| SYSTEM[System.currentTimeMillis]
    CM -->|chatId| SYSTEM
```

#### 5. **Llama.java → LLamaAndroid.java → llama-android.cpp** Communication Chain

```mermaid
sequenceDiagram
    participant UI as NewUIActivity
    participant IH as InferenceHandler
    participant LJ as Llama.java
    participant LA as LLamaAndroid.java
    participant CPP as llama-android.cpp
    participant LLAMA as llama.cpp library
    
    UI->>IH: handleInference(prompt)
    IH->>LJ: send(text, tokenCallback)
    LJ->>LA: send(message, onToken)
    
    Note over LA: Check model loaded
    LA->>CPP: JNI: completionInit(context, text)
    CPP->>LLAMA: llama_decode()
    LLAMA-->>CPP: tokens
    CPP-->>LA: JNI return
    
    loop Token Generation
        LA->>CPP: JNI: completionLoop(context)
        CPP->>LLAMA: llama_sampler_sample()
        LLAMA-->>CPP: next token
        CPP->>LLAMA: llama_token_to_piece()
        LLAMA-->>CPP: token string
        CPP-->>LA: JNI return token
        LA->>LJ: Consumer.accept(token)
        LJ->>IH: tokenCallback(token)
        IH->>UI: onTokenReceived(token)
        UI->>UI: Update message display
    end
    
    LA->>CPP: JNI: kvCacheClear(context)
    CPP->>LLAMA: llama_kv_cache_clear()
```

#### 6. **DownloadService.java** Communication Map

```mermaid
graph LR
    DS[DownloadService.java]
    
    %% Input from
    UI[NewUIActivity.java] -->|startService intent| DS
    DL[NewDownloadActivity] -->|startService| DS
    
    %% Network
    DS -->|HTTP GET| OK[OkHttpClient]
    OK -->|execute| NET[Network]
    NET -->|response| OK
    OK -->|stream| DS
    
    %% File I/O
    DS -->|writeBytes| FS[File System]
    DS -->|checkExists| FS
    DS -->|getSize| FS
    
    %% Notification
    DS -->|createNotification| NB[NotificationBuilder]
    DS -->|updateProgress| NB
    DS -->|notify| NM[NotificationManager]
    
    %% Broadcast
    DS -->|sendBroadcast| BR[BroadcastReceiver]
    BR -->|onReceive| UI
    BR -->|onReceive| DL
    
    %% Threading
    DS -->|runOnThread| EX[ExecutorService]
    
    %% Utilities
    DS -->|log progress| AL[AppLogger.java]
    DS -->|log errors| AL
    
    %% Foreground Service
    DS -->|startForeground| ANDROID[Android System]
    DS -->|stopForeground| ANDROID
```

#### 7. **MessageAdapter.java** Communication Map

```mermaid
graph LR
    MA[MessageAdapter.java]
    
    %% Input from
    UI[NewUIActivity.java] -->|setMessages| MA
    UI -->|notifyItemInserted| MA
    UI -->|notifyItemChanged| MA
    
    %% Models
    MA -->|getMessage| MSG[Message.java]
    MSG -->|getText| MA
    MSG -->|isUser| MA
    
    %% ViewHolder
    MA -->|createViewHolder| VH[ViewHolder]
    MA -->|bindViewHolder| VH
    VH -->|inflate| LAYOUT[XML Layout]
    
    %% Markdown rendering
    MA -->|setMarkdown| MK[Markwon]
    MK -->|parse| MD[Markdown text]
    MK -->|render| TV[TextView]
    
    %% UI components
    VH -->|setText| TV
    VH -->|setBackground| CV[CardView]
    VH -->|setVisibility| VIEW[View]
    
    %% Click handlers
    VH -->|setOnClickListener| MA
    MA -->|callback| UI
    
    %% Utilities
    MA -->|applyTheme| TM[ThemeManager.java]
    MA -->|format time| TIME[SimpleDateFormat]
```

#### 8. **CommandHandler.java** Communication Map

```mermaid
graph LR
    CH[CommandHandler.java]
    
    %% Input
    UI[NewUIActivity.java] -->|processCommand input| CH
    
    %% Parse
    CH -->|split| STRING[String.split]
    CH -->|toLowerCase| STRING
    
    %% Route commands
    CH -->|llama:load| MM[ModelManager.java]
    CH -->|llama:pick| PICKER[File Picker]
    CH -->|llama:download| DS[DownloadService.java]
    CH -->|experiment:gguf| SP[SharedPreferences]
    CH -->|clear| UI
    CH -->|help| UI
    
    %% Model operations
    MM -->|loadModel| LLAMA[Llama.java]
    MM -->|callback| CH
    
    %% Download
    DS -->|start| SERVICE[Android Service]
    
    %% File selection
    PICKER -->|onFileSelected| CH
    CH -->|loadPath| MM
    
    %% Preferences
    CH -->|putBoolean| SP
    CH -->|apply| SP
    
    %% Utilities
    CH -->|log| AL[AppLogger.java]
    
    %% Output
    CH -->|addSystemMessage| UI
    CH -->|showToast| UI
```

#### 9. **Theme and Utilities Communication**

```mermaid
graph TB
    subgraph "Theme System"
        TM[ThemeManager.java]
        THEME[Theme.java]
        TSA[ThemeSelectorActivity]
        TA[ThemeAdapter.java]
    end
    
    subgraph "Language System"
        LU[LanguageUtils.java]
        LANG[Language.java]
        LSA[LanguageSelectionActivity]
        LA[LanguageAdapter.java]
    end
    
    subgraph "All Activities"
        UI[NewUIActivity]
        SETTINGS[SettingsActivity]
        OTHERS[Other Activities]
    end
    
    %% Theme flow
    UI -->|getCurrentTheme| TM
    TSA -->|setTheme| TM
    TM -->|saveToPrefs| SP[SharedPreferences]
    TM -->|load| THEME
    TM -->|applyTo| UI
    TM -->|applyTo| SETTINGS
    TA -->|displayTheme| THEME
    
    %% Language flow
    UI -->|changeLanguage| LU
    LSA -->|setLanguage| LU
    LU -->|saveToPrefs| SP
    LU -->|load| LANG
    LU -->|updateResources| RES[Resources]
    LU -->|notifyListeners| UI
    LA -->|displayLanguage| LANG
    
    %% Cross-communication
    SETTINGS -->|openThemeSelector| TSA
    SETTINGS -->|openLanguageSelector| LSA
```

#### 10. **Data Persistence Flow**

```mermaid
graph TB
    subgraph "Application Layer"
        UI[Activities]
        MGR[Managers]
        SVC[Services]
    end
    
    subgraph "Storage Layer"
        SP[SharedPreferences]
        FS[File System]
        FB[Firebase]
    end
    
    subgraph "Serialization"
        JSON[JSON Serialization]
        GSON[Gson]
    end
    
    %% SharedPreferences
    UI -->|read/write settings| SP
    MGR -->|read/write config| SP
    SP -->|persist to| XML[XML File]
    
    %% File System
    UI -->|read models| FS
    MGR -->|save chats| FS
    MGR -->|save logs| FS
    SVC -->|download models| FS
    
    %% JSON operations
    MGR -->|serialize| JSON
    JSON -->|writeToFile| FS
    FS -->|readFromFile| JSON
    JSON -->|deserialize| MGR
    
    %% Firebase
    UI -->|log events| FB
    UI -->|log crashes| FB
    SVC -->|receive messages| FB
    FB -->|sync to| CLOUD[Cloud]
    
    %% Models
    JSON -->|parse to| MODELS[Model Objects]
    MODELS -->|serialize to| JSON
```

---

## Core Components

### 1. Presentation Layer

#### Activities

| Activity | Purpose | Key Features |
|----------|---------|--------------|
| `OnboardingActivity` | App entry point, onboarding flow | First launch experience, permissions |
| `NewUIActivity` | Main chat interface | Chat UI, model interaction, message display |
| `SettingsActivity` | App configuration | User preferences, experimental features |
| `NewDownloadActivity` | Model download management | Progress tracking, download queue |
| `ThemeActivity` | Theme customization | Color schemes, visual preferences |
| `LanguageSelectionActivity` | Language settings | Multi-language support |
| `FontSelectionActivity` | Font customization | Typography options |
| `LoginSignupActivity` | User authentication | Account management |
| `LogsActivity` | Debug logging viewer | Development/troubleshooting |

#### Adapters

| Adapter | Purpose |
|---------|---------|
| `MessageAdapter` | Display chat messages in RecyclerView |
| `ChatHistoryAdapter` | Show saved chat sessions |
| `ModelAdapter` | List available AI models |
| `ModelSelectionAdapter` | Model picker interface |
| `OnboardingAdapter` | Onboarding screen slides |
| `ThemeAdapter` | Theme selection grid |
| `LanguageAdapter` | Language selection list |
| `FontAdapter` | Font family selection |

#### Bottom Sheets

- `ModelSelectionBottomSheet` - Quick model switching
- `TTSBottomSheet` - Text-to-speech controls
- `ResponseOptionsBottomSheet` - AI response options
- `LanguageSelectorBottomSheet` - Language picker
- `TermsBottomSheetDialog` - Terms and conditions

---

### 2. Business Logic Layer

#### Managers

##### **ModelManager** (`managers/ModelManager.java`)
Centralized model lifecycle management:
- Model loading (MediaPipe .task and llama.cpp GGUF)
- Model validation and type detection
- Configuration management
- State tracking (loaded/ready status)
- UI state synchronization

```java
public class ModelManager {
    - LlmInference llmInference           // MediaPipe instance
    - Llama llamaCppInstance              // llama.cpp instance
    - boolean isModelReady
    - boolean usingLlamaCpp
    
    + loadModel(File modelFile)
    + loadTaskModel(File modelFile)
    + loadGGUFModel(File modelFile)
    + isModelReady()
    + isUsingLlamaCpp()
    + unloadModel()
}
```

##### **ChatManager** (`managers/ChatManager.java`)
Chat persistence and history management:
- Save/load chat sessions (JSON format)
- Chat history tracking
- Title generation and animation
- Chat metadata management
- File-based storage

```java
public class ChatManager {
    - String currentChatId
    - boolean chatModified
    - Handler typingHandler
    
    + createNewChat()
    + saveCurrentChat(List<Message>)
    + loadChat(String chatId)
    + getAllChats()
    + deleteChat(String chatId)
    + generateChatTitle(List<Message>)
}
```

##### **InferenceHandler** (`managers/InferenceHandler.java`)
AI inference execution:
- Route to appropriate engine (MediaPipe vs llama.cpp)
- Token streaming
- Progress tracking
- Error handling
- Stop/cancel operations

```java
public class InferenceHandler {
    - ModelManager modelManager
    - boolean isGenerating
    - AtomicBoolean stopRequested
    
    + handleInference(String chatHistory, Message aiMessage)
    + handleMediaPipeInference(...)
    + handleLlamaCppInference(...)
    + stopCurrentGeneration()
}
```

##### **CommandHandler** (`managers/CommandHandler.java`)
Special command processing:
- System commands (clear, help, settings)
- Model commands (load, pick, download)
- Experiment flags (enable/disable features)
- Developer commands

#### Services

##### **DownloadService** (`extras/DownloadService.java`)
Background model downloading:
- Foreground service with notifications
- HTTP download with OkHttp
- Progress updates
- Resume capability
- Error recovery

##### **FCMService** (`extras/FCMService.java`)
Firebase Cloud Messaging:
- Push notification handling
- Background message processing
- Notification display
- Deep linking

---

### 3. AI Inference Layer

#### MediaPipe LLM Inference

**Purpose**: Run `.task` format models using Google's MediaPipe API

**Components**:
- `LlmInference` - Main inference engine
- `LlmInferenceSession` - Chat session management
- `ProgressListener` - Token streaming callback
- `GraphOptions` - Configuration options

**Flow**:
```
User Input → Session Creation → Add Query Chunk → 
Generate Async → Progress Callback → UI Update
```

**Configuration**:
```java
LlmInferenceSession.LlmInferenceSessionOptions options = 
    LlmInferenceSessionOptions.builder()
        .setTopK(40)
        .setTopP(0.95f)
        .setTemperature(0.8f)
        .setRandomSeed(0)
        .build();
```

#### llama.cpp Integration

**Purpose**: Run GGUF quantized models with native C++ performance

**Architecture**:
```
Java Layer (Llama.java)
    ↓
JNI Bridge (LLamaAndroid.java)
    ↓
Native Layer (llama-android.cpp)
    ↓
llama.cpp Library (fetched from GitHub)
```

**Native Module** (`llama/`):
- CMake build system
- Fetches llama.cpp from GitHub (master branch)
- Compiles native libraries for all ABIs
- 16KB page size alignment for modern Android
- JNI interface for Java ↔ C++ communication

**Key Classes**:

##### `Llama.java` (Java ViewModel)
```java
public class Llama extends ViewModel {
    - LLamaAndroid llamaAndroid
    
    + load(String pathToModel): CompletableFuture<Void>
    + send(String text, Consumer<String> tokenCallback)
    + isModelLoaded(): boolean
    + bench(int pp, int tg, int pl, int nr)
    + unload(): CompletableFuture<Void>
}
```

##### `LLamaAndroid.java` (JNI Interface)
```java
public class LLamaAndroid {
    // Native methods
    - native long loadModel(String filename)
    - native String completionLoop(...)
    - native void kvCacheClear(long context)
    
    + load(String pathToModel): CompletableFuture<Void>
    + send(String message, Consumer<String> onToken)
    + isModelLoaded(): boolean
}
```

##### `llama-android.cpp` (Native Implementation)
```cpp
// JNI exports
JNIEXPORT jlong JNICALL loadModel(JNIEnv*, jobject, jstring)
JNIEXPORT jstring JNICALL completionLoop(JNIEnv*, jobject, ...)
JNIEXPORT void JNICALL kvCacheClear(JNIEnv*, jobject, jlong)
```

**Build Configuration**:
- **16KB Page Size Alignment**: Required for Android 15+ devices
- **Compiler Optimizations**: `-O3 -DNDEBUG`
- **ABI Filters**: `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`
- **CMake Arguments**: Disable CURL, enable common tools

---

### 4. Data Layer

#### Models

| Model Class | Purpose |
|-------------|---------|
| `Message` | Chat message (user/AI/system) |
| `ChatItem` | Saved chat metadata |
| `Model` | AI model information |
| `GoogleFont` | Font configuration |
| `Language` | Language settings |
| `Theme` | Theme configuration |
| `YouTubeVideo` | Video metadata |

#### Storage

**SharedPreferences** (`app_prefs`):
```java
Settings:
- gguf_experiment_enabled: boolean
- local_model_warning_shown: boolean
- theme_preference: string
- language_code: string
- temperature: float
- top_k: int
- top_p: float

State:
- current_model_path: string
- last_chat_id: string
- onboarding_completed: boolean
```

**File System**:
```
/storage/emulated/0/
├── Download/              # Model download location
│   └── *.gguf, *.task
├── ZentithLLM/            # App-specific storage
│   └── models/
└── Android/data/in.nishantapps.zentithllmai/
    └── files/
        ├── saved_chats/   # Chat JSON files
        └── logs/          # Debug logs
```

**Firebase**:
- **Analytics**: User behavior, feature usage
- **Crashlytics**: Crash reporting, stack traces
- **Performance Monitoring**: App startup, inference time
- **Cloud Messaging**: Push notifications
- **Remote Config**: Feature flags, A/B testing
- **Realtime Database**: User data sync

---

## Technology Stack

### Core Technologies

#### Android Platform
- **Target SDK**: 36 (Android 14)
- **Min SDK**: 29 (Android 10)
- **Java Version**: 11
- **Build Tools**: AGP 8.13.0
- **NDK**: r26+ (for native compilation)

#### Languages
- **Java**: Primary application language
- **C++**: Native llama.cpp integration
- **Kotlin DSL**: Gradle build scripts
- **XML**: Layout definitions
- **JSON**: Configuration and data storage

### Key Libraries

#### AI/ML
```gradle
// MediaPipe LLM Inference
implementation("com.google.mediapipe:tasks-genai:0.10.29")

// llama.cpp (fetched via CMake)
// Integrated as native library
```

#### Android Framework
```gradle
// AndroidX Core
implementation("androidx.appcompat:appcompat:1.7.1")
implementation("androidx.activity:activity:1.11.0")
implementation("androidx.constraintlayout:constraintlayout:2.2.1")
implementation("androidx.recyclerview:recyclerview:1.4.0")
implementation("androidx.cardview:cardview:1.0.0")

// Navigation
implementation("androidx.navigation:navigation-fragment:2.9.5")
implementation("androidx.navigation:navigation-ui:2.9.5")

// Lifecycle
implementation("androidx.lifecycle:lifecycle-viewmodel:2.9.4")
implementation("androidx.lifecycle:lifecycle-livedata:2.9.4")

// Startup Optimization
implementation("androidx.startup:startup-runtime:1.2.0")
implementation("androidx.tracing:tracing:1.3.0")
implementation("androidx.profileinstaller:profileinstaller:1.4.1")
```

#### Firebase
```gradle
implementation("com.google.firebase:firebase-analytics:23.0.0")
implementation("com.google.firebase:firebase-firestore:26.0.1")
implementation("com.google.firebase:firebase-database:22.0.1")
implementation("com.google.firebase:firebase-config:23.0.1")
implementation("com.google.firebase:firebase-messaging:25.0.1")
implementation("com.google.firebase:firebase-perf:22.0.2")
implementation("com.google.firebase:firebase-crashlytics:20.0.2")
```

#### Networking
```gradle
implementation("com.squareup.okhttp3:okhttp:5.2.0")
```

#### UI/UX
```gradle
// Material Design
implementation("com.google.android.material:material:1.13.0")

// Image Loading
implementation("com.squareup.picasso:picasso:2.71828")

// GIF Support
implementation("pl.droidsonroids.gif:android-gif-drawable:1.2.29")

// Markdown Rendering
implementation("io.noties.markwon:core:4.6.2")
implementation("io.noties.markwon:ext-tables:4.6.2")
implementation("io.noties.markwon:syntax-highlight:4.6.2")
implementation("io.noties.markwon:html:4.6.2")
implementation("io.noties.markwon:linkify:4.6.2")
implementation("io.noties:prism4j:2.0.0")
```

#### Utilities
```gradle
// JSON
implementation("com.google.code.gson:gson:2.13.2")

// HTML Parsing
implementation("org.jsoup:jsoup:1.16.1")

// Language Detection
implementation("com.github.pemistahl:lingua:1.2.2")

// Billing
implementation("com.android.billingclient:billing:8.0.0")

// Play Services
implementation("com.google.android.gms:play-services-tflite-java:16.4.0")
implementation("com.google.android.play:app-update:2.1.0")
implementation("com.google.android.play:feature-delivery:2.1.0")
```

#### Device-Specific
```gradle
// Nothing Phone Glyph Interface
implementation(files("libs/glyph_sdk.jar"))
```

---

## Data Flow

### Complete File Interaction Matrix

| From / To | NewUIActivity | ModelManager | InferenceHandler | ChatManager | Llama.java | MessageAdapter | DownloadService | SharedPreferences | File System | Firebase |
|-----------|---------------|--------------|------------------|-------------|------------|----------------|-----------------|-------------------|-------------|----------|
| **NewUIActivity** | ↻ UI updates | → loadModel()<br>→ getModelStatus() | → handleInference()<br>→ stopGeneration() | → saveChat()<br>→ loadChat()<br>→ deleteChat() | - | → notifyDataSetChanged()<br>→ setMessages() | → startService()<br>← onProgressUpdate() | → read/write settings | → readModelFiles() | → logEvent()<br>→ logCrash() |
| **ModelManager** | ← onModelLoaded()<br>← onModelError() | ↻ internal state | - | - | → load()<br>← onLoadComplete() | - | - | → getConfig()<br>→ saveConfig() | → validateFile()<br>→ readConfig() | → logModelLoad() |
| **InferenceHandler** | ← onTokenReceived()<br>← onInferenceComplete() | → isModelReady()<br>→ getLlmInference() | ↻ token streaming | - | → send()<br>← tokenCallback() | - | - | → getInferenceParams() | - | → logInference() |
| **ChatManager** | ← onChatSaved()<br>← onChatLoaded() | - | - | ↻ chat operations | - | - | - | - | → writeJSON()<br>→ readJSON()<br>→ listChats() | - |
| **Llama.java** | - | ← CompletableFuture result | ← token stream | - | ↻ JNI bridge | - | - | - | - | - |
| **MessageAdapter** | ← onClick() | - | - | - | - | ↻ ViewHolder binding | - | - | - | - |
| **DownloadService** | ← sendBroadcast() | - | - | - | - | - | ↻ download loop | - | → writeFile()<br>→ checkExists() | → logDownload() |
| **CommandHandler** | → executeCommand()<br>→ showResult() | → loadModel() | - | → clearChat() | - | - | → startDownload() | → toggleExperiment() | → scanModels() | - |
| **ThemeManager** | → applyTheme() | - | - | - | - | → applyTheme() | - | → saveTheme()<br>→ loadTheme() | - | - |
| **AppLogger** | - | - | - | - | - | - | - | - | → writeLog() | → reportError() |

**Legend:**
- `→` = Calls method on
- `←` = Receives callback from
- `↻` = Internal operations

### Message Inference Flow

```mermaid
sequenceDiagram
    participant User
    participant UI as NewUIActivity
    participant IH as InferenceHandler
    participant MM as ModelManager
    participant MP as MediaPipe/llama.cpp
    participant Adapter as MessageAdapter
    participant FS as File System
    participant Logger as AppLogger

    User->>UI: Types message & sends
    UI->>Logger: log("User sent message")
    UI->>UI: Create Message object
    UI->>UI: Add user message to list
    UI->>Adapter: notifyItemInserted(position)
    Adapter->>User: Display user message
    
    UI->>IH: handleInference(chatHistory, aiMessage)
    IH->>Logger: log("Starting inference")
    IH->>MM: isModelReady()
    MM-->>IH: boolean ready status
    IH->>MM: isUsingLlamaCpp()
    MM-->>IH: boolean engine type
    
    alt MediaPipe Model
        IH->>MM: getLlmInference()
        MM-->>IH: LlmInference instance
        IH->>MP: createSession(options)
        MP-->>IH: LlmInferenceSession
        IH->>MP: addQueryChunk(chatHistory)
        IH->>MP: generateResponseAsync(progressListener)
        
        loop For each token
            MP-->>IH: progressListener.run(partialResult)
            IH->>Logger: log("Token received: " + count)
            IH->>UI: onInferenceProgress(token)
            UI->>UI: Update Message.text
            UI->>Adapter: notifyItemChanged(aiMessageIndex)
            Adapter->>User: Display updated AI message
        end
        
        MP-->>IH: progressListener.run(finalResult, done=true)
        
    else llama.cpp Model
        IH->>MM: getLlamaInstance()
        MM-->>IH: Llama instance
        IH->>MP: send(message, tokenCallback)
        
        loop For each token
            MP-->>IH: tokenCallback.accept(token)
            IH->>Logger: log("Token received: " + count)
            IH->>UI: onInferenceProgress(token)
            UI->>UI: Update Message.text
            UI->>Adapter: notifyItemChanged(aiMessageIndex)
            Adapter->>User: Display updated AI message
        end
    end
    
    IH->>Logger: log("Inference complete")
    IH->>UI: onInferenceComplete()
    UI->>UI: Update UI state (stop button → send)
    UI->>FS: Auto-save chat
    UI->>User: Show completion indicator
```

### Model Loading Flow

```mermaid
sequenceDiagram
    participant User
    participant UI as NewUIActivity
    participant CMD as CommandHandler
    participant MM as ModelManager
    participant FS as File System
    participant MP as MediaPipe
    participant LC as llama.cpp
    participant Llama as Llama.java
    participant LLA as LLamaAndroid.java
    participant CPP as llama-android.cpp
    participant SP as SharedPreferences
    participant Logger as AppLogger

    User->>UI: Selects model or types command
    
    alt Via UI Selection
        UI->>UI: Show file picker
        User->>UI: Selects model file
        UI->>MM: loadModel(modelFile)
    else Via Command
        User->>UI: Types "llama:load /path/to/model.gguf"
        UI->>CMD: processCommand(input)
        CMD->>CMD: Parse command
        CMD->>MM: loadModel(path)
    end
    
    MM->>Logger: log("Loading model: " + path)
    MM->>FS: Check file exists
    FS-->>MM: File validation result
    MM->>FS: Get file extension
    FS-->>MM: Extension (.task or .gguf)
    
    alt .task Model (MediaPipe)
        MM->>Logger: log("Loading .task model")
        MM->>FS: Read model file
        FS-->>MM: File content
        MM->>FS: Read config JSON
        FS-->>MM: Model config
        MM->>MM: Parse config (topK, topP, temperature)
        MM->>MP: LlmInference.createFromFile(path, options)
        MP-->>MM: LlmInference instance
        MM->>MM: Set sessionOptions from config
        MM->>MM: Set usingLlamaCpp = false
        MM->>Logger: log("MediaPipe model loaded")
        
    else .gguf Model (llama.cpp)
        MM->>SP: Check gguf_experiment_enabled
        SP-->>MM: boolean enabled
        
        alt GGUF Enabled
            MM->>Logger: log("Loading .gguf model")
            MM->>Llama: load(modelPath)
            Llama->>LLA: load(modelPath)
            LLA->>CPP: JNI: loadModel(filename)
            CPP->>CPP: Initialize llama context
            CPP->>CPP: Load GGUF file
            CPP->>CPP: Allocate memory
            CPP->>CPP: Set up batch/sampler
            CPP-->>LLA: JNI return: model pointer
            LLA-->>Llama: CompletableFuture<Void>
            
            Llama->>Llama: Wait for completion
            Llama-->>MM: onLoadComplete()
            MM->>MM: Set usingLlamaCpp = true
            MM->>Logger: log("llama.cpp model loaded")
            
        else GGUF Disabled
            MM->>Logger: log("GGUF experiment disabled")
            MM->>UI: onModelLoadError("GGUF disabled")
            UI->>User: Show error message
        end
    end
    
    MM->>UI: onModelLoadSuccess(modelType, displayName)
    UI->>UI: Update model status card (green)
    UI->>UI: Update model name text
    UI->>UI: Stop loading animation
    UI->>Logger: log("Model UI updated")
    UI->>User: Show "Model Ready" indicator
    
    opt Save Last Model Path
        UI->>SP: putString("current_model_path", path)
        SP->>SP: commit()
    end
```

### Chat Persistence Flow

```mermaid
sequenceDiagram
    participant User
    participant UI as NewUIActivity
    participant CM as ChatManager
    participant FS as File System
    participant JSON as JSONObject/Array
    participant MSG as Message.java
    participant CI as ChatItem.java
    participant Logger as AppLogger

    Note over User,Logger: SAVE CHAT FLOW
    
    User->>UI: Navigates away or exits
    UI->>CM: saveCurrentChat(messages)
    CM->>Logger: log("Saving chat: " + chatId)
    CM->>CM: Check chatId exists
    CM->>CM: Check messages not empty
    
    CM->>FS: Create saved_chats directory
    FS-->>CM: Directory created
    
    CM->>JSON: new JSONObject()
    CM->>JSON: put("chatId", currentChatId)
    CM->>JSON: put("timestamp", System.currentTimeMillis())
    CM->>JSON: put("title", chatTitle)
    
    CM->>JSON: new JSONArray()
    
    loop For each message
        CM->>MSG: getText()
        MSG-->>CM: message text
        CM->>MSG: isUser()
        MSG-->>CM: boolean isUser
        CM->>JSON: Create message object
        CM->>JSON: Add to messages array
    end
    
    CM->>JSON: put("messages", messagesArray)
    CM->>FS: Write to file (chat_id.json)
    FS-->>CM: File written successfully
    CM->>Logger: log("Chat saved: " + filename)
    CM->>UI: onChatSaved(chatId)
    
    Note over User,Logger: LOAD CHAT FLOW
    
    User->>UI: Opens chat history
    UI->>CM: getAllChats()
    CM->>FS: List files in saved_chats
    FS-->>CM: List<File> chat files
    
    loop For each chat file
        CM->>FS: Read file content
        FS-->>CM: JSON string
        CM->>JSON: new JSONObject(jsonString)
        CM->>JSON: getString("chatId")
        CM->>JSON: getLong("timestamp")
        CM->>JSON: getString("title")
        CM->>CI: new ChatItem(chatId, title, timestamp)
        CM->>CM: Add to chat list
    end
    
    CM-->>UI: List<ChatItem>
    UI->>UI: Display in RecyclerView
    UI->>User: Show chat history
    
    User->>UI: Selects a chat
    UI->>CM: loadChat(chatId)
    CM->>Logger: log("Loading chat: " + chatId)
    CM->>FS: Read chat file
    FS-->>CM: JSON string
    CM->>JSON: new JSONObject(jsonString)
    CM->>JSON: getJSONArray("messages")
    
    loop For each message in array
        CM->>JSON: getJSONObject(index)
        CM->>JSON: getString("text")
        CM->>JSON: getBoolean("isUser")
        CM->>MSG: new Message(text, isUser)
        CM->>CM: Add to messages list
    end
    
    CM->>JSON: getString("title")
    CM->>Logger: log("Chat loaded: " + messages.size() + " messages")
    CM->>UI: onChatLoaded(chatId, messages, title)
    UI->>UI: Clear current messages
    UI->>UI: Add loaded messages
    UI->>UI: Notify adapter
    UI->>UI: Update chat title
    UI->>User: Display loaded chat
```

### Download Service Communication Flow

```mermaid
sequenceDiagram
    participant User
    participant UI as NewUIActivity/NewDownloadActivity
    participant CMD as CommandHandler
    participant DS as DownloadService
    participant OK as OkHttpClient
    participant NET as Network
    participant FS as File System
    participant NM as NotificationManager
    participant BR as BroadcastReceiver
    participant Logger as AppLogger

    Note over User,Logger: START DOWNLOAD
    
    User->>UI: Initiates download
    
    alt Via UI Button
        UI->>UI: Create Intent
    else Via Command
        User->>UI: Types "llama:download [url]"
        UI->>CMD: processCommand(input)
        CMD->>CMD: Parse URL
        CMD->>UI: Create Intent
    end
    
    UI->>DS: startService(intent)
    Note over DS: Service onCreate
    DS->>Logger: log("DownloadService started")
    DS->>DS: Create notification
    DS->>NM: startForeground(notification)
    
    DS->>FS: Check target directory
    FS-->>DS: Directory path
    DS->>FS: Check if file exists
    FS-->>DS: File status
    
    opt Resume Download
        DS->>FS: Get existing file size
        FS-->>DS: downloaded bytes
        DS->>Logger: log("Resuming from: " + downloaded)
    end
    
    DS->>OK: Build request with Range header
    DS->>NET: execute request
    NET-->>DS: Response
    
    DS->>DS: Get content length
    DS->>Logger: log("Total size: " + totalBytes)
    
    loop Download in chunks
        NET-->>DS: Read chunk
        DS->>FS: Write chunk to file
        DS->>DS: Update progress
        DS->>NM: Update notification (progress %)
        DS->>BR: sendBroadcast(progress update)
        BR->>UI: onReceive(progress)
        UI->>UI: Update progress bar
        UI->>User: Show download progress
        DS->>Logger: log("Progress: " + percent + "%")
    end
    
    alt Download Success
        DS->>FS: Verify file size
        FS-->>DS: File complete
        DS->>Logger: log("Download complete")
        DS->>BR: sendBroadcast(DOWNLOAD_COMPLETE)
        BR->>UI: onReceive(complete)
        UI->>UI: Show success message
        UI->>User: "Download complete"
        DS->>NM: Show completion notification
        
    else Download Error
        DS->>Logger: log("Download error: " + error)
        DS->>BR: sendBroadcast(DOWNLOAD_ERROR)
        BR->>UI: onReceive(error)
        UI->>UI: Show error dialog
        UI->>User: Show error message
        DS->>NM: Show error notification
    end
    
    DS->>NM: stopForeground()
    DS->>DS: stopSelf()
```

### Theme System Communication Flow

```mermaid
sequenceDiagram
    participant User
    participant UI as NewUIActivity
    participant Settings as SettingsActivity
    participant TSA as ThemeSelectorActivity
    participant TM as ThemeManager
    participant Theme as Theme.java
    participant TA as ThemeAdapter
    participant SP as SharedPreferences
    participant RES as Resources

    Note over User,RES: LOAD THEME ON APP START
    
    User->>UI: Opens app
    UI->>UI: onCreate()
    UI->>TM: getInstance()
    TM->>SP: getString("current_theme_id")
    SP-->>TM: Theme ID or null
    
    alt Theme Saved
        TM->>Theme: findById(themeId)
        Theme-->>TM: Theme object
    else No Theme
        TM->>Theme: getDefaultTheme()
        Theme-->>TM: Default theme object
    end
    
    TM->>TM: Set current theme
    UI->>TM: applyTheme(activity)
    TM->>RES: getColor(theme.primaryColor)
    TM->>RES: getColor(theme.accentColor)
    TM->>UI: Set window background
    TM->>UI: Set status bar color
    TM->>UI: Set navigation bar color
    UI->>UI: Apply colors to views
    UI->>User: Display themed UI
    
    Note over User,RES: CHANGE THEME
    
    User->>UI: Clicks theme button
    UI->>Settings: startActivity(Intent)
    User->>Settings: Clicks "Select Theme"
    Settings->>TSA: startActivityForResult(Intent)
    
    TSA->>TM: getAllThemes()
    TM->>Theme: getThemeList()
    Theme-->>TM: List<Theme>
    TM-->>TSA: Theme list
    
    TSA->>TA: setThemes(list)
    TA->>TA: Create ViewHolders
    
    loop For each theme
        TA->>Theme: getName()
        TA->>Theme: getPrimaryColor()
        TA->>Theme: getAccentColor()
        TA->>TA: Render preview
    end
    
    TA->>User: Show theme grid
    
    User->>TSA: Selects new theme
    TSA->>TM: setTheme(selectedTheme)
    TM->>SP: putString("current_theme_id", themeId)
    SP->>SP: commit()
    TM->>TM: Update current theme
    
    TSA->>Settings: setResult(RESULT_OK)
    TSA->>TSA: finish()
    
    Settings->>Settings: onActivityResult()
    Settings->>Settings: recreate()
    Settings->>TM: applyTheme(this)
    TM->>Settings: Apply new theme
    Settings->>User: Show new theme
    
    Settings->>UI: setResult() & finish()
    UI->>UI: onActivityResult()
    UI->>UI: recreate()
    UI->>TM: applyTheme(this)
    TM->>UI: Apply new theme
    UI->>User: Show themed interface
```

### Firebase Integration Communication

```mermaid
sequenceDiagram
    participant App as Application
    participant UI as Activities
    participant FCM as FCMService
    participant Analytics as Firebase Analytics
    participant Crash as Firebase Crashlytics
    participant Perf as Firebase Performance
    participant Config as Firebase RemoteConfig
    participant Cloud as Firebase Cloud

    Note over App,Cloud: APP STARTUP
    
    App->>App: onCreate()
    App->>Analytics: initialize()
    App->>Crash: initialize()
    App->>Config: fetch()
    Config->>Cloud: Fetch remote config
    Cloud-->>Config: Config values
    Config->>App: activateFetched()
    
    Note over App,Cloud: USER INTERACTION TRACKING
    
    UI->>Analytics: logEvent("screen_view")
    Analytics->>Cloud: Send event
    
    UI->>Analytics: logEvent("model_loaded")
    Analytics->>Cloud: Send event
    
    UI->>Analytics: logEvent("inference_completed")
    Analytics->>Cloud: Send event
    
    Note over App,Cloud: ERROR HANDLING
    
    UI->>UI: try-catch block
    UI->>Crash: recordException(e)
    Crash->>Crash: Add custom keys
    Crash->>Cloud: Send crash report
    
    Note over App,Cloud: PERFORMANCE MONITORING
    
    UI->>Perf: startTrace("model_load")
    UI->>UI: Load model...
    UI->>Perf: stopTrace()
    Perf->>Cloud: Send trace data
    
    UI->>Perf: startTrace("inference")
    UI->>UI: Run inference...
    UI->>Perf: stopTrace()
    Perf->>Cloud: Send trace data
    
    Note over App,Cloud: PUSH NOTIFICATIONS
    
    Cloud->>FCM: Send notification
    FCM->>FCM: onMessageReceived()
    FCM->>FCM: Build notification
    FCM->>UI: Show notification
    UI->>UI: Handle tap
    UI->>UI: Navigate to screen
    
    Note over App,Cloud: REMOTE CONFIG
    
    UI->>Config: getBoolean("feature_flag")
    Config-->>UI: Feature enabled/disabled
    UI->>UI: Conditionally show feature
```

### Cross-Cutting Concerns Communication

```mermaid
graph TB
    subgraph "All Components"
        COMP[Any Component]
    end
    
    subgraph "Logging System"
        AL[AppLogger.java]
        FS1[File System - logs/]
        FB1[Firebase Crashlytics]
    end
    
    subgraph "Threading System"
        ASI[AppStartupInitializer]
        BG[Background ExecutorService]
        MAIN[Main Thread Handler]
    end
    
    subgraph "Error Handling"
        TRY[try-catch blocks]
        CRASH[Crashlytics]
        TOAST[Toast messages]
        DIALOG[Error dialogs]
    end
    
    subgraph "Configuration"
        SP[SharedPreferences]
        RC[Remote Config]
        JSON[JSON configs]
    end
    
    %% Logging flow
    COMP -->|log message| AL
    AL -->|write| FS1
    AL -->|reportError| FB1
    
    %% Threading flow
    COMP -->|submit task| ASI
    ASI -->|execute on| BG
    BG -->|result to| MAIN
    MAIN -->|update| COMP
    
    %% Error handling flow
    COMP -->|throws| TRY
    TRY -->|critical| CRASH
    TRY -->|user-facing| TOAST
    TRY -->|detailed| DIALOG
    
    %% Configuration flow
    COMP -->|read setting| SP
    COMP -->|check feature| RC
    COMP -->|load config| JSON
    SP -->|provide| COMP
    RC -->|provide| COMP
    JSON -->|provide| COMP
```

---

## Design Patterns

### 1. **MVVM (Model-View-ViewModel)**

Used in llama.cpp integration:
```java
// ViewModel
public class Llama extends ViewModel {
    private MutableLiveData<List<String>> messages;
    private MutableLiveData<String> message;
    
    // Model operations
    public void send(String text) { ... }
    public void load(String path) { ... }
}

// View observes ViewModel
llama.getMessages().observe(this, messages -> {
    // Update UI
});
```

### 2. **Singleton Pattern**

Application-wide single instances:
```java
public class AppLogger {
    private static AppLogger instance;
    
    public static AppLogger getInstance() {
        if (instance == null) {
            instance = new AppLogger();
        }
        return instance;
    }
}

public class LLamaAndroid {
    private static LLamaAndroid instance;
    
    public static LLamaAndroid getInstance() {
        if (instance == null) {
            instance = new LLamaAndroid();
        }
        return instance;
    }
}
```

### 3. **Factory Pattern**

Model loading based on file type:
```java
public void loadModel(File modelFile) {
    String fileName = modelFile.getName().toLowerCase();
    
    if (fileName.endsWith(".gguf")) {
        loadGGUFModel(modelFile);
    } else if (fileName.endsWith(".task")) {
        loadTaskModel(modelFile);
    } else {
        throw new IllegalArgumentException("Unsupported model type");
    }
}
```

### 4. **Observer Pattern**

UI updates via callbacks:
```java
public interface InferenceCallback {
    void onInferenceStart();
    void onInferenceProgress(String currentText);
    void onInferenceComplete();
    void onInferenceError(String error);
}

// Implementation
inferenceHandler.setCallback(new InferenceCallback() {
    @Override
    public void onInferenceProgress(String currentText) {
        // Update UI
    }
});
```

### 5. **Strategy Pattern**

Different inference strategies:
```java
public void handleInference(...) {
    if (modelManager.isUsingLlamaCpp()) {
        handleLlamaCppInference(...);  // Strategy 1
    } else {
        handleMediaPipeInference(...);  // Strategy 2
    }
}
```

### 6. **Builder Pattern**

Complex object construction:
```java
LlmInferenceSession.LlmInferenceSessionOptions options = 
    LlmInferenceSessionOptions.builder()
        .setTopK(topK)
        .setTopP(topP)
        .setTemperature(temperature)
        .setRandomSeed(randomSeed)
        .setGraphOptions(graphOptions)
        .build();
```

### 7. **Adapter Pattern**

RecyclerView adapters:
```java
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        // Adapt data to view
    }
    
    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        // Bind message data to view
    }
}
```

---

## Performance Optimizations

### 1. **Build-Time Optimizations**

#### ProGuard/R8 Configuration
```gradle
buildTypes {
    release {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(
            "proguard-obf-a1b2c3.pro",      // Obfuscation
            "proguard-keep-x9y8z7.pro",     // Keep rules
            "proguard-libs-q7w6e5.pro",     // Library rules
            "proguard-models-m3n4b5.pro",   // Model-specific
            "proguard-adv-u8v7t6.pro"       // Advanced
        )
    }
}
```

**Benefits**:
- Code shrinking: ~30% APK size reduction
- Obfuscation: Security enhancement
- Optimization: Dead code removal

#### DEX Optimization
```gradle
dexOptions {
    preDexLibraries = true       // Pre-dex libraries
    maxProcessCount = 8           // Parallel processing
    javaMaxHeapSize = "4g"        // Memory allocation
}
```

#### Native Library Optimization
```cmake
# 16KB page size alignment (Android 15+)
set(CMAKE_SHARED_LINKER_FLAGS "-Wl,-z,max-page-size=16384")

# Compiler optimizations
set(CMAKE_CXX_FLAGS "-O3 -DNDEBUG")
```

### 2. **Runtime Optimizations**

#### Startup Optimization
```java
@Override
public InitializationProvider create(Context context) {
    // Lazy initialization
    AppStartupInitializer.init(context);
    return this;
}
```

**Techniques**:
- Background thread initialization
- Lazy loading of heavy components
- Deferred Firebase init
- Profile-guided optimization (PGO)

#### Memory Management
```java
// Efficient RecyclerView
adapter.setHasStableIds(true);
recyclerView.setItemViewCacheSize(20);
recyclerView.setRecycledViewPool(viewPool);

// Model unloading
@Override
protected void onDestroy() {
    if (llamaCppInstance != null) {
        llamaCppInstance.unload();
    }
    if (llmInference != null) {
        llmInference.close();
    }
}
```

#### Thread Pool Management
```java
// Shared executor for background tasks
public class AppStartupInitializer {
    private static final ExecutorService backgroundExecutor = 
        Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors()
        );
}
```

### 3. **UI Performance**

#### Smooth Scrolling
```java
// Debounced auto-scroll
private void smoothAutoScrollToBottom() {
    handler.removeCallbacks(scrollRunnable);
    handler.postDelayed(scrollRunnable, 50);
}
```

#### View Recycling
```java
// ViewHolder pattern
public static class ViewHolder extends RecyclerView.ViewHolder {
    TextView messageText;
    CardView messageCard;
    
    // Reuse views efficiently
}
```

#### Layout Optimization
- ConstraintLayout: Flat hierarchy
- ViewStubs: Lazy inflation
- Merge tags: Reduce nesting

### 4. **Network Optimizations**

#### Download Resume
```java
// Resume capability in DownloadService
Request request = new Request.Builder()
    .url(url)
    .addHeader("Range", "bytes=" + downloaded + "-")
    .build();
```

#### Connection Pooling
```java
OkHttpClient client = new OkHttpClient.Builder()
    .connectionPool(new ConnectionPool(5, 5, TimeUnit.MINUTES))
    .build();
```

---

## Security Considerations

### 1. **Data Protection**

#### Sensitive Data Handling
```java
// Never log sensitive data
AppLogger.getInstance().log("User action"); // OK
// AppLogger.getInstance().log("API Key: " + key); // NEVER

// Secure SharedPreferences
SharedPreferences prefs = context.getSharedPreferences(
    "secure_prefs", 
    Context.MODE_PRIVATE
);
```

#### Model Validation
```java
// Validate model files
if (!modelFile.exists() || modelFile.length() == 0) {
    throw new IllegalArgumentException("Invalid model file");
}

// Check file extensions
if (!fileName.endsWith(".gguf") && !fileName.endsWith(".task")) {
    throw new IllegalArgumentException("Unsupported model format");
}
```

### 2. **Permission Management**

```xml
<!-- Runtime permissions -->
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<!-- Legacy storage (API 28 and below) -->
<uses-permission 
    android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="28" />
```

**Request Flow**:
```java
if (ContextCompat.checkSelfPermission(context, permission) 
    != PackageManager.PERMISSION_GRANTED) {
    ActivityCompat.requestPermissions(activity, permissions, REQUEST_CODE);
}
```

### 3. **Network Security**

#### HTTPS Enforcement
```java
OkHttpClient client = new OkHttpClient.Builder()
    .certificatePinner(certificatePinner)
    .build();
```

#### Certificate Pinning (if needed)
```java
CertificatePinner certificatePinner = new CertificatePinner.Builder()
    .add("api.example.com", "sha256/AAAA...")
    .build();
```

### 4. **Code Obfuscation**

ProGuard rules protect intellectual property:
```proguard
# Obfuscate class and member names
-repackageclasses 'a.b.c'
-allowaccessmodification

# Keep model-related classes
-keep class in.nishantapps.zentithllmai.models.** { *; }

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}
```

### 5. **Firebase Security**

#### Firestore Rules (server-side)
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth.uid == userId;
    }
  }
}
```

#### Crashlytics
- Automatic PII redaction
- Custom keys (no sensitive data)
- Opt-out capability

---

## Additional Architecture Details

### Threading Model

```
Main Thread (UI)
├── UI Updates
├── User Interactions
└── Short operations (<16ms)

Background Executor Pool
├── Model Loading
├── Inference Execution
├── File I/O
└── Network Operations

Native Threads (llama.cpp)
├── Model computation
├── Token generation
└── Memory management
```

### Error Handling Strategy

```java
// Layered error handling
try {
    modelManager.loadModel(file);
} catch (IllegalArgumentException e) {
    // Invalid input - show to user
    Toast.makeText(context, e.getMessage(), Toast.LENGTH_SHORT).show();
} catch (IOException e) {
    // I/O error - log and retry
    AppLogger.getInstance().log("I/O error: " + e.getMessage());
    retryWithBackoff();
} catch (Exception e) {
    // Unexpected error - report to Firebase
    FirebaseCrashlytics.getInstance().recordException(e);
    showGenericError();
}
```

### Configuration Management

#### Experiment Flags
```java
// Enable/disable features dynamically
if (prefs.getBoolean("gguf_experiment_enabled", false)) {
    // Enable GGUF support
}

if (remoteConfig.getBoolean("feature_new_ui")) {
    // Show new UI
}
```

#### Model Configuration
```json
{
  "modelName": "llama-2-7b-chat",
  "topK": 40,
  "topP": 0.95,
  "temperature": 0.8,
  "contextWindow": 2048,
  "formatChat": true
}
```

---

## Conclusion

ZentithLLM represents a sophisticated mobile AI application with:

✅ **Dual Inference Engines**: MediaPipe + llama.cpp  
✅ **Modular Architecture**: Clean separation of concerns  
✅ **Performance Optimized**: Startup, runtime, build-time  
✅ **Production Ready**: Error handling, logging, monitoring  
✅ **Extensible Design**: Easy to add new features  
✅ **Security Focused**: Data protection, obfuscation  

### Key Strengths

1. **Flexibility**: Supports multiple model formats
2. **Performance**: Native code + optimizations
3. **User Experience**: Smooth UI, offline capability
4. **Maintainability**: Clean code, separation of concerns
5. **Scalability**: Modular design allows growth

### Areas for Enhancement

1. **Testing**: Add unit tests and integration tests
2. **Documentation**: More inline code documentation
3. **CI/CD**: Automated build and deployment
4. **Analytics**: Enhanced usage tracking
5. **Accessibility**: Improved screen reader support

---

**Document Version**: 1.0  
**Last Updated**: October 28, 2025  
**Author**: AI Architecture Analysis  
**Project**: ZentithLLM v2.0.5
