package com.example.model

import android.graphics.drawable.Drawable

enum class RootStatus {
  IDLE,
  CHECKING,
  ROOTED_ACTIVE,
  NOT_ROOTED,
  DENIED,
}

enum class RootPolicyMode(val labelTh: String, val shortCode: String) {
  GRANT("อนุญาต", "GRANT"),
  ASK("ถามก่อน", "ASK"),
  DENY("ปฏิเสธ", "DENY"),
}

enum class RootMethod(val displayName: String, val subtitle: String, val badge: String) {
  MAGISK(
    displayName = "Magisk",
    subtitle = "มาตรฐานสากล (Patch boot / init_boot)",
    badge = "แนะนำทั่วไป",
  ),
  KERNELSU(
    displayName = "KernelSU",
    subtitle = "ระดับเคอร์เนล (GKI 2.0 / Android 12–16)",
    badge = "เสถียรสูงสุด",
  ),
  APATCH(
    displayName = "APatch",
    subtitle = "KernelPatch (รองรับ Kernel 3.18–6.x)",
    badge = "ยืดหยุ่นสูง",
  ),
}

enum class StepProgress {
  PENDING,
  RUNNING,
  PASSED,
  FAILED,
  INFO,
}

data class CheckStep(
  val id: String,
  val title: String,
  val detail: String,
  val progress: StepProgress,
)

data class DeviceTelemetry(
  val manufacturer: String = "",
  val model: String = "",
  val brand: String = "",
  val deviceCodename: String = "",
  val androidRelease: String = "",
  val sdkInt: Int = 0,
  val securityPatch: String = "",
  val primaryAbi: String = "",
  val kernelVersion: String = "",
  val slotSuffix: String = "N/A",
  val dynamicPartitions: Boolean = false,
  val requiresInitBoot: Boolean = false,
  val verifiedBootState: String = "unknown",
  val bootloaderLocked: String = "unknown",
  val selinuxState: String = "Enforcing / Protected",
  val detectedSuPaths: List<String> = emptyList(),
  val detectedRootManager: String? = null,
  val hasBusyBox: Boolean = false,
)

data class InstalledAppItem(
  val packageName: String,
  val appName: String,
  val versionName: String,
  val uid: Int,
  val isSystemApp: Boolean,
  val icon: Drawable?,
  val policy: RootPolicyMode = RootPolicyMode.DENY,
  val loggingEnabled: Boolean = true,
  val notificationsEnabled: Boolean = true,
)

data class CommandResult(
  val command: String,
  val exitCode: Int,
  val stdout: String,
  val stderr: String,
  val success: Boolean,
)

data class GuideStep(
  val stepNumber: Int,
  val title: String,
  val description: String,
  val command: String? = null,
  val warning: String? = null,
)
