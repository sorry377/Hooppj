package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppRootPolicyEntity
import com.example.data.local.RootAuditLogEntity
import com.example.data.local.RootDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.RootRepository
import com.example.data.system.DeviceInspector
import com.example.data.system.GuideGenerator
import com.example.data.system.InstalledAppsLoader
import com.example.data.system.RootExecutor
import com.example.model.CheckStep
import com.example.model.DeviceTelemetry
import com.example.model.GuideStep
import com.example.model.InstalledAppItem
import com.example.model.RootMethod
import com.example.model.RootPolicyMode
import com.example.model.RootStatus
import com.example.model.StepProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilter(val label: String) {
  ALL("ทั้งหมด"),
  USER("แอปผู้ใช้"),
  SYSTEM("แอประบบ"),
  GRANTED("อนุญาต Root"),
}

enum class LogFilter(val label: String) {
  ALL("ทั้งหมด"),
  SUCCESS("สำเร็จ"),
  FAILED("ไม่ผ่าน"),
}

data class RootUiState(
  val telemetry: DeviceTelemetry = DeviceTelemetry(),
  val rootStatus: RootStatus = RootStatus.IDLE,
  val checkSteps: List<CheckStep> = emptyList(),
  val rootSummaryTitle: String = "พร้อมตรวจสอบสิทธิ์ Root",
  val rootSummaryDetail: String = "กดปุ่มด้านบนเพื่อสแกนไบนารี su, สถานะ Bootloader และเชื่อมต่อ SU Daemon จริงของเครื่อง",
  val lastCommandOutput: String = "",
  val apps: List<InstalledAppItem> = emptyList(),
  val isAppsLoading: Boolean = true,
  val searchQuery: String = "",
  val appFilter: AppFilter = AppFilter.ALL,
  val selectedGuideMethod: RootMethod = RootMethod.MAGISK,
  val completedGuideSteps: Set<String> = emptySet(),
  val guideSteps: List<GuideStep> = emptyList(),
  val logs: List<RootAuditLogEntity> = emptyList(),
  val logFilter: LogFilter = LogFilter.ALL,
  val darkThemeEnabled: Boolean = true,
) {
  val filteredApps: List<InstalledAppItem>
    get() =
      apps.filter { app ->
        val matchesFilter =
          when (appFilter) {
            AppFilter.ALL -> true
            AppFilter.USER -> !app.isSystemApp
            AppFilter.SYSTEM -> app.isSystemApp
            AppFilter.GRANTED -> app.policy == RootPolicyMode.GRANT
          }
        val q = searchQuery.trim().lowercase()
        val matchesQuery =
          q.isEmpty() ||
            app.appName.lowercase().contains(q) ||
            app.packageName.lowercase().contains(q)
        matchesFilter && matchesQuery
      }

  val filteredLogs: List<RootAuditLogEntity>
    get() =
      logs.filter { log ->
        when (logFilter) {
          LogFilter.ALL -> true
          LogFilter.SUCCESS -> log.success
          LogFilter.FAILED -> !log.success
        }
      }

  val grantedCount: Int
    get() = apps.count { it.policy == RootPolicyMode.GRANT }
}

private data class CoreCheckSnapshot(
  val telemetry: DeviceTelemetry = DeviceTelemetry(),
  val rootStatus: RootStatus = RootStatus.IDLE,
  val checkSteps: List<CheckStep> = emptyList(),
  val summaryTitle: String = "พร้อมตรวจสอบสิทธิ์ Root",
  val summaryDetail: String = "กดปุ่มด้านบนเพื่อสแกนไบนารี su, สถานะ Bootloader และเชื่อมต่อ SU Daemon จริงของเครื่อง",
  val lastCommandOutput: String = "",
)

private data class AppsSnapshot(
  val rawApps: List<InstalledAppItem> = emptyList(),
  val isLoading: Boolean = true,
  val searchQuery: String = "",
  val filter: AppFilter = AppFilter.ALL,
)

