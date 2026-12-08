package com.example.body

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.text.TextUtils
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.PowerToolsEngine
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable?
)

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float,
    val batteryHealthLabel: String,
    val usedRamMb: Long,
    val totalRamMb: Long,
    val freeStorageGb: Double,
    val totalStorageGb: Double,
    val networkLabel: String,
    val isOnline: Boolean,
    val mediaVolumePercent: Int,
    val flashlightAvailable: Boolean,
    val flashlightOn: Boolean
)

data class LiveSensorSnapshot(
    val accelText: String = "Idle",
    val gyroText: String = "Idle",
    val lightLux: String = "N/A",
    val compassDegrees: String = "N/A",
    val proximityCm: String = "N/A",
    val active: Boolean = false
)

class DeviceControlManager(private val context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private var torchEnabled = false

    private val _sensorSnapshot = MutableStateFlow(LiveSensorSnapshot())
    val sensorSnapshot: StateFlow<LiveSensorSnapshot> = _sensorSnapshot.asStateFlow()

    private val sensorManager by lazy {
        appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    fun startSensorMonitoring() {
        val sm = sensorManager ?: return
        stopSensorMonitoring()
        listOf(
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_PROXIMITY
        ).forEach { type ->
            sm.getDefaultSensor(type)?.let { sensor ->
                sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        _sensorSnapshot.value = _sensorSnapshot.value.copy(active = true)
    }

    fun stopSensorMonitoring() {
        sensorManager?.unregisterListener(this)
        _sensorSnapshot.value = _sensorSnapshot.value.copy(active = false)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        val cur = _sensorSnapshot.value
        _sensorSnapshot.value = when (ev.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> cur.copy(
                accelText = String.format("X=%.2f Y=%.2f Z=%.2f m/s²", ev.values[0], ev.values[1], ev.values[2])
            )
            Sensor.TYPE_GYROSCOPE -> cur.copy(
                gyroText = String.format("X=%.2f Y=%.2f Z=%.2f rad/s", ev.values[0], ev.values[1], ev.values[2])
            )
            Sensor.TYPE_LIGHT -> cur.copy(
                lightLux = String.format("%.1f lux", ev.values[0])
            )
            Sensor.TYPE_MAGNETIC_FIELD -> cur.copy(
                compassDegrees = String.format("%.1f µT (X=%.1f, Y=%.1f)", kotlin.math.sqrt(ev.values[0] * ev.values[0] + ev.values[1] * ev.values[1]), ev.values[0], ev.values[1])
            )
            Sensor.TYPE_PROXIMITY -> cur.copy(
                proximityCm = String.format("%.1f cm", ev.values[0])
            )
            else -> cur
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun copyToClipboard(label: String, text: String) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readClipboardText(): String {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val item = cm.primaryClip?.getItemAt(0) ?: return ""
        return item.coerceToText(appContext)?.toString().orEmpty()
    }

    fun triggerHapticPulse(patternIndex: Int = 0) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = when (patternIndex) {
                1 -> longArrayOf(0, 60, 50, 60, 50, 140)
                2 -> longArrayOf(0, 200, 100, 200)
                else -> longArrayOf(0, 75)
            }
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(80L)
        }
    }

    fun playTestTone(durationMs: Int = 220) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, durationMs)
        } catch (_: Exception) {
        }
    }

    suspend fun blinkMorseWithTorch(message: String) {
        val morse = PowerToolsEngine.toMorse(message.ifBlank { "SOS" })
        val dotMs = 130L
        try {
            for (ch in morse) {
                when (ch) {
                    '.' -> {
                        setFlashlight(true)
                        delay(dotMs)
                        setFlashlight(false)
                        delay(dotMs)
                    }
                    '-' -> {
                        setFlashlight(true)
                        delay(dotMs * 3)
                        setFlashlight(false)
                        delay(dotMs)
                    }
                    ' ' -> delay(dotMs * 2)
                    '/' -> delay(dotMs * 4)
                }
            }
        } finally {
            setFlashlight(false)
        }
    }

    fun isOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun getNetworkLabel(): String {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G / Cellular Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }
    }

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm / Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Nominal"
        }

        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val availBytes = stat.availableBlocksLong * stat.blockSizeLong
        val totalGb = totalBytes / (1024.0 * 1024.0 * 1024.0)
        val freeGb = availBytes / (1024.0 * 1024.0 * 1024.0)

        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val currentVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val volPct = (currentVol * 100) / maxVol

        val flashAvailable = hasFlashCameraId() != null

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = charging,
            batteryTempC = tempTenths / 10f,
            batteryHealthLabel = healthLabel,
            usedRamMb = usedRamMb,
            totalRamMb = totalRamMb,
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            networkLabel = getNetworkLabel(),
            isOnline = isOnline(),
            mediaVolumePercent = volPct,
            flashlightAvailable = flashAvailable,
            flashlightOn = torchEnabled
        )
    }

    private fun hasFlashCameraId(): String? {
        return try {
            val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setFlashlight(turnOn: Boolean): Result<Boolean> {
        return try {
            val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = hasFlashCameraId()
                ?: return Result.failure(IllegalStateException("Device flash hardware not available."))
            cm.setTorchMode(cameraId, turnOn)
            torchEnabled = turnOn
            Result.success(turnOn)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun setMediaVolumePercent(percent: Int): Int {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt().coerceIn(0, maxVol)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return (target * 100) / maxVol
    }

    fun stepMediaVolume(deltaSteps: Int): Int {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val direction = when {
            deltaSteps > 0 -> AudioManager.ADJUST_RAISE
            deltaSteps < 0 -> AudioManager.ADJUST_LOWER
            else -> AudioManager.ADJUST_SAME
        }
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (cur * 100) / max
    }

    fun getInstalledLauncherApps(): List<InstalledAppInfo> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                InstalledAppInfo(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = try { info.loadIcon(pm) } catch (_: Exception) { null }
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun launchAppByQuery(query: String): Result<String> {
        val clean = query.trim().lowercase()
        val apps = getInstalledLauncherApps()
        val match = apps.firstOrNull { it.label.lowercase() == clean }
            ?: apps.firstOrNull { it.label.lowercase().contains(clean) }
            ?: return Result.failure(IllegalStateException("App \"$query\" was not found on this device."))
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(match.packageName)
            ?: return Result.failure(IllegalStateException("No launchable activity for ${match.label}."))
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(launchIntent)
        return Result.success(match.label)
    }

    fun openPackage(packageName: String): Result<Unit> {
        return try {
            val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)
                ?: return Result.failure(IllegalStateException("App not installed ($packageName)."))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openCameraApp(): Result<Unit> = startSafeIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    fun openAlarm(hour: Int, minute: Int, label: String): Result<Unit> {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startSafeIntent(intent)
    }

    fun openTimer(seconds: Int, label: String): Result<Unit> {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startSafeIntent(intent)
    }

    fun openCalendarInsert(title: String): Result<Unit> {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
        }
        return startSafeIntent(intent)
    }

    fun openYouTubeSearch(query: String): Result<Unit> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded"))
        return startSafeIntent(intent)
    }

    fun openNavigation(destination: String): Result<Unit> {
        val encoded = URLEncoder.encode(destination, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
        return startSafeIntent(intent)
    }

    fun openDialer(phoneOrQuery: String): Result<Unit> {
        val cleanPhone = phoneOrQuery.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
        return startSafeIntent(intent)
    }

    fun openSmsComposer(phone: String, body: String): Result<Unit> {
        val cleanPhone = phone.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanPhone")).apply {
            putExtra("sms_body", body)
        }
        return startSafeIntent(intent)
    }

    fun openWhatsApp(phoneOrName: String, message: String): Result<Unit> {
        val cleanDigits = phoneOrName.filter { it.isDigit() }
        val url = if (cleanDigits.length >= 7) {
            "https://wa.me/$cleanDigits?text=${URLEncoder.encode(message, "UTF-8")}"
        } else {
            "https://wa.me/?text=${URLEncoder.encode("$phoneOrName: $message", "UTF-8")}"
        }
        return startSafeIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun openEmailComposer(recipient: String, subject: String, body: String = ""): Result<Unit> {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(recipient)}")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return startSafeIntent(intent)
    }

    fun openSystemSettings(target: String): Result<Unit> {
        val intent = when (target) {
            "wifi" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "notifications" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            "accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            "overlay" -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${appContext.packageName}")
            )
            "battery" -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        return startSafeIntent(intent)
    }

    fun postReminderNotification(title: String, body: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "anis_reminders_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "ANIS 2.0 Reminders & Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ANIS 2.0 • $title")
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % 100_000).toInt(), notification)
        return true
    }

    @SuppressLint("MissingPermission")
    suspend fun getApproximateLocationLabel(): String {
        val hasCoarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return "Location permission not granted"
        return try {
            val client = LocationServices.getFusedLocationProviderClient(appContext)
            val loc = client.lastLocation.awaitTask()
            if (loc != null) {
                String.format("Lat %.3f, Lon %.3f (±%.0fm)", loc.latitude, loc.longitude, loc.accuracy)
            } else {
                "Coarse location enabled (waiting for GPS/network fix)"
            }
        } catch (e: Exception) {
            "Location unavailable: ${e.localizedMessage}"
        }
    }

    fun isNotificationAccessEnabled(): Boolean {
        val flat = Settings.Secure.getString(appContext.contentResolver, "enabled_notification_listeners")
            ?: return false
        val cn = ComponentName(appContext, AnisNotificationListenerService::class.java)
        return flat.split(":").any { TextUtils.equals(it, cn.flattenToString()) }
    }

    fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getInt(appContext.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1
        if (!enabled) return false
        val services = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val cn = ComponentName(appContext, AnisAccessibilityService::class.java).flattenToString()
        return services.contains(cn, ignoreCase = true)
    }

    fun isOverlayPermissionGranted(): Boolean = Settings.canDrawOverlays(appContext)

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(appContext.packageName)
    }

    private fun startSafeIntent(intent: Intent): Result<Unit> {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
