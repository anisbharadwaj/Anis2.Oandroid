package com.example.brain

import com.example.core.AnisLanguage
import com.example.core.PowerToolsEngine
import com.example.core.ScientificCalculator
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface OfflineAction {
    data class ReplyOnly(val text: String, val toolName: String) : OfflineAction
    data class LaunchApp(val appQuery: String, val reply: String) : OfflineAction
    data class ToggleFlashlight(val turnOn: Boolean, val reply: String) : OfflineAction
    data class AdjustVolume(val direction: Int, val reply: String) : OfflineAction // +1 up, -1 down, 0 status
    data class SetVolumePercent(val percent: Int, val reply: String) : OfflineAction
    data class OpenSettingsPanel(val target: String, val reply: String) : OfflineAction
    data class SetAlarm(val hour: Int, val minute: Int, val label: String, val reply: String) : OfflineAction
    data class SetTimer(val seconds: Int, val label: String, val reply: String) : OfflineAction
    data class AddReminder(val title: String, val reply: String) : OfflineAction
    data class AddMemory(val content: String, val reply: String) : OfflineAction
    data class ConfirmCall(val target: String, val reply: String) : OfflineAction
    data class ConfirmSms(val target: String, val message: String, val reply: String) : OfflineAction
    data class ConfirmWhatsApp(val target: String, val message: String, val reply: String) : OfflineAction
    data class OpenEmail(val recipient: String, val subject: String, val reply: String) : OfflineAction
    data class OpenCalendarEvent(val title: String, val reply: String) : OfflineAction
    data class OpenYouTube(val query: String, val reply: String) : OfflineAction
    data class OpenNavigation(val destination: String, val reply: String) : OfflineAction
    data class DeviceStatusCheck(val checkType: String) : OfflineAction
    data class NavigateScreen(val route: String, val reply: String) : OfflineAction
    data object OpenCamera : OfflineAction
    data object OpenDiagnostics : OfflineAction
}

/**
 * Ultra-fast (<1ms) multilingual offline command & utility engine supporting English, Hindi, Hinglish, and Assamese.
 * Handles 40+ local device actions, converters, crypto/dev tools, finance/health math, and classic JARVIS commands.
 */
object OfflineCommandEngine {
    private val rng = SecureRandom()

