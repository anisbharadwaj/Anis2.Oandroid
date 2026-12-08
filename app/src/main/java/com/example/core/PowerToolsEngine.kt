package com.example.core

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import kotlin.math.ln
import kotlin.math.pow

enum class UnitCategory(val label: String, val units: List<String>) {
    LENGTH("Length", listOf("mm", "cm", "m", "km", "inch", "ft", "yd", "mile")),
    WEIGHT("Weight", listOf("mg", "g", "kg", "ton", "oz", "lb")),
    TEMPERATURE("Temp", listOf("c", "f", "k")),
    DATA("Data", listOf("b", "kb", "mb", "gb", "tb")),
    SPEED("Speed", listOf("m/s", "km/h", "mph", "knots")),
    TIME("Time", listOf("ms", "sec", "min", "hr", "day", "week")),
    AREA("Area", listOf("sqm", "sqkm", "sqft", "acre", "hectare")),
    VOLUME("Volume", listOf("ml", "l", "gal", "cup"))
}

data class TextStats(
    val chars: Int,
    val charsNoSpaces: Int,
    val words: Int,
    val lines: Int,
    val sentences: Int,
    val readingSeconds: Int
)

data class PowerFeatureItem(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val route: String,
    val commandHint: String? = null
)

object PowerToolsEngine {
    private val secureRandom = SecureRandom()

    fun convertUnit(value: Double, fromRaw: String, toRaw: String): Result<Double> {
        val from = normalizeUnit(fromRaw)
        val to = normalizeUnit(toRaw)
        if (from == to) return Result.success(value)

        // Temperature special handling
        if (from in listOf("c", "f", "k") && to in listOf("c", "f", "k")) {
            val celsius = when (from) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            val out = when (to) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
            return Result.success(out)
        }

        val lengthMeters = mapOf(
            "mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0,
            "inch" to 0.0254, "ft" to 0.3048, "yd" to 0.9144, "mile" to 1609.344
        )
        if (from in lengthMeters && to in lengthMeters) {
            return Result.success(value * lengthMeters.getValue(from) / lengthMeters.getValue(to))
        }

        val weightGrams = mapOf(
            "mg" to 0.001, "g" to 1.0, "kg" to 1000.0, "ton" to 1_000_000.0,
            "oz" to 28.3495231, "lb" to 453.59237
        )
        if (from in weightGrams && to in weightGrams) {
            return Result.success(value * weightGrams.getValue(from) / weightGrams.getValue(to))
        }

        val dataBytes = mapOf(
            "b" to 1.0, "kb" to 1024.0, "mb" to 1024.0 * 1024.0,
            "gb" to 1024.0 * 1024.0 * 1024.0, "tb" to 1024.0 * 1024.0 * 1024.0 * 1024.0
        )
        if (from in dataBytes && to in dataBytes) {
            return Result.success(value * dataBytes.getValue(from) / dataBytes.getValue(to))
        }

        val speedMps = mapOf(
            "m/s" to 1.0, "km/h" to (1.0 / 3.6), "mph" to 0.44704, "knots" to 0.514444
        )
        if (from in speedMps && to in speedMps) {
            return Result.success(value * speedMps.getValue(from) / speedMps.getValue(to))
        }

        val timeSec = mapOf(
            "ms" to 0.001, "sec" to 1.0, "min" to 60.0, "hr" to 3600.0,
            "day" to 86400.0, "week" to 604800.0
        )
        if (from in timeSec && to in timeSec) {
            return Result.success(value * timeSec.getValue(from) / timeSec.getValue(to))
        }

        val areaSqm = mapOf(
            "sqm" to 1.0, "sqkm" to 1_000_000.0, "sqft" to 0.092903,
            "acre" to 4046.8564, "hectare" to 10000.0
        )
        if (from in areaSqm && to in areaSqm) {
            return Result.success(value * areaSqm.getValue(from) / areaSqm.getValue(to))
        }

        val volMl = mapOf(
            "ml" to 1.0, "l" to 1000.0, "gal" to 3785.41178, "cup" to 236.588
        )
        if (from in volMl && to in volMl) {
            return Result.success(value * volMl.getValue(from) / volMl.getValue(to))
        }

        return Result.failure(IllegalArgumentException("Incompatible units: $fromRaw -> $toRaw"))
    }

