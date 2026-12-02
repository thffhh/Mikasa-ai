package com.example.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import com.example.data.model.AppCategory
import com.example.data.model.AppOperatingMode
import com.example.data.model.DeviceTelemetry
import com.example.data.model.DiscoveredDeviceApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppDiscoveryEngine {

    suspend fun discoverInstalledApps(context: Context): List<DiscoveredDeviceApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrElse { emptyList() }

        val selfPackage = context.packageName
        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim().ifBlank { pkg }
                val version = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L)).versionName ?: "1.0"
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0).versionName ?: "1.0"
                    }
                } catch (_: Exception) {
                    "1.0"
                }
                val icon = try {
                    info.loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                val category = classifyCategory(pkg, label)
                val (mode, reason, webUrl, caps) = assessCompatibility(pkg, label, category)
                DiscoveredDeviceApp(
                    packageName = pkg,
                    appName = label,
                    versionName = version,
                    category = category,
                    operatingMode = mode,
                    compatibilityReason = reason,
                    webUrl = webUrl,
                    supportedCapabilities = caps,
                    icon = icon
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    internal fun classifyCategory(pkg: String, label: String): AppCategory {
        val hay = "$pkg $label".lowercase()
        return when {
            listOf("whatsapp", "messenger", "orca", "telegram", "messages", "mms", "signal", "viber").any { it in hay } -> AppCategory.MESSAGING
            listOf("facebook", "instagram", "twitter", "x.com", "reddit", "tiktok", "snapchat", "threads").any { it in hay } -> AppCategory.SOCIAL
            listOf("chrome", "browser", "firefox", "brave", "opera", "edge", "webview").any { it in hay } -> AppCategory.BROWSER
            listOf("youtube", "netflix", "vlc", "mxplayer", "video", "twitch", "prime").any { it in hay } -> AppCategory.VIDEO
            listOf("spotify", "music", "soundcloud", "ytmusic", "audio", "podcast").any { it in hay } -> AppCategory.MUSIC
            listOf("gallery", "photos", "camera", "pix").any { it in hay } -> AppCategory.GALLERY
            listOf("gmail", "docs", "drive", "calendar", "notes", "office", "keep", "github", "slack", "notion").any { it in hay } -> AppCategory.PRODUCTIVITY
            listOf("settings", "dialer", "phone", "contacts", "clock", "alarm", "files", "calculator").any { it in hay } -> AppCategory.SYSTEM
            else -> AppCategory.OTHER
        }
    }

    internal data class CompatibilityAssessment(
        val mode: AppOperatingMode,
        val reason: String,
        val webUrl: String?,
        val capabilities: List<String>
    )

    internal fun assessCompatibility(pkg: String, label: String, category: AppCategory): CompatibilityAssessment {
        val hay = "$pkg $label".lowercase()
        return when {
            "youtube" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.CONNECTED,
                reason = "Supported via MIKASA YouTube Workspace & official embedded player. Protected stream ripping is disabled.",
                webUrl = "https://m.youtube.com",
                capabilities = listOf("In-App Playback", "Search", "AI Q&A")
            )
            "chrome" in hay || category == AppCategory.BROWSER -> CompatibilityAssessment(
                mode = AppOperatingMode.VIRTUAL,
                reason = "Mode A Virtual Web Runtime: isolated in-app WebView session inside MIKASA multi-window workspace.",
                webUrl = "https://www.google.com",
                capabilities = listOf("Multi-Window", "Isolated Session", "AI Summary")
            )
            "messenger" in hay || "orca" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.CONNECTED,
                reason = "Personal Messenger private inbox APIs are restricted by Meta. Supported via isolated Web session or Android Share/Intent confirmation.",
                webUrl = "https://www.messenger.com",
                capabilities = listOf("Isolated Web Session", "Share Intent", "Draft & Confirm")
            )
            "whatsapp" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.CONNECTED,
                reason = "WhatsApp APK is signature-protected; supported via verified Share/Deep-Link Intent with user confirmation.",
                webUrl = "https://web.whatsapp.com",
                capabilities = listOf("Draft & Confirm", "Share Intent", "Native Launch")
            )
            "telegram" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.VIRTUAL,
                reason = "Supports isolated Telegram Web session inside MIKASA Workspace plus Share Intent routing.",
                webUrl = "https://web.telegram.org",
                capabilities = listOf("Isolated Web Session", "Share Intent", "Multi-Window")
            )
            "gmail" in hay || "com.google.android.gm" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.CONNECTED,
                reason = "Supported via Android mailto/SENDTO Intents and web workspace with user confirmation.",
                webUrl = "https://mail.google.com",
                capabilities = listOf("Compose Intent", "Web Runtime", "AI Drafting")
            )
            "github" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.VIRTUAL,
                reason = "Full GitHub REST search integration + isolated Web workspace inside MIKASA.",
                webUrl = "https://github.com",
                capabilities = listOf("REST Research", "Web Runtime", "AI Analysis")
            )
            "facebook" in hay || "instagram" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.VIRTUAL,
                reason = "Protected native APK cannot be re-signed without breaking Play Integrity; isolated WebView session supported.",
                webUrl = if ("instagram" in hay) "https://www.instagram.com" else "https://m.facebook.com",
                capabilities = listOf("Isolated Web Session", "Share Intent")
            )
            "bank" in hay || "pay" in hay || "wallet" in hay || "bkash" in hay || "nagad" in hay -> CompatibilityAssessment(
                mode = AppOperatingMode.NATIVE,
                reason = "Financial & DRM/Play-Integrity protected apps cannot be virtualized for security. Native launch only.",
                webUrl = null,
                capabilities = listOf("Native Launch Only")
            )
            else -> CompatibilityAssessment(
                mode = AppOperatingMode.NATIVE,
                reason = "Native APK sandboxing on Android 11+ prevents arbitrary cross-app UI embedding without root/system privileges. Launch natively with confirmation.",
                webUrl = null,
                capabilities = listOf("Native Launch", "Share Target")
            )
        }
    }

    fun collectDeviceTelemetry(context: Context): DeviceTelemetry {
        val bm = runCatching {
            context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        }.getOrNull()
        val batteryPct = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
        }.getOrElse { 100 }
        val charging = runCatching { bm?.isCharging ?: false }.getOrElse { false }

        val (freeBytes, totalBytes) = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            (stat.availableBlocksLong * stat.blockSizeLong) to (stat.blockCountLong * stat.blockSizeLong)
        }.getOrElse { 0L to 0L }
        val gb = 1024.0 * 1024.0 * 1024.0

        val memInfo = ActivityManager.MemoryInfo()
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.getMemoryInfo(memInfo)
        }

        val overlayGranted = runCatching { Settings.canDrawOverlays(context) }.getOrElse { false }

        return DeviceTelemetry(
            deviceModel = Build.MODEL ?: "Android Device",
            manufacturer = Build.MANUFACTURER ?: "Android",
            androidVersion = Build.VERSION.RELEASE ?: "11+",
            apiLevel = Build.VERSION.SDK_INT,
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            batteryPercent = batteryPct,
            charging = charging,
            freeStorageGb = freeBytes / gb,
            totalStorageGb = totalBytes / gb,
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            overlayGranted = overlayGranted
        )
    }

    fun launchNativeApp(context: Context, packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSmsComposer(context: Context, recipient: String, message: String): Boolean {
        return try {
            val cleanRecipient = recipient.trim()
            val uri = if (cleanRecipient.isEmpty()) Uri.parse("smsto:") else Uri.fromParts("smsto", cleanRecipient, null)
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openDialer(context: Context, phoneNumber: String): Boolean {
        return try {
            val cleanNumber = phoneNumber.trim()
            val uri = if (cleanNumber.isEmpty()) Uri.parse("tel:") else Uri.fromParts("tel", cleanNumber, null)
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAlarmIntent(context: Context, hour: Int, minute: Int, label: String): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "MIKASA Reminder" })
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareText(context: Context, text: String, targetPackage: String? = null): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                if (!targetPackage.isNullOrBlank()) {
                    setPackage(targetPackage)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Send via MIKASA").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemSettings(context: Context, action: String = Settings.ACTION_SETTINGS): Boolean {
        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