class RootViewModel(
  private val repository: RootRepository,
  private val prefsRepository: UserPreferencesRepository,
) : ViewModel() {

  private val coreState = MutableStateFlow(CoreCheckSnapshot())
  private val appsState = MutableStateFlow(AppsSnapshot())
  private val logFilterState = MutableStateFlow(LogFilter.ALL)

  private val combinedAppsFlow =
    combine(appsState, repository.policiesFlow) { appsSnap, policies ->
      val policyMap: Map<String, AppRootPolicyEntity> = policies.associateBy { it.packageName }
      val merged =
        appsSnap.rawApps.map { app ->
          val saved = policyMap[app.packageName]
          if (saved != null) {
            val mode =
              runCatching { RootPolicyMode.valueOf(saved.policy) }.getOrDefault(RootPolicyMode.DENY)
            app.copy(
              policy = mode,
              loggingEnabled = saved.loggingEnabled,
              notificationsEnabled = saved.notificationsEnabled,
            )
          } else {
            app
          }
        }
      appsSnap to merged
    }

  private val combinedPrefsFlow =
    combine(
      prefsRepository.selectedGuideMethod,
      prefsRepository.completedGuideSteps,
      prefsRepository.darkThemeEnabled,
    ) { method, completed, dark ->
      Triple(method, completed, dark)
    }

  val uiState: StateFlow<RootUiState> =
    combine(
        coreState,
        combinedAppsFlow,
        combinedPrefsFlow,
        repository.logsFlow,
        logFilterState,
      ) { core, (appsSnap, mergedApps), (method, completed, dark), logs, logFilter ->
        RootUiState(
          telemetry = core.telemetry,
          rootStatus = core.rootStatus,
          checkSteps = core.checkSteps,
          rootSummaryTitle = core.summaryTitle,
          rootSummaryDetail = core.summaryDetail,
          lastCommandOutput = core.lastCommandOutput,
          apps = mergedApps,
          isAppsLoading = appsSnap.isLoading,
          searchQuery = appsSnap.searchQuery,
          appFilter = appsSnap.filter,
          selectedGuideMethod = method,
          completedGuideSteps = completed,
          guideSteps = GuideGenerator.buildGuideForDevice(core.telemetry, method),
          logs = logs,
          logFilter = logFilter,
          darkThemeEnabled = dark,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RootUiState(),
      )

  init {
    refreshEnvironmentAndApps()
  }

  fun refreshEnvironmentAndApps() {
    viewModelScope.launch {
      val telemetry = repository.inspectDevice()
      coreState.value = coreState.value.copy(telemetry = telemetry)

      val apps = repository.loadInstalledApps()
      appsState.value = appsState.value.copy(rawApps = apps, isLoading = false)
    }
  }

  fun runOneTapRootActivation() {
    if (coreState.value.rootStatus == RootStatus.CHECKING) return

    viewModelScope.launch {
      val initialSteps =
        listOf(
          CheckStep("su_scan", "สแกนไบนารี su และตัวจัดการ Root", "กำลังตรวจสอบพาธระบบ...", StepProgress.RUNNING),
          CheckStep("boot_state", "ตรวจสอบ Bootloader & Verified Boot", "รอตรวจสอบ...", StepProgress.PENDING),
          CheckStep("su_exec", "ขอสิทธิ์ Superuser (su -c id)", "รอตรวจสอบ...", StepProgress.PENDING),
          CheckStep("selinux", "ตรวจสอบ SELinux & Kernel Context", "รอตรวจสอบ...", StepProgress.PENDING),
        )

      coreState.value =
        coreState.value.copy(
          rootStatus = RootStatus.CHECKING,
          checkSteps = initialSteps,
          summaryTitle = "กำลังวิเคราะห์เคอร์เนลและขอสิทธิ์ Root...",
          summaryDetail = "กำลังตรวจสอบ su binary และโครงสร้างระบบของ Android ${coreState.value.telemetry.androidRelease}",
        )

      val telemetry = repository.inspectDevice()
      delay(180)

      val suFoundText =
        when {
          telemetry.detectedSuPaths.isNotEmpty() ->
            "พบไบนารี: ${telemetry.detectedSuPaths.joinToString(", ")}"
          telemetry.detectedRootManager != null ->
            "พบแอปจัดการ: ${telemetry.detectedRootManager} (ยังไม่พบ su ใน PATH)"
          else -> "ไม่พบไบนารี su ใน /system/bin, /system/xbin, /sbin หรือ /debug_ramdisk"
        }

      val step1Done =
        initialSteps.map {
          when (it.id) {
            "su_scan" ->
              it.copy(
                detail = suFoundText,
                progress =
                  if (telemetry.detectedSuPaths.isNotEmpty() || telemetry.detectedRootManager != null)
                    StepProgress.PASSED
                  else StepProgress.FAILED,
              )
            "boot_state" -> it.copy(progress = StepProgress.RUNNING)
            else -> it
          }
        }
      coreState.value = coreState.value.copy(telemetry = telemetry, checkSteps = step1Done)
      delay(180)

      val bootDetail =
        "Verified Boot: ${telemetry.verifiedBootState} | Bootloader: ${telemetry.bootloaderLocked} | Target: ${if (telemetry.requiresInitBoot) "init_boot.img" else "boot.img"}"
      val step2Done =
        step1Done.map {
          when (it.id) {
            "boot_state" -> it.copy(detail = bootDetail, progress = StepProgress.INFO)
            "su_exec" -> it.copy(progress = StepProgress.RUNNING)
            else -> it
          }
        }
      coreState.value = coreState.value.copy(checkSteps = step2Done)

      val suResult = repository.runSuCommand("One-Tap Root Check", "com.example", "id; whoami")
      val hasUidZero = suResult.success && suResult.stdout.contains("uid=0")

      val step3Progress =
        when {
          hasUidZero -> StepProgress.PASSED
          telemetry.detectedSuPaths.isNotEmpty() -> StepProgress.FAILED
          else -> StepProgress.FAILED
        }
      val step3Detail =
        when {
          hasUidZero -> "ยืนยันสิทธิ์สำเร็จ: ${suResult.stdout.lines().firstOrNull().orEmpty()}"
          telemetry.detectedSuPaths.isNotEmpty() ->
            "พบ su แต่คำขอถูกปฏิเสธหรือหมดเวลา (${suResult.stderr.ifBlank { "Exit ${suResult.exitCode}" }})"
          else -> "ไม่พบ su daemon ในเครื่อง (Android ${telemetry.androidRelease} ป้องกันการเขียนทับระดับเคอร์เนลโดยตรง)"
        }

      val step3Done =
        step2Done.map {
          when (it.id) {
            "su_exec" -> it.copy(detail = step3Detail, progress = step3Progress)
            "selinux" -> it.copy(progress = StepProgress.RUNNING)
            else -> it
          }
        }
      coreState.value = coreState.value.copy(checkSteps = step3Done)
      delay(160)

      val selinuxInfo =
        if (hasUidZero) {
          val getEnforceRes = repository.runSuCommand("SELinux Check", "system", "getenforce")
          if (getEnforceRes.success && getEnforceRes.stdout.isNotBlank()) {
            "SELinux: ${getEnforceRes.stdout} | Kernel: ${telemetry.kernelVersion}"
          } else {
            "SELinux: ${telemetry.selinuxState} | Kernel: ${telemetry.kernelVersion}"
          }
        } else {
          "SELinux: ${telemetry.selinuxState} | API ${telemetry.sdkInt} (${telemetry.primaryAbi})"
        }

      val finalSteps =
        step3Done.map {
          if (it.id == "selinux") {
            it.copy(detail = selinuxInfo, progress = if (hasUidZero) StepProgress.PASSED else StepProgress.INFO)
          } else {
            it
          }
        }

      val (finalStatus, finalTitle, finalDetail) =
        when {
          hasUidZero ->
            Triple(
              RootStatus.ROOTED_ACTIVE,
              "เชื่อมต่อ Root สำเร็จ (uid=0)",
              "ระบบ SU พร้อมใช้งานผ่าน ${telemetry.detectedRootManager ?: "Root Daemon"} คุณสามารถสั่งงานเคอร์เนลและจัดการสิทธิ์รายแอปได้ทันที",
            )
          telemetry.detectedSuPaths.isNotEmpty() ->
            Triple(
              RootStatus.DENIED,
              "ตรวจพบ SU แต่ยังไม่ได้รับอนุญาต",
              "พบไบนารี Root ในเครื่อง แต่คำขอถูกปฏิเสธ กรุณาเปิดแอปจัดการ Root ของคุณแล้วอนุญาตสิทธิ์ให้ RootForge",
            )
          else ->
            Triple(
              RootStatus.NOT_ROOTED,
              "เครื่องนี้ยังไม่ได้รูท (Stock Android)",
              "Android ${telemetry.androidRelease} มีระบบ Verified Boot และ SELinux ป้องกัน ไม่สามารถรูทด้วยช่องโหว่จากแอปโดยตรงได้ กรุณาทำตามคู่มือปลดล็อก Bootloader และแฟลช ${if (telemetry.requiresInitBoot) "init_boot.img" else "boot.img"} ที่แท็บ 'วิธีรูท'",
            )
        }

      coreState.value =
        coreState.value.copy(
          telemetry = telemetry,
          rootStatus = finalStatus,
          checkSteps = finalSteps,
          summaryTitle = finalTitle,
          summaryDetail = finalDetail,
          lastCommandOutput =
            if (suResult.stdout.isNotBlank()) suResult.stdout
            else suResult.stderr.ifBlank { "Exit code: ${suResult.exitCode}" },
        )
    }
  }

  fun runQuickCommand(title: String, command: String, requiresSu: Boolean) {
    viewModelScope.launch {
      val result =
        if (requiresSu) {
          repository.runSuCommand(title, "system", command)
        } else {
          repository.runShellDiagnostic(title, command)
        }
      val output =
        listOf(result.stdout, result.stderr).filter { it.isNotBlank() }.joinToString("\n").ifBlank {
          "Exit code: ${result.exitCode}"
        }
      coreState.value = coreState.value.copy(lastCommandOutput = "$ $command\n$output")
    }
  }

  fun updateSearchQuery(query: String) {
    appsState.value = appsState.value.copy(searchQuery = query)
  }

  fun updateAppFilter(filter: AppFilter) {
    appsState.value = appsState.value.copy(filter = filter)
  }

  fun updateAppPolicy(
    app: InstalledAppItem,
    policy: RootPolicyMode,
    loggingEnabled: Boolean,
    notificationsEnabled: Boolean,
  ) {
    viewModelScope.launch {
      val isRooted = coreState.value.rootStatus == RootStatus.ROOTED_ACTIVE
      repository.saveAppPolicy(
        app = app,
        policy = policy,
        loggingEnabled = loggingEnabled,
        notificationsEnabled = notificationsEnabled,
        isRooted = isRooted,
      )
    }
  }

  fun testAppUidWithSu(app: InstalledAppItem) {
    viewModelScope.launch {
      repository.runSuCommand(
        actionTitle = "ตรวจสอบบริบทแอป: ${app.appName}",
        packageName = app.packageName,
        command = "dumpsys package ${app.packageName} | grep -E 'userId|pkgFlags' | head -n 4",
      )
    }
  }

  fun selectGuideMethod(method: RootMethod) {
    viewModelScope.launch { prefsRepository.setSelectedGuideMethod(method) }
  }

  fun toggleGuideStep(method: RootMethod, stepNumber: Int) {
    viewModelScope.launch { prefsRepository.toggleGuideStep("${method.name}_$stepNumber") }
  }

  fun updateLogFilter(filter: LogFilter) {
    logFilterState.value = filter
  }

  fun clearLogs() {
    viewModelScope.launch { repository.clearAuditLogs() }
  }

  fun toggleTheme() {
    viewModelScope.launch {
      prefsRepository.setDarkThemeEnabled(!uiState.value.darkThemeEnabled)
    }
  }

  companion object {
    fun factory(context: Context): ViewModelProvider.Factory {
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val appContext = context.applicationContext
          val db = RootDatabase.getInstance(appContext)
          val repo =
            RootRepository(
              rootDao = db.rootDao(),
              deviceInspector = DeviceInspector(appContext),
              rootExecutor = RootExecutor(),
              appsLoader = InstalledAppsLoader(appContext),
            )
          val prefs = UserPreferencesRepository(appContext)
          return RootViewModel(repo, prefs) as T
        }
      }
    }
  }
}