    private fun normalizeUnit(raw: String): String = when (raw.trim().lowercase(Locale.ROOT)) {
        "meter", "meters", "metre", "metres" -> "m"
        "kilometer", "kilometers", "kms" -> "km"
        "centimeter", "centimeters", "cms" -> "cm"
        "millimeter", "millimeters" -> "mm"
        "inches", "in" -> "inch"
        "foot", "feet" -> "ft"
        "yard", "yards" -> "yd"
        "miles", "mi" -> "mile"
        "gram", "grams" -> "g"
        "kilogram", "kilograms", "kgs" -> "kg"
        "pound", "pounds", "lbs" -> "lb"
        "ounce", "ounces" -> "oz"
        "celsius", "degc" -> "c"
        "fahrenheit", "degf" -> "f"
        "kelvin" -> "k"
        "byte", "bytes" -> "b"
        "kilobyte", "kilobytes" -> "kb"
        "megabyte", "megabytes" -> "mb"
        "gigabyte", "gigabytes" -> "gb"
        "terabyte", "terabytes" -> "tb"
        "kmh", "kph" -> "km/h"
        "mps" -> "m/s"
        "second", "seconds", "s" -> "sec"
        "minute", "minutes", "m_time" -> "min"
        "hour", "hours", "h" -> "hr"
        "days" -> "day"
        "weeks" -> "week"
        "liter", "liters", "litre", "litres" -> "l"
        "milliliter", "milliliters" -> "ml"
        "gallon", "gallons" -> "gal"
        else -> raw.trim().lowercase(Locale.ROOT)
    }

    fun calculateEmi(principal: Double, annualRatePercent: Double, months: Int): Double {
        if (principal <= 0 || months <= 0) return 0.0
        val monthlyRate = annualRatePercent / 12.0 / 100.0
        if (monthlyRate == 0.0) return principal / months
        val factor = (1.0 + monthlyRate).pow(months.toDouble())
        return principal * monthlyRate * factor / (factor - 1.0)
    }

    fun calculateCompoundInterest(principal: Double, annualRatePercent: Double, years: Double, compoundsPerYear: Int = 12): Double {
        if (principal <= 0 || years <= 0) return principal
        val r = annualRatePercent / 100.0
        return principal * (1.0 + r / compoundsPerYear).pow(compoundsPerYear * years)
    }

    fun calculateBmi(weightKg: Double, heightMeters: Double): Pair<Double, String> {
        if (weightKg <= 0 || heightMeters <= 0) return 0.0 to "Invalid input"
        val bmi = weightKg / (heightMeters * heightMeters)
        val label = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        return bmi to label
    }

    fun hashText(input: String, algorithm: String): String {
        val bytes = MessageDigest.getInstance(algorithm).digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun base64Encode(input: String): String =
        android.util.Base64.encodeToString(input.toByteArray(StandardCharsets.UTF_8), android.util.Base64.NO_WRAP)

    fun base64Decode(input: String): Result<String> = runCatching {
        val decoded = android.util.Base64.decode(input.trim(), android.util.Base64.DEFAULT)
        String(decoded, StandardCharsets.UTF_8)
    }

    fun urlEncode(input: String): String = URLEncoder.encode(input, "UTF-8")

    fun urlDecode(input: String): Result<String> = runCatching {
        URLDecoder.decode(input, "UTF-8")
    }

    fun prettyJson(raw: String): Result<String> = runCatching {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) JSONArray(trimmed).toString(2)
        else JSONObject(trimmed).toString(2)
    }