    fun parseCommand(rawInput: String, language: AnisLanguage): OfflineAction? {
        val normalized = rawInput
            .replace(Regex("(?i)^(hey|hi|ok|hello)\\s+(anis|jarvis)[,\\s]*"), "")
            .trim()
        val lower = normalized.lowercase(Locale.ROOT)
        if (lower.isBlank()) {
            return OfflineAction.ReplyOnly(
                text = when (language) {
                    AnisLanguage.HINDI -> "नमस्ते अनिस, मैं सुन रही हूँ। बताइए क्या सहायता करूँ?"
                    AnisLanguage.ASSAMESE -> "নমস্কাৰ অনীশ, মই শুনি আছোঁ। কওক মই কি সহায় কৰিব পাৰোঁ?"
                    AnisLanguage.ENGLISH -> "Yes, Anis. ANIS 2.0 Turbo Core is listening and ready."
                },
                toolName = "wake_greeting"
            )
        }

        // 1. Math / Scientific calculator offline
        val calcQuery = when {
            lower.startsWith("calculate ") -> normalized.drop(10)
            lower.startsWith("calc ") -> normalized.drop(5)
            lower.startsWith("solve ") -> normalized.drop(6)
            lower.startsWith("what is ") && lower.any { it.isDigit() } -> normalized.drop(8).trimEnd('?')
            else -> null
        }
        if (calcQuery != null) {
            val eval = ScientificCalculator.evaluate(calcQuery)
            if (eval.isSuccess) {
                val formatted = ScientificCalculator.formatResult(eval.getOrThrow())
                return OfflineAction.ReplyOnly(
                    text = "Calculation result: $calcQuery = $formatted",
                    toolName = "scientific_calculator"
                )
            }
        }

        // 1b. Percentage: "18% of 2500"
        val pctMatch = Regex("(?i)^(\\d+(?:\\.\\d+)?)%\\s+of\\s+(\\d+(?:\\.\\d+)?)$").find(lower)
        if (pctMatch != null) {
            val pct = pctMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val total = pctMatch.groupValues[2].toDoubleOrNull() ?: 0.0
            val ans = ScientificCalculator.formatResult(pct / 100.0 * total)
            return OfflineAction.ReplyOnly("$pct% of $total = $ans", "percent_calc")
        }

        // 1c. Tip calculator: "tip 15 on 1200"
        val tipMatch = Regex("(?i)^tip\\s+(\\d+(?:\\.\\d+)?)%?\\s+(?:on|of)\\s+(\\d+(?:\\.\\d+)?)$").find(lower)
        if (tipMatch != null) {
            val pct = tipMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val bill = tipMatch.groupValues[2].toDoubleOrNull() ?: 0.0
            val tip = bill * pct / 100.0
            return OfflineAction.ReplyOnly(
                "Tip ($pct%): %.2f • Total Bill: %.2f".format(tip, bill + tip),
                "tip_calc"
            )
        }

        // 1d. BMI: "bmi 70 1.75"
        val bmiMatch = Regex("(?i)^bmi\\s+(\\d+(?:\\.\\d+)?)\\s+(\\d+(?:\\.\\d+)?)$").find(lower)
        if (bmiMatch != null) {
            val wt = bmiMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val ht = bmiMatch.groupValues[2].toDoubleOrNull() ?: 0.0
            val (bmi, label) = PowerToolsEngine.calculateBmi(wt, ht)
            return OfflineAction.ReplyOnly("BMI: %.2f (%s)".format(bmi, label), "bmi_calc")
        }

        // 1e. EMI: "emi 500000 8.5 60"
        val emiMatch = Regex("(?i)^emi\\s+(\\d+(?:\\.\\d+)?)\\s+(\\d+(?:\\.\\d+)?)\\s+(\\d+)$").find(lower)
        if (emiMatch != null) {
            val p = emiMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val r = emiMatch.groupValues[2].toDoubleOrNull() ?: 0.0
            val m = emiMatch.groupValues[3].toIntOrNull() ?: 12
            val emi = PowerToolsEngine.calculateEmi(p, r, m)
            return OfflineAction.ReplyOnly(
                "Monthly EMI: %.2f • Total Payable: %.2f".format(emi, emi * m),
                "emi_calc"
            )
        }

        // 1f. Unit Conversion: "convert 10 km to miles"
        val convMatch = Regex("(?i)^convert\\s+(-?\\d+(?:\\.\\d+)?)\\s+([a-zA-Z/]+)\\s+(?:to|in)\\s+([a-zA-Z/]+)$").find(normalized)
        if (convMatch != null) {
            val v = convMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val from = convMatch.groupValues[2]
            val to = convMatch.groupValues[3]
            val res = PowerToolsEngine.convertUnit(v, from, to)
            return res.fold(
                onSuccess = { out ->
                    OfflineAction.ReplyOnly(
                        "$v $from = ${ScientificCalculator.formatResult(out)} $to",
                        "unit_converter"
                    )
                },
                onFailure = { OfflineAction.ReplyOnly(it.message ?: "Unsupported conversion.", "unit_converter") }
            )
        }

        // 1g. Dev / Crypto / Random / Text Instant Utilities
        if (lower == "uuid") {
            return OfflineAction.ReplyOnly("UUID v4: ${PowerToolsEngine.generateUuid()}", "uuid_gen")
        }
        if (lower == "password" || lower.startsWith("genpass")) {
            val len = lower.removePrefix("genpass").trim().toIntOrNull() ?: 16
            val (pwd, bits) = PowerToolsEngine.generatePassword(len, true)
            return OfflineAction.ReplyOnly(
                "Generated Password (${bits.toInt()}-bit entropy): $pwd",
                "password_gen"
            )
        }
        if (lower == "flip coin" || lower == "toss coin") {
            val side = if (rng.nextBoolean()) "HEADS" else "TAILS"
            return OfflineAction.ReplyOnly("Coin Flip: $side", "coin_flip")
        }
        val diceMatch = Regex("(?i)^roll\\s+(\\d*)d(\\d+)$").find(lower)
        if (diceMatch != null || lower == "roll dice") {
            val count = (diceMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1).coerceIn(1, 10)
            val sides = (diceMatch?.groupValues?.get(2)?.toIntOrNull() ?: 6).coerceIn(2, 1000)
            val rolls = List(count) { rng.nextInt(sides) + 1 }
            return OfflineAction.ReplyOnly(
                "Rolled ${count}d$sides: ${rolls.joinToString(", ")} (Total: ${rolls.sum()})",
                "dice_roller"
            )
        }
        val randMatch = Regex("(?i)^random\\s+(\\d+)\\s+(?:to|-)\\s+(\\d+)$").find(lower)
        if (randMatch != null) {
            val min = randMatch.groupValues[1].toIntOrNull() ?: 1
            val max = randMatch.groupValues[2].toIntOrNull() ?: 100
            val lo = minOf(min, max)
            val hi = maxOf(min, max)
            val pick = lo + rng.nextInt((hi - lo + 1).coerceAtLeast(1))
            return OfflineAction.ReplyOnly("Random ($lo..$hi): $pick", "random_gen")
        }
        if (lower.startsWith("base64 encode ")) {
            val text = normalized.drop(14)
            return OfflineAction.ReplyOnly("Base64: ${PowerToolsEngine.base64Encode(text)}", "base64")
        }
        if (lower.startsWith("base64 decode ")) {
            val text = normalized.drop(14)
            val out = PowerToolsEngine.base64Decode(text).getOrElse { "Invalid Base64" }
            return OfflineAction.ReplyOnly("Decoded: $out", "base64")
        }
        if (lower.startsWith("url encode ")) {
            return OfflineAction.ReplyOnly("URL Encoded: ${PowerToolsEngine.urlEncode(normalized.drop(11))}", "url_codec")
        }
        if (lower.startsWith("url decode ")) {
            val out = PowerToolsEngine.urlDecode(normalized.drop(11)).getOrElse { "Invalid URL encoding" }
            return OfflineAction.ReplyOnly("URL Decoded: $out", "url_codec")
        }
        if (lower.startsWith("sha256 ")) {
            return OfflineAction.ReplyOnly("SHA-256: ${PowerToolsEngine.hashText(normalized.drop(7), "SHA-256")}", "hash_sha256")
        }
        if (lower.startsWith("md5 ")) {
            return OfflineAction.ReplyOnly("MD5: ${PowerToolsEngine.hashText(normalized.drop(4), "MD5")}", "hash_md5")
        }
        if (lower.startsWith("hex ")) {
            val map = PowerToolsEngine.convertBase(normalized.drop(4), 10)
            if (map.isNotEmpty()) return OfflineAction.ReplyOnly("Base Conversion: $map", "base_conv")
        }
        if (lower.startsWith("bin ")) {
            val map = PowerToolsEngine.convertBase(normalized.drop(4), 10)
            if (map.isNotEmpty()) return OfflineAction.ReplyOnly("Base Conversion: $map", "base_conv")
        }
        if (lower.startsWith("morse ")) {
            return OfflineAction.ReplyOnly("Morse: ${PowerToolsEngine.toMorse(normalized.drop(6))}", "morse_code")
        }
        if (lower.startsWith("word count ")) {
            val stats = PowerToolsEngine.analyzeText(normalized.drop(11))
            return OfflineAction.ReplyOnly(
                "Words: ${stats.words}, Chars: ${stats.chars}, Reading Time: ${stats.readingSeconds}s",
                "text_stats"
            )
        }
        if (lower.startsWith("reverse ")) {
            return OfflineAction.ReplyOnly(normalized.drop(8).reversed(), "reverse_text")
        }

        // 2. Time and Date
        if (lower in listOf("time", "what time is it", "current time", "date", "today", "samay kya hai", "koto baji", "সময় কিমান")) {
            val now = SimpleDateFormat("hh:mm:ss a, EEEE dd MMM yyyy", Locale.getDefault()).format(Date())
            return OfflineAction.ReplyOnly("Current system time is $now.", "system_clock")
        }

        // 3. Flashlight
        if (lower.contains("flashlight on") || lower.contains("torch on") || lower.contains("flash on") ||
            lower.contains("torch chalao") || lower.contains("লাইট অন")
        ) {
            return OfflineAction.ToggleFlashlight(true, "Activating device flashlight.")
        }
        if (lower.contains("flashlight off") || lower.contains("torch off") || lower.contains("flash off") ||
            lower.contains("torch band") || lower.contains("লাইট অফ")
        ) {
            return OfflineAction.ToggleFlashlight(false, "Turning off device flashlight.")
        }

        // 4. Volume control
        val volMatch = Regex("(?i)^(?:set\\s+)?volume\\s+(?:to\\s+)?(\\d{1,3})%?$").find(lower)
        if (volMatch != null) {
            val pct = (volMatch.groupValues[1].toIntOrNull() ?: 50).coerceIn(0, 100)
            return OfflineAction.SetVolumePercent(pct, "Media volume set to $pct%.")
        }
        if (lower == "mute" || lower == "mute volume") {
            return OfflineAction.SetVolumePercent(0, "Media volume muted (0%).")
        }
        if (lower == "max volume") {
            return OfflineAction.SetVolumePercent(100, "Media volume set to 100%.")
        }
        if (lower.contains("volume up") || lower.contains("increase volume") || lower.contains("awaaz badhao")) {
            return OfflineAction.AdjustVolume(+1, "Increasing media volume.")
        }
        if (lower.contains("volume down") || lower.contains("decrease volume") || lower.contains("awaaz kam")) {
            return OfflineAction.AdjustVolume(-1, "Lowering media volume.")
        }

        // 5. Battery & Device status & Screen Navigation shortcuts
        if (lower.contains("battery") || lower.contains("storage") || lower.contains("ram") || lower.contains("device health")) {
            return OfflineAction.DeviceStatusCheck("telemetry")
        }
        if (lower.contains("diagnostic") || lower.contains("system check") || lower.contains("self check")) {
            return OfflineAction.OpenDiagnostics
        }
        if (lower in listOf("open tools", "power suite", "tools", "open calculator", "open converter")) {
            return OfflineAction.NavigateScreen("tools", "Opening ANIS Power Suite (100+ Tools).")
        }
        if (lower in listOf("open memory", "memories")) {
            return OfflineAction.NavigateScreen("memory", "Opening Memory & Knowledge Base.")
        }
        if (lower in listOf("open gestures", "gesture mode")) {
            return OfflineAction.NavigateScreen("gestures", "Opening Hand Gesture Control.")
        }
        if (lower in listOf("open dashboard", "desktop mode")) {
            return OfflineAction.NavigateScreen("desktop", "Opening Desktop Command Center.")
        }

        // 6. Camera
        if (lower == "open camera" || lower == "camera" || lower.contains("camera kholo")) {
            return OfflineAction.OpenCamera
        }

        // 7. Settings shortcuts
        if (lower.contains("wifi") || lower.contains("wi-fi")) {
            return OfflineAction.OpenSettingsPanel("wifi", "Opening Android Wi-Fi quick settings panel.")
        }
        if (lower.contains("bluetooth")) {
            return OfflineAction.OpenSettingsPanel("bluetooth", "Opening Bluetooth settings.")
        }
        if (lower.contains("open settings")) {
            return OfflineAction.OpenSettingsPanel("main", "Opening Android system settings.")
        }

        // 8. YouTube / Music / Video search
        if (lower.contains("youtube") && (lower.contains("play") || lower.contains("search") || lower.contains("chalao"))) {
            val query = normalized
                .replace(Regex("(?i)(on youtube|youtube|play|search|chalao)"), "")
                .trim()
                .ifEmpty { "trending music" }
            return OfflineAction.OpenYouTube(query, "Opening YouTube for \"$query\".")
        }

        // 9. App Launching (English + Hinglish "YouTube kholo" / "open Spotify")
        val openMatch = Regex("(?i)^open\\s+(.+)$").find(normalized)
        val kholoMatch = Regex("(?i)^(.+?)\\s+(kholo|chalu karo|open karo)$").find(normalized)
        val appTarget = openMatch?.groupValues?.get(1)?.trim() ?: kholoMatch?.groupValues?.get(1)?.trim()
        if (!appTarget.isNullOrBlank()) {
            return OfflineAction.LaunchApp(appTarget, "Searching installed apps for $appTarget...")
        }

        // 10. Alarm & Timer
        val timerMatch = Regex("(?i)(?:set\\s+)?timer\\s+(?:for\\s+)?(\\d+)\\s*(min|minute|minutes|sec|second|seconds)").find(normalized)
        if (timerMatch != null) {
            val amount = timerMatch.groupValues[1].toIntOrNull() ?: 1
            val unit = timerMatch.groupValues[2].lowercase()
            val seconds = if (unit.startsWith("min")) amount * 60 else amount
            return OfflineAction.SetTimer(seconds, "ANIS Timer", "Setting a timer for $amount $unit.")
        }
        val alarmMatch = Regex("(?i)(?:set\\s+)?alarm\\s+(?:for|at)\\s+(\\d{1,2})(?::(\\d{2}))?").find(normalized)
        if (alarmMatch != null) {
            val hour = (alarmMatch.groupValues[1].toIntOrNull() ?: 7).coerceIn(0, 23)
            val minute = (alarmMatch.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
            return OfflineAction.SetAlarm(hour, minute, "ANIS Alarm", "Preparing alarm for %02d:%02d.".format(hour, minute))
        }

        // 11. Reminders & Memory
        val remindMatch = Regex("(?i)^remind me (?:to )?(.+)$").find(normalized)
        if (remindMatch != null) {
            val title = remindMatch.groupValues[1].trim()
            return OfflineAction.AddReminder(title, "Added reminder: \"$title\".")
        }
        val rememberMatch = Regex("(?i)^remember (?:that )?(.+)$").find(normalized)
        if (rememberMatch != null) {
            val fact = rememberMatch.groupValues[1].trim()
            return OfflineAction.AddMemory(fact, "Saving to ANIS Long-Term Memory...")
        }

        // 12. Calendar / Email / Navigation
        if (lower.startsWith("schedule ") || lower.startsWith("add event ") || lower.startsWith("calendar ")) {
            val eventTitle = normalized.replace(Regex("(?i)^(schedule|add event|calendar)\\s*"), "").trim().ifEmpty { "ANIS Meeting" }
            return OfflineAction.OpenCalendarEvent(eventTitle, "Opening Calendar to schedule \"$eventTitle\".")
        }
        if (lower.startsWith("navigate to ") || lower.startsWith("directions to ")) {
            val dest = normalized.replace(Regex("(?i)^(navigate to|directions to)\\s*"), "").trim()
            if (dest.isNotEmpty()) {
                return OfflineAction.OpenNavigation(dest, "Launching navigation to $dest.")
            }
        }
        if (lower.startsWith("send email") || lower.startsWith("compose email")) {
            return OfflineAction.OpenEmail("", "Message from ANIS 2.0", "Opening email composer.")
        }

        // 13. Confirmation-gated Communications (Call / SMS / WhatsApp)
        val callMatch = Regex("(?i)^call\\s+(.+)$").find(normalized)
        if (callMatch != null) {
            val target = callMatch.groupValues[1].trim()
            return OfflineAction.ConfirmCall(target, "Confirmation required before dialing $target.")
        }
        val whatsappMatch = Regex("(?i)^(?:whatsapp|send whatsapp to)\\s+([^:]+?)(?:\\s+(?:saying|message)\\s+(.+))?$").find(normalized)
        if (whatsappMatch != null) {
            val target = whatsappMatch.groupValues[1].trim()
            val msg = whatsappMatch.groupValues[2].trim()
            return OfflineAction.ConfirmWhatsApp(target, msg, "Confirmation required before opening WhatsApp for $target.")
        }
        val smsMatch = Regex("(?i)^(?:sms|text|send sms to)\\s+([^:]+?)(?:\\s+(?:saying|message)\\s+(.+))?$").find(normalized)
        if (smsMatch != null) {
            val target = smsMatch.groupValues[1].trim()
            val msg = smsMatch.groupValues[2].trim()
            return OfflineAction.ConfirmSms(target, msg, "Confirmation required before preparing SMS to $target.")
        }

        return null
    }

    fun offlineFallbackMessage(prompt: String, language: AnisLanguage): String {
        val calcAttempt = ScientificCalculator.evaluate(prompt)
        if (calcAttempt.isSuccess) {
            return "Offline Calculator: ${ScientificCalculator.formatResult(calcAttempt.getOrThrow())}"
        }
        return when (language) {
            AnisLanguage.HINDI -> "ऑफ़लाइन मोड सक्रिय है। आप ऐप्स खोल सकते हैं, यूनिट बदल सकते हैं, हैश/पासवर्ड बना सकते हैं, या वैज्ञानिक गणना कर सकते हैं। Gemini AI उत्तरों के लिए इंटरनेट कनेक्शन आवश्यक है।"
            AnisLanguage.ASSAMESE -> "অফলাইন মোড সক্ৰিয় আছে। আপুনি এপ্‌ খুলিব পাৰে, একক ৰূপান্তৰ, পাছৱৰ্ড/হেশ্ব, ফ্লেছলাইট বা গণনা কৰিব পাৰে। Gemini AI উত্তৰৰ বাবে ইণ্টাৰনেট সংযোগৰ প্ৰয়োজন।"
            AnisLanguage.ENGLISH -> "Offline Core active. Local device controls, 40+ instant converters & dev tools, alarms, reminders, and scientific math work offline; connect to the internet for Gemini API streaming."
        }
    }
}
