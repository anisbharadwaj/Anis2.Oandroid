# UPGRADE ROADMAP — ANIS 2.0 (30+ Advanced Capabilities)

## 30 Advanced Features Implementation Status

| Category | # | Feature | Implementation Status in ANIS 2.0 | Module |
|----------|---|---------|------------------------------------|--------|
| **Intelligence** | 1 | Long-term semantic & categorized memory | **Implemented** (Firestore `memories` + export/restore + prompt injection) | `memory/`, `brain/` |
| **Intelligence** | 2 | Owner recognition & optional auth | **Implemented** (Google Sign-In + BiometricPrompt + Salted Keystore PIN) | `ui/`, `core/` |
| **Intelligence** | 3 | Context-aware conversations | **Implemented** (Rolling chat history + pinned memories + telemetry context) | `brain/` |
| **Intelligence** | 4 | Multilingual EN / HI / AS conversation | **Implemented** (Localized UI strings, language switcher, STT/TTS locales, Gemini) | `voice/`, `brain/` |
| **Intelligence** | 5 | Offline command intelligence | **Implemented** (`OfflineCommandEngine` + zero-network math & device intents) | `brain/` |
| **Intelligence** | 6 | Knowledge & research assistant | **Implemented** (Streaming Gemini responses via Firebase AI Logic) | `brain/` |
| **Intelligence** | 7 | Personalised learning assistant | **Implemented** (`TUTOR` personality mode + structured quizzes & flashcards) | `brain/`, `ui/` |
| **Intelligence** | 8 | Programming & debugging assistant | **Implemented** (`DEVELOPER` personality + code review & diagnostic prompts) | `brain/`, `ui/` |
| **Productivity** | 9 | Document & file management picker | **Implemented** (Zero-permission SAF `OpenDocument` & JSON backup export) | `body/`, `memory/` |
| **Productivity** | 10 | PDF reading & summarization | **Implemented** (Android `PdfRenderer` page inspection + Gemini summary) | `body/`, `ui/` |
| **Productivity** | 11 | Document & notes drafting | **Implemented** (Long-term `NOTE`/`KNOWLEDGE` composer + AI generation) | `ui/`, `memory/` |
| **Productivity** | 12 | Scientific offline calculator | **Implemented** (`ScientificCalculator` recursive-descent parser) | `core/` |
| **Productivity** | 13 | Research Q&A assistant | **Implemented** (Gemini 4 Hydrogen reasoning prompts with structured clarity) | `brain/` |
| **Productivity** | 14 | Topic briefings & summaries | **Implemented** (On-demand AI briefing & study synthesis prompts) | `brain/` |
| **Productivity** | 15 | Cross-language translation | **Implemented** (English ↔ Hindi ↔ Assamese translation prompts) | `brain/`, `voice/` |
| **Productivity** | 16 | Smart application management | **Implemented** (`AppLauncher` searchable grid + PackageManager indexing) | `body/`, `ui/` |
| **Productivity** | 17 | Automation routines & triggers | **Implemented** (`AutomationRule` Firestore collection + one-tap runner) | `memory/`, `ui/` |
| **Productivity** | 18 | Tasks, reminders, alarms & voice notes | **Implemented** (`AssistantTask` cloud sync + Clock/Calendar system intents) | `memory/`, `body/` |
| **Device** | 19 | Location & navigation intent support | **Implemented** (`ACCESS_COARSE_LOCATION` + `geo:` Maps navigation handoff) | `body/` |
| **Device** | 20 | Battery & device health monitoring | **Implemented** (Level, charging, °C thermal, RAM, storage telemetry) | `body/`, `ui/` |
| **Device** | 21 | Wi-Fi & Bluetooth control panels | **Implemented** (`Panel.ACTION_WIFI` + Bluetooth system settings shortcuts) | `body/` |
| **Device** | 22 | Camera, QR, OCR & Vision Q&A | **Implemented** (CameraX Gestures, ML Kit QR/OCR, Gemini multimodal photo Q&A) | `body/`, `brain/` |
| **Device** | 23 | Voice-note capture & sync | **Implemented** (`VOICE_NOTE` tasks captured via STT & synced in Firestore) | `voice/`, `memory/` |
| **Device** | 24 | Productivity & Desktop HUD | **Implemented** (Holographic Home Orb + Desktop Multi-Pane Telemetry Console) | `ui/` |
| **Device** | 25 | Emergency contact shortcut | **Implemented** (Keystore-encrypted emergency number + confirmation dial button) | `core/`, `ui/` |
| **Device** | 26 | Intelligent notification summaries | **Implemented** (`AnisNotificationListenerService` + AI summary + OTP filter) | `body/`, `brain/` |
| **Architecture** | 27 | Modular plugin system | **Implemented** (`PluginRegistry` toggleable capabilities & custom skills) | `core/` |
| **Architecture** | 28 | 10-point self-diagnostic engine | **Implemented** (`SelfDiagnosticEngine` + deep App Check/Gemini ping) | `body/`, `ui/` |
| **Architecture** | 29 | Automated structured error mapping | **Implemented** (`FirestoreErrorHandler` + sanitized diagnostic codes) | `memory/`, `body/` |
| **Architecture** | 30 | Expandable skill & tool registry | **Implemented** (Custom skill creator inside Modular Plugins panel) | `core/`, `ui/` |

---

## Future Roadmap (Phase 2 — Optional Physical Device Enhancements)
1. **Bundled MediaPipe HandLandmarker (`hand_landmarker.task`)**: Upgrade `HandGestureAnalyzer` from YUV centroid motion/posture heuristics to 21-keypoint 3D hand landmark classification if asset size budget (+12 MB) is approved for target builds.
2. **Offline Vosk / Whisper Nano Pack**: Optional in-app downloadable acoustic packs for zero-connectivity Assamese/Hindi speech-to-text beyond Android `SpeechRecognizer`.
3. **True System-Wide Floating Bubble Service**: Add opt-in `ForegroundService` floating overlay bubble with notification controls when `Settings.canDrawOverlays` is granted.
