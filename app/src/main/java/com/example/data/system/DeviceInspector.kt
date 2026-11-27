package com.example.data.system

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.system.Os
import com.example.model.DeviceTelemetry
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceInspector(private val context: Context) {

  private val knownSuLocations =
    listOf(
      "/system/bin/su",
      "/system/xbin/su",
      "/sbin/su",
      "/debug_ramdisk/su",
      "/vendor/bin/su",
      "/su/bin/su",
      "/system/sd/xbin/su",
      "/system/bin/failsafe/su",
      "/data/local/xbin/su",
      "/data/local/bin/su",
      "/data/local/su",
      "/data/local/tmp/su",
    )

  private val knownBusyBoxLocations =
    listOf("/system/bin/busybox", "/system/xbin/busybox", "/sbin/busybox", "/data/adb/magisk/busybox")

  private val knownRootPackages =
    listOf(
      "com.topjohnwu.magisk" to "Magisk",
      "me.weishu.kernelsu" to "KernelSU",
      "me.bmax.apatch" to "APatch",
      "eu.chainfire.supersu" to "SuperSU",
    )

  suspend fun inspect(): DeviceTelemetry =
    withContext(Dispatchers.IO) {
      val suPaths = mutableSetOf<String>()
      knownSuLocations.forEach { path ->
        if (runCatching { File(path).exists() }.getOrDefault(false)) {
          suPaths += path
        }
      }

      val whichSu = runShellProp("which", "su")
      if (whichSu.isNotBlank() && whichSu.startsWith("/")) {
        suPaths += whichSu
      }

      val hasBusyBox =
        knownBusyBoxLocations.any { runCatching { File(it).exists() }.getOrDefault(false) } ||
          runShellProp("which", "busybox").startsWith("/")

      val rootManager = detectInstalledRootManager()

      val slotSuffix = getProp("ro.boot.slot_suffix").ifBlank { "Non-A/B" }
      val dynamicPartitions = getProp("ro.boot.dynamic_partitions") == "true"
      val verifiedBoot = getProp("ro.boot.verifiedbootstate").ifBlank { "unknown" }
      val flashLocked =
        when (getProp("ro.boot.flash.locked")) {
          "1" -> "Locked (1)"
          "0" -> "Unlocked (0)"
          else -> getProp("ro.boot.vbmeta.device_state").ifBlank { "unknown" }
        }

      val selinux = readSelinuxState()
      val kernelRelease = runCatching { Os.uname().release }.getOrDefault("unknown")

      DeviceTelemetry(
        manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
        model = Build.MODEL,
        brand = Build.BRAND.replaceFirstChar { it.uppercase() },
        deviceCodename = Build.DEVICE,
        androidRelease = Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString(),
        sdkInt = Build.VERSION.SDK_INT,
        securityPatch = Build.VERSION.SECURITY_PATCH ?: "unknown",
        primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
        kernelVersion = kernelRelease,
        slotSuffix = slotSuffix,
        dynamicPartitions = dynamicPartitions,
        requiresInitBoot = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        verifiedBootState = verifiedBoot,
        bootloaderLocked = flashLocked,
        selinuxState = selinux,
        detectedSuPaths = suPaths.toList().sorted(),
        detectedRootManager = rootManager,
        hasBusyBox = hasBusyBox,
      )
    }

  private fun detectInstalledRootManager(): String? {
    val pm = context.packageManager
    for ((pkg, label) in knownRootPackages) {
      val installed =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
              @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
            }
          }
          .isSuccess
      if (installed) return "$label ($pkg)"
    }
    return null
  }

  private fun readSelinuxState(): String {
    val enforceFile = File("/sys/fs/selinux/enforce")
    runCatching {
        if (enforceFile.canRead()) {
          return when (enforceFile.readText().trim()) {
            "1" -> "Enforcing"
            "0" -> "Permissive"
            else -> "Active"
          }
        }
      }
    val prop = runShellProp("getenforce")
    return when {
      prop.equals("Enforcing", ignoreCase = true) -> "Enforcing"
      prop.equals("Permissive", ignoreCase = true) -> "Permissive"
      else -> "Enforcing (Protected)"
    }
  }

  private fun getProp(key: String): String = runShellProp("getprop", key)

  private fun runShellProp(vararg args: String): String {
    return runCatching {
        val process = ProcessBuilder(*args).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader().use { it.readText() }.trim()
        process.waitFor()
        out
      }
      .getOrDefault("")
  }
}
