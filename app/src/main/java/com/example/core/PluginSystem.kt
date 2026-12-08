package com.example.core

/**
 * Modular plugin & expandable skill/tool architecture for ANIS 2.0.
 */
data class AnisPlugin(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val permissionNote: String,
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = true
)

class PluginRegistry {
    private val plugins = mutableListOf(
        AnisPlugin(
            id = "core_voice",
            name = "ANIS Voice & Multilingual STT/TTS",
            description = "English, Hindi, and Assamese voice commands, wake-word detection, and adjustable TTS.",
            category = "Voice",
            permissionNote = "RECORD_AUDIO"
        ),
        AnisPlugin(
            id = "core_gemini",
            name = "Direct Gemini API SSE (2.5 Flash-Lite / Flash)",
            description = "Sub-second HTTP/2 streaming, 0ms-thinking turbo tier, LRU cache, and vision Q&A.",
            category = "Intelligence",
            permissionNote = "INTERNET + GEMINI_API_KEY"
        ),
        AnisPlugin(
            id = "core_room",
            name = "Local Room Neural Database",
            description = "Zero-latency offline SQLite persistence for memories, chats, habits, expenses & snippets.",
            category = "Memory",
            permissionNote = "On-device private storage"
        ),
        AnisPlugin(
            id = "core_gesture",
            name = "CameraX Hand Gesture Engine",
            description = "Front-camera motion & hand posture detection with sensitivity calibration.",
            category = "Vision",
            permissionNote = "CAMERA (explicitly toggled)"
        ),
        AnisPlugin(
            id = "core_mlkit",
            name = "ML Kit QR & OCR Extractor",
            description = "On-device QR code scanner and optical character recognition.",
            category = "Productivity",
            permissionNote = "CAMERA / Photo Picker"
        ),
        AnisPlugin(
            id = "core_device",
            name = "ANIS Body Device Controller",
            description = "Flashlight, Morse SOS, volume, app launcher, alarms, calendar, and settings panels.",
            category = "Device",
            permissionNote = "SET_ALARM / Normal Intents"
        ),
        AnisPlugin(
            id = "core_pdf",
            name = "Native PDF & Document Analyzer",
            description = "PdfRenderer page inspection and Gemini document summarization.",
            category = "Productivity",
            permissionNote = "Storage Access Framework (zero-permission)"
        ),
        AnisPlugin(
            id = "core_calc",
            name = "Scientific & Programmer Calculator",
            description = "Zero-network recursive expression evaluator + DEC/HEX/BIN/OCT converter.",
            category = "Offline",
            permissionNote = "None"
        ),
        AnisPlugin(
            id = "core_power_conv",
            name = "10-Category Unit & Finance Suite",
            description = "Length, weight, temp, data, speed, time, EMI, compound interest, tip & BMI.",
            category = "Power Suite",
            permissionNote = "None"
        ),
        AnisPlugin(
            id = "core_dev_kit",
            name = "Developer & Crypto Toolkit",
            description = "Base64, URL codec, SHA-256/MD5, JSON formatter, Regex tester, UUID & Password Gen.",
            category = "Power Suite",
            permissionNote = "None"
        ),
        AnisPlugin(
            id = "core_focus",
            name = "Pomodoro, Stopwatch & World Clock",
            description = "Deep work countdown with Room session logs, lap stopwatch, and global timezones.",
            category = "Productivity",
            permissionNote = "None"
        ),
        AnisPlugin(
            id = "core_trackers",
            name = "Habit Streak & Expense Ledgers",
            description = "Daily habit streaks, category spend tracking, and reusable prompt snippets.",
            category = "Productivity",
            permissionNote = "On-device Room DB"
        ),
        AnisPlugin(
            id = "core_sensors",
            name = "Hardware 5-Sensor & Haptic Lab",
            description = "Live Accelerometer, Gyroscope, Compass, Ambient Light, Vibration & Tone check.",
            category = "Hardware",
            permissionNote = "Device Sensors / VIBRATE"
        ),
        AnisPlugin(
            id = "core_security",
            name = "Keystore Vault & Biometric Gate",
            description = "AES-256-GCM credential vault and BiometricPrompt owner verification.",
            category = "Security",
            permissionNote = "Hardware Keystore / Biometric"
        )
    )

    fun listPlugins(): List<AnisPlugin> = plugins.toList()

    fun togglePlugin(id: String): List<AnisPlugin> {
        val index = plugins.indexOfFirst { it.id == id }
        if (index >= 0) {
            plugins[index] = plugins[index].copy(enabled = !plugins[index].enabled)
        }
        return plugins.toList()
    }

    fun registerCustomSkill(name: String, description: String, category: String = "Custom"): List<AnisPlugin> {
        val id = "custom_${System.currentTimeMillis()}"
        plugins.add(
            AnisPlugin(
                id = id,
                name = name.trim(),
                description = description.trim(),
                category = category,
                permissionNote = "User-defined AI Skill",
                enabled = true,
                isBuiltIn = false
            )
        )
        return plugins.toList()
    }

    fun isPluginEnabled(id: String): Boolean = plugins.firstOrNull { it.id == id }?.enabled ?: false
}