    fun generatePassword(length: Int = 16, includeSymbols: Boolean = true): Pair<String, Double> {
        val len = length.coerceIn(6, 64)
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#\$%^&*()-_=+[]{}"
        val pool = upper + lower + digits + if (includeSymbols) symbols else ""
        val sb = StringBuilder(len)
        repeat(len) {
            sb.append(pool[secureRandom.nextInt(pool.length)])
        }
        val entropyBits = len * (ln(pool.length.toDouble()) / ln(2.0))
        return sb.toString() to entropyBits
    }

    fun generateUuid(): String = UUID.randomUUID().toString()

    fun analyzeText(input: String): TextStats {
        val chars = input.length
        val charsNoSpaces = input.count { !it.isWhitespace() }
        val words = input.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val lines = if (input.isEmpty()) 0 else input.lines().size
        val sentences = input.split(Regex("[.!?]+")).count { it.isNotBlank() }
        val readingSec = ((words / 200.0) * 60.0).toInt().coerceAtLeast(if (words > 0) 1 else 0)
        return TextStats(chars, charsNoSpaces, words, lines, sentences, readingSec)
    }

    fun transformCase(input: String, mode: String): String = when (mode) {
        "UPPER" -> input.uppercase(Locale.getDefault())
        "lower" -> input.lowercase(Locale.getDefault())
        "Title" -> input.split(Regex("\\s+")).joinToString(" ") { w ->
            w.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }
        }
        "snake_case" -> input.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        "camelCase" -> {
            val parts = input.trim().lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
            parts.mapIndexed { idx, s -> if (idx == 0) s else s.replaceFirstChar { it.uppercase() } }.joinToString("")
        }
        "Reverse" -> input.reversed()
        else -> input
    }

    fun convertBase(raw: String, fromRadix: Int): Map<String, String> {
        val cleaned = raw.trim().removePrefix("0x").removePrefix("0b")
        val value = cleaned.toLongOrNull(fromRadix) ?: return emptyMap()
        return mapOf(
            "DEC" to value.toString(10),
            "HEX" to "0x" + value.toString(16).uppercase(Locale.US),
            "BIN" to value.toString(2),
            "OCT" to value.toString(8)
        )
    }

    private val morseMap = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
        'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
        'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
        'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
        'Y' to "-.--", 'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---",
        '3' to "...--", '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...",
        '8' to "---..", '9' to "----.", ' ' to "/"
    )

    fun toMorse(text: String): String =
        text.uppercase(Locale.US).mapNotNull { morseMap[it] }.joinToString(" ")

    val defaultPromptTemplates: List<Pair<String, String>> = listOf(
        "Instant Summary" to "Summarize the following in 5 ultra-crisp bullet points with action items:\n",
        "Kotlin Bug Fix" to "Find the root cause and give the cleanest Kotlin/Jetpack Compose fix for:\n",
        "Explain Simply" to "Explain this concept intuitively with one real-world analogy and a 2-line recap:\n",
        "Hindi Translate" to "Translate this naturally into conversational Hindi:\n",
        "Assamese Translate" to "Translate this naturally into Assamese (অসমীয়া):\n",
        "Executive Email" to "Write a polite, high-impact professional email about:\n",
        "Study Flashcards" to "Create 6 active-recall Q&A flashcards for studying:\n",
        "SQL Query" to "Write an optimized SQL query with explanation for:\n",
        "Regex Builder" to "Generate a tested Regex pattern and explain each token for:\n",
        "Interview Prep" to "Ask me 3 tough interview questions and ideal answer frameworks for:\n",
        "Pros & Cons" to "Give a structured Pros, Cons, and Recommendation matrix for:\n",
        "Daily Plan" to "Organize these tasks into a high-focus time-blocked schedule:\n"
    )

    /**
     * Searchable catalog of 100+ ANIS 2.0 capabilities across AI, Tools, Hardware, Vision & Automation.
     */
    val featureCatalog: List<PowerFeatureItem> by lazy {
        buildList {
            // Core AI & Streaming (12)
            add(PowerFeatureItem("ai_turbo", "Hyper-Turbo Gemini Streaming", "AI Brain", "0ms-thinking sub-second SSE token streaming", "chat"))
            add(PowerFeatureItem("ai_flash", "Gemini 2.5 Flash Reasoning", "AI Brain", "High-accuracy fast streaming responses", "chat"))
            add(PowerFeatureItem("ai_deep", "Deep Neural Thinking Mode", "AI Brain", "Multi-step reasoning for coding & math", "chat"))
            add(PowerFeatureItem("ai_cache", "Instant <1ms LRU Prompt Cache", "AI Brain", "Zero-latency recall for repeated queries", "chat"))
            add(PowerFeatureItem("ai_vision", "Multimodal Image Q&A", "AI Vision", "Analyze photos with Gemini Vision", "chat"))
            add(PowerFeatureItem("ai_pdf", "PDF OCR + AI Summarizer", "AI Vision", "Native PdfRenderer + ML Kit + Gemini", "desktop"))
            add(PowerFeatureItem("ai_translate", "EN / HI / AS Live Translator", "AI Brain", "Multilingual chat & voice synthesis", "chat"))
            add(PowerFeatureItem("ai_code", "Kotlin & Code Architect", "AI Brain", "Low-temperature accurate debugging", "chat"))
            add(PowerFeatureItem("ai_tutor", "Interactive Learning Coach", "AI Brain", "Examples, analogies & comprehension checks", "chat"))
            add(PowerFeatureItem("ai_writer", "Executive Email & Copywriter", "AI Brain", "Draft polished emails in seconds", "chat"))
            add(PowerFeatureItem("ai_sql", "SQL & Regex Generator", "AI Brain", "Instant database queries & regex patterns", "chat"))
            add(PowerFeatureItem("ai_interview", "Mock Interview Coach", "AI Brain", "Practice technical & HR interviews", "chat"))

            // Math, Finance & Converters (25)
            add(PowerFeatureItem("calc_sci", "Scientific Expression Solver", "Math & Finance", "sin, cos, tan, log, ln, sqrt, ^, pi, e", "tools", "calculate sqrt(144)+2^5"))
            add(PowerFeatureItem("calc_prog", "Programmer Base Converter", "Math & Finance", "Live DEC / HEX / BIN / OCT sync", "tools", "hex 255"))
            add(PowerFeatureItem("conv_len", "Length Unit Converter", "Converters", "mm, cm, m, km, inch, ft, yd, mile", "tools", "convert 10 km to miles"))
            add(PowerFeatureItem("conv_wt", "Weight & Mass Converter", "Converters", "mg, g, kg, ton, oz, lb", "tools", "convert 70 kg to lb"))
            add(PowerFeatureItem("conv_temp", "Temperature Converter", "Converters", "Celsius, Fahrenheit, Kelvin", "tools", "convert 37 c to f"))
            add(PowerFeatureItem("conv_data", "Data Storage Converter", "Converters", "B, KB, MB, GB, TB binary conversion", "tools", "convert 512 gb to mb"))
            add(PowerFeatureItem("conv_spd", "Speed Converter", "Converters", "m/s, km/h, mph, knots", "tools", "convert 100 km/h to mph"))
            add(PowerFeatureItem("conv_time", "Time Duration Converter", "Converters", "ms, sec, min, hr, day, week", "tools", "convert 48 hr to day"))
            add(PowerFeatureItem("conv_area", "Area Converter", "Converters", "sqm, sqkm, sqft, acre, hectare", "tools"))
            add(PowerFeatureItem("conv_vol", "Volume Converter", "Converters", "ml, l, gal, cup", "tools"))
            add(PowerFeatureItem("fin_emi", "Loan EMI Calculator", "Math & Finance", "Monthly EMI, total interest & payout", "tools", "emi 500000 8.5 60"))
            add(PowerFeatureItem("fin_ci", "Compound Interest Estimator", "Math & Finance", "Future value with compounding", "tools"))
            add(PowerFeatureItem("fin_tip", "Tip & Bill Split Calculator", "Math & Finance", "Instant tip & per-person share", "tools", "tip 15 on 1200"))
            add(PowerFeatureItem("fin_pct", "Percentage Calculator", "Math & Finance", "Instant X% of Y computation", "tools", "18% of 2500"))
            add(PowerFeatureItem("hlth_bmi", "BMI & Health Index", "Math & Finance", "Body Mass Index & status range", "tools", "bmi 70 1.75"))
            add(PowerFeatureItem("rng_coin", "Instant Coin Flip", "Quick Utilities", "Cryptographic 50/50 coin toss", "tools", "flip coin"))
            add(PowerFeatureItem("rng_dice", "RPG / Board Dice Roller", "Quick Utilities", "Roll d6, 2d6, d20, d100", "tools", "roll d20"))
            add(PowerFeatureItem("rng_num", "Random Number Generator", "Quick Utilities", "Custom min-to-max range", "tools", "random 1 to 100"))

            // Dev & Text Studio (18)
            add(PowerFeatureItem("dev_b64", "Base64 Encoder & Decoder", "Dev Toolkit", "Instant UTF-8 Base64 encode/decode", "tools", "base64 encode ANIS"))
            add(PowerFeatureItem("dev_url", "URL Encoder & Decoder", "Dev Toolkit", "Percent-encode query strings", "tools", "url encode hello world"))
            add(PowerFeatureItem("dev_sha", "SHA-256 / SHA-1 / MD5 Hasher", "Dev Toolkit", "Cryptographic digest generator", "tools", "sha256 anis"))
            add(PowerFeatureItem("dev_json", "JSON Formatter & Validator", "Dev Toolkit", "Pretty-print & validate JSON payloads", "tools"))
            add(PowerFeatureItem("dev_regex", "Live Regex Tester", "Dev Toolkit", "Highlight matches & group counts", "tools"))
            add(PowerFeatureItem("dev_uuid", "UUID v4 Generator", "Dev Toolkit", "One-tap unique RFC-4122 IDs", "tools", "uuid"))
            add(PowerFeatureItem("dev_pass", "Entropy Password Generator", "Dev Toolkit", "SecureRandom passwords + bit entropy", "tools", "password"))
            add(PowerFeatureItem("txt_case", "6-Mode Case Transformer", "Dev Toolkit", "UPPER, lower, Title, snake, camel, reverse", "tools"))
            add(PowerFeatureItem("txt_stat", "Word & Reading Time Counter", "Dev Toolkit", "Chars, words, lines, sentences, ETA", "tools"))
            add(PowerFeatureItem("txt_morse", "Morse Code Translator", "Dev Toolkit", "Text to Morse + Torch blinker", "tools", "morse SOS"))
            add(PowerFeatureItem("dev_snip", "Code & Prompt Snippet Vault", "Productivity", "Room-persisted reusable templates", "tools"))
            add(PowerFeatureItem("dev_clip", "Clipboard Capture & AI Prep", "Productivity", "Read clipboard & summarize instantly", "tools"))

            // Productivity, Focus & Trackers (16)
            add(PowerFeatureItem("prod_pomo", "Pomodoro Deep Focus Timer", "Productivity", "25/5 & 50/10 timer + Room session log", "tools"))
            add(PowerFeatureItem("prod_sw", "Precision Lap Stopwatch", "Productivity", "Live ms stopwatch with lap split list", "tools"))
            add(PowerFeatureItem("prod_wc", "Live World Clock Grid", "Productivity", "IST, UTC, EST, PST, GMT, JST, SGT", "tools"))
            add(PowerFeatureItem("prod_hab", "Habit Streak Tracker", "Productivity", "Daily check-ins & streak counters", "tools"))
            add(PowerFeatureItem("prod_exp", "Expense & Spend Ledger", "Productivity", "Track daily spend by category in Room", "tools"))
            add(PowerFeatureItem("prod_mem", "Long-Term Neural Memory", "Memory", "Pinned notes & Secret Guard filter", "memory"))
            add(PowerFeatureItem("prod_tsk", "Tasks & Reminder Queue", "Automation", "Categorized tasks + notifications", "automation"))
            add(PowerFeatureItem("prod_auto", "Voice/Gesture Automation Builder", "Automation", "If-Trigger-Then-Action workflows", "automation"))
            add(PowerFeatureItem("prod_vnote", "M4A Voice Note Recorder", "Memory", "Local AAC audio notes & playback", "memory"))
            add(PowerFeatureItem("prod_bak", "JSON Backup & Restore", "Memory", "Full offline export/import via SAF", "memory"))

            // Hardware, Sensors, Vision & System (20+)
            add(PowerFeatureItem("hw_torch", "Hardware Camera Torch Toggle", "Device & Sensors", "Instant flashlight control", "device", "flashlight on"))
            add(PowerFeatureItem("hw_sos", "SOS Morse Torch Beacon", "Device & Sensors", "Blink real SOS signal via camera flash", "tools"))
            add(PowerFeatureItem("hw_sens", "Live 5-Sensor Lab", "Device & Sensors", "Accelerometer, Gyro, Compass, Light, Proximity", "tools"))
            add(PowerFeatureItem("hw_haptic", "Haptic Pulse Tester", "Device & Sensors", "Test custom tactile feedback patterns", "tools"))
            add(PowerFeatureItem("hw_tone", "Acoustic Tone Generator", "Device & Sensors", "Verify speaker output via ToneGenerator", "tools"))
            add(PowerFeatureItem("hw_ping", "Gemini API Latency Benchmark", "Device & Sensors", "Measure live HTTP RTT in ms", "tools"))
            add(PowerFeatureItem("hw_qr", "ML Kit QR & Barcode Scanner", "AI Vision", "Zero-network image barcode decoder", "desktop"))
            add(PowerFeatureItem("hw_ocr", "ML Kit Offline OCR", "AI Vision", "Extract printed text from images", "desktop"))
            add(PowerFeatureItem("hw_cam", "CameraX Front Hand Gestures", "Gestures", "9 gestures + sensitivity calibration", "gestures"))
            add(PowerFeatureItem("hw_apps", "Smart App Launcher Grid", "Device & Sensors", "Search & launch any installed app", "apps"))
            add(PowerFeatureItem("hw_holo", "Holographic Core HUD", "HUD & Voice", "Reactive 3-ring orb & waveform", "holographic"))
            add(PowerFeatureItem("hw_orb", "Draggable Mini Assistant Orb", "HUD & Voice", "Floating quick voice overlay", "home"))
            add(PowerFeatureItem("hw_notif", "Smart Notification Reader", "Device & Sensors", "Capture & AI-summarize alerts safely", "device"))
            add(PowerFeatureItem("hw_diag", "10-Point Self-Diagnostic Engine", "System", "Live hardware, Room & Gemini ping", "diagnostics"))
            add(PowerFeatureItem("hw_sec", "AES-256 Keystore & Biometric Lock", "Security", "Owner PIN + BiometricPrompt gate", "settings"))
            add(PowerFeatureItem("hw_guard", "SensitiveDataGuard Filter", "Security", "Blocks passwords/OTPs from AI memory", "memory"))
            add(PowerFeatureItem("hw_dial", "Confirmation-Gated Call/SMS/WA", "Security", "Explicit owner approval before launch", "automation"))
            add(PowerFeatureItem("hw_theme", "3 Neon Holographic Themes", "Customization", "Cyber Cyan, Electric Blue, Neural Violet", "settings"))
        }
    }
}
