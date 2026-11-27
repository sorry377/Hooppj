package com.example.data.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.InstalledAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsLoader(private val context: Context) {

  suspend fun loadLaunchableApps(): List<InstalledAppItem> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val launcherIntent =
        Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }

      val resolveInfos =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION") pm.queryIntentActivities(launcherIntent, 0)
        }

      val seenPackages = mutableSetOf<String>()
      val apps = mutableListOf<InstalledAppItem>()

      for (info in resolveInfos) {
        val appInfo = info.activityInfo?.applicationInfo ?: continue
        val pkg = appInfo.packageName ?: continue
        if (pkg == context.packageName || !seenPackages.add(pkg)) continue

        val label =
          runCatching { pm.getApplicationLabel(appInfo).toString() }
            .getOrDefault(pkg)
            .ifBlank { pkg }

        val versionName =
          runCatching {
              val pkgInfo =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                  @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
                }
              pkgInfo.versionName ?: "1.0"
            }
            .getOrDefault("1.0")

        val isSystem =
          (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

        val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()

        apps +=
          InstalledAppItem(
            packageName = pkg,
            appName = label,
            versionName = versionName,
            uid = appInfo.uid,
            isSystemApp = isSystem,
            icon = icon,
          )
      }

      apps.sortedBy { it.appName.lowercase() }
    }
}
