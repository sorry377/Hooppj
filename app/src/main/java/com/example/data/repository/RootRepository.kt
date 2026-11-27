package com.example.data.repository

import com.example.data.local.AppRootPolicyEntity
import com.example.data.local.RootAuditLogEntity
import com.example.data.local.RootDao
import com.example.data.system.DeviceInspector
import com.example.data.system.InstalledAppsLoader
import com.example.data.system.RootExecutor
import com.example.model.CommandResult
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppItem
import com.example.model.RootPolicyMode
import kotlinx.coroutines.flow.Flow

class RootRepository(
  private val rootDao: RootDao,
  private val deviceInspector: DeviceInspector,
  private val rootExecutor: RootExecutor,
  private val appsLoader: InstalledAppsLoader,
) {

  val policiesFlow: Flow<List<AppRootPolicyEntity>> = rootDao.observePolicies()

  val logsFlow: Flow<List<RootAuditLogEntity>> = rootDao.observeLogs()

  suspend fun inspectDevice(): DeviceTelemetry = deviceInspector.inspect()

  suspend fun loadInstalledApps(): List<InstalledAppItem> = appsLoader.loadLaunchableApps()

  suspend fun runSuCommand(
    actionTitle: String,
    packageName: String,
    command: String,
  ): CommandResult {
    val result = rootExecutor.executeSuCommand(command)
    val outputCombined =
      buildString {
          if (result.stdout.isNotBlank()) append(result.stdout)
          if (result.stderr.isNotBlank()) {
            if (isNotEmpty()) append("\n")
            append(result.stderr)
          }
          if (isEmpty()) append("(no output)")
        }
        .take(1200)

    rootDao.insertLog(
      RootAuditLogEntity(
        actionTitle = actionTitle,
        packageName = packageName,
        command = "su -c \"$command\"",
        output = outputCombined,
        exitCode = result.exitCode,
        success = result.success,
      )
    )
    return result
  }

  suspend fun runShellDiagnostic(actionTitle: String, command: String): CommandResult {
    val result = rootExecutor.executeShellCommand(command)
    val outputCombined =
      listOf(result.stdout, result.stderr).filter { it.isNotBlank() }.joinToString("\n").ifBlank {
        "(no output)"
      }
    rootDao.insertLog(
      RootAuditLogEntity(
        actionTitle = actionTitle,
        packageName = "system",
        command = command,
        output = outputCombined.take(1200),
        exitCode = result.exitCode,
        success = result.success,
      )
    )
    return result
  }

  suspend fun recordAuditEvent(
    actionTitle: String,
    packageName: String,
    command: String,
    output: String,
    exitCode: Int,
    success: Boolean,
  ) {
    rootDao.insertLog(
      RootAuditLogEntity(
        actionTitle = actionTitle,
        packageName = packageName,
        command = command,
        output = output,
        exitCode = exitCode,
        success = success,
      )
    )
  }

  suspend fun saveAppPolicy(
    app: InstalledAppItem,
    policy: RootPolicyMode,
    loggingEnabled: Boolean,
    notificationsEnabled: Boolean,
    isRooted: Boolean,
  ) {
    rootDao.upsertPolicy(
      AppRootPolicyEntity(
        packageName = app.packageName,
        appName = app.appName,
        uid = app.uid,
        policy = policy.name,
        loggingEnabled = loggingEnabled,
        notificationsEnabled = notificationsEnabled,
        updatedAt = System.currentTimeMillis(),
      )
    )

    val statusNote =
      if (isRooted) {
        "บันทึกนโยบาย ${policy.shortCode} สำหรับ UID ${app.uid} (${app.packageName}) พร้อมใช้งานร่วมกับ SU Daemon"
      } else {
        "บันทึกนโยบาย ${policy.shortCode} สำหรับ ${app.appName} (รอเปิดใช้งาน Root บนอุปกรณ์เพื่อบังคับใช้ระดับระบบ)"
      }

    rootDao.insertLog(
      RootAuditLogEntity(
        actionTitle = "อัปเดตสิทธิ์แอป: ${app.appName}",
        packageName = app.packageName,
        command = "policy --uid ${app.uid} --mode ${policy.shortCode}",
        output = statusNote,
        exitCode = 0,
        success = true,
      )
    )
  }

  suspend fun clearAuditLogs() {
    rootDao.clearLogs()
  }
}
