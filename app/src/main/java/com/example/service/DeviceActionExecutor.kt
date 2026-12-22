package com.example.service

import android.app.NotificationManager
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.util.Log
import com.example.R
import com.example.data.NovaActionResult

class DeviceActionExecutor(private val context: Context) {
    private val TAG = "DeviceActionExecutor"

    fun toggleFlashlight(enabled: Boolean): NovaActionResult {
        return try {
            val cm = context.getSystemService(CameraManager::class.java)
            val torchCameraId = cm?.cameraIdList?.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cm?.cameraIdList?.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (torchCameraId == null) {
                NovaActionResult(
                    type = "torch",
                    title = "Flashlight unavailable",
                    subtitle = "No camera flash detected on this device.",
                    success = false,
                )
            } else {
                cm.setTorchMode(torchCameraId, enabled)
                NovaActionResult(
                    type = "torch",
                    title = if (enabled) "Flashlight turned ON" else "Flashlight turned OFF",
                    subtitle = "Controlled via Camera torch mode",
                    success = true,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            NovaActionResult(
                type = "torch",
                title = "Flashlight failed",
                subtitle = e.localizedMessage ?: "Unable to toggle flashlight right now.",
                success = false,
            )
        }
    }

    fun adjustVolume(
        streamName: String,
        action: String,
        percent: Int? = null,
    ): NovaActionResult {
        return try {
            val am = context.getSystemService(AudioManager::class.java)
                ?: return NovaActionResult("volume", "Audio unavailable", "AudioManager not found.", false)

            val streamType = when (streamName.lowercase()) {
                "alarm" -> AudioManager.STREAM_ALARM
                "ring", "ringer" -> AudioManager.STREAM_RING
                "notification" -> AudioManager.STREAM_NOTIFICATION
                "call" -> AudioManager.STREAM_VOICE_CALL
                else -> AudioManager.STREAM_MUSIC
            }
            val label = when (streamType) {
                AudioManager.STREAM_ALARM -> "Alarm"
                AudioManager.STREAM_RING -> "Ring"
                AudioManager.STREAM_NOTIFICATION -> "Notification"
                AudioManager.STREAM_VOICE_CALL -> "Call"
                else -> "Media"
            }

            val max = am.getStreamMaxVolume(streamType)
            when (action.lowercase()) {
                "up", "increase" -> {
                    am.adjustStreamVolume(streamType, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                }
                "down", "decrease" -> {
                    am.adjustStreamVolume(streamType, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                }
                "mute" -> {
                    am.adjustStreamVolume(streamType, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                }
                "unmute" -> {
                    am.adjustStreamVolume(streamType, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
                }
                "set" -> {
                    val p = (percent ?: 50).coerceIn(0, 100)
                    val target = ((p / 100f) * max).toInt().coerceIn(0, max)
                    am.setStreamVolume(streamType, target, AudioManager.FLAG_SHOW_UI)
                }
                else -> {
                    am.adjustStreamVolume(streamType, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                }
            }
            val current = am.getStreamVolume(streamType)
            val currentPct = if (max > 0) (current * 100) / max else 0
            NovaActionResult(
                type = "volume",
                title = "$label volume updated",
                subtitle = "Now at $currentPct% ($action)",
                success = true,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Volume adjustment failed", e)
            NovaActionResult(
                type = "volume",
                title = "Volume change failed",
                subtitle = e.localizedMessage ?: "Permission required to adjust this stream.",
                success = false,
            )
        }
    }

    fun setRingerMode(mode: String): NovaActionResult {
        return try {
            val am = context.getSystemService(AudioManager::class.java)
                ?: return NovaActionResult("ringer", "Audio unavailable", "AudioManager not found.", false)
            val nm = context.getSystemService(NotificationManager::class.java)
            val normalized = mode.lowercase()
            if (normalized == "silent" && nm != null && !nm.isNotificationPolicyAccessGranted) {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return NovaActionResult(
                    type = "ringer",
                    title = "Grant DND Access",
                    subtitle = "Opened Do Not Disturb access so NOVA can enable silent mode.",
                    success = false,
                )
            }
            when (normalized) {
                "silent", "mute" -> am.ringerMode = AudioManager.RINGER_MODE_SILENT
                "vibrate" -> am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                else -> am.ringerMode = AudioManager.RINGER_MODE_NORMAL
            }
            NovaActionResult(
                type = "ringer",
                title = "Ringer set to ${normalized.replaceFirstChar { it.uppercase() }}",
                subtitle = "Device sound profile updated",
                success = true,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Ringer mode failed", e)
            NovaActionResult(
                type = "ringer",
                title = "Ringer change failed",
                subtitle = e.localizedMessage ?: "Unable to switch ringer mode.",
                success = false,
            )
        }
    }

    fun openDeviceSetting(settingName: String): NovaActionResult {
        val key = settingName.lowercase().trim()
        val (title, intent) = when {
            key.contains("wifi") || key.contains("internet") -> {
                val i = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
                "Wi-Fi & Internet Panel" to i
            }
            key.contains("bluetooth") || key.contains("bt") -> {
                "Bluetooth Settings" to Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            }
            key.contains("bright") || key.contains("display") || key.contains("screen") -> {
                "Display & Brightness" to Intent(Settings.ACTION_DISPLAY_SETTINGS)
            }
            key.contains("volume") || key.contains("sound") || key.contains("audio") -> {
                val i = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_VOLUME)
                } else {
                    Intent(Settings.ACTION_SOUND_SETTINGS)
                }
                "Sound & Volume Panel" to i
            }
            key.contains("dnd") || key.contains("disturb") || key.contains("zen") -> {
                "Do Not Disturb Settings" to Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            }
            key.contains("airplane") || key.contains("flight") -> {
                "Airplane Mode Settings" to Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            }
            key.contains("battery") || key.contains("power") -> {
                "Battery Saver Settings" to Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            }
            key.contains("location") || key.contains("gps") -> {
                "Location Settings" to Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            }
            key.contains("hotspot") || key.contains("tether") || key.contains("network") -> {
                "Network & Hotspot" to Intent(Settings.ACTION_WIRELESS_SETTINGS)
            }
            key.contains("notif") -> {
                val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                "Notification Settings" to i
            }
            key.contains("app") -> {
                "Apps Settings" to Intent(Settings.ACTION_APPLICATION_SETTINGS)
            }
            else -> {
                "Device Settings" to Intent(Settings.ACTION_SETTINGS)
            }
        }
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            NovaActionResult(
                type = "setting",
                title = "Opened $title",
                subtitle = "Ready to toggle directly on your phone",
                success = true,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening setting: $key", e)
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            NovaActionResult(
                type = "setting",
                title = "Opened Device Settings",
                subtitle = "Direct panel unavailable on this Android version",
                success = true,
            )
        }
    }

    fun setSystemAlarm(hour: Int, minute: Int, label: String): NovaActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "NOVA Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            NovaActionResult(
                type = "alarm",
                title = "Alarm for ${ReminderScheduler.formatTime(hour, minute)}",
                subtitle = label.ifBlank { "Opened Clock app to save alarm" },
                success = true,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Alarm intent failed", e)
            NovaActionResult(
                type = "alarm",
                title = "Clock alarm unavailable",
                subtitle = "Saved as a NOVA notification instead? Just ask!",
                success = false,
            )
        }
    }

    fun setSystemTimer(seconds: Int, label: String): NovaActionResult {
        return try {
            val safeSeconds = seconds.coerceAtLeast(1)
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "NOVA Timer" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val mins = safeSeconds / 60
            val secs = safeSeconds % 60
            val durationLabel = if (mins > 0 && secs > 0) "${mins}m ${secs}s"
            else if (mins > 0) "${mins} min" else "${secs} sec"
            NovaActionResult(
                type = "timer",
                title = "Timer set: $durationLabel",
                subtitle = label.ifBlank { "Started in Clock app" },
                success = true,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Timer intent failed", e)
            NovaActionResult(
                type = "timer",
                title = "Timer unavailable",
                subtitle = e.localizedMessage ?: "No Clock app found to handle timer.",
                success = false,
            )
        }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun requestAddQuickSettingsTile(onResult: (String) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sbm = context.getSystemService(StatusBarManager::class.java)
            if (sbm != null) {
                sbm.requestAddTileService(
                    ComponentName(context, NovaQuickSettingsTileService::class.java),
                    context.getString(R.string.tile_nova_voice),
                    Icon.createWithResource(context, R.drawable.ic_nova_tile),
                    context.mainExecutor,
                ) { resultCode ->
                    val message = when (resultCode) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            "NOVA Voice tile added to Quick Settings!"
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            "NOVA Voice tile is already in your Quick Settings."
                        else ->
                            "Swipe down twice, tap Edit, and drag NOVA Voice into Quick Settings."
                    }
                    onResult(message)
                }
                return
            }
        }
        onResult("Swipe down twice from the top of your screen, tap Edit, and drag NOVA Voice into Quick Settings.")
    }
}
