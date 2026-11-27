package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledAppItem
import com.example.model.RootPolicyMode
import com.example.model.RootStatus
import com.example.ui.AppFilter
import com.example.ui.RootUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
  uiState: RootUiState,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (AppFilter) -> Unit,
  onSavePolicy: (InstalledAppItem, RootPolicyMode, Boolean, Boolean) -> Unit,
  onTestAppWithSu: (InstalledAppItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  var selectedApp by remember { mutableStateOf<InstalledAppItem?>(null) }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.apps_title),
            style = MaterialTheme.typography.headlineSmall,
            color = cs.onBackground,
          )
          Text(
            text = "พบแอปในเครื่อง ${uiState.apps.size} รายการ • อนุญาต Root ${uiState.grantedCount} แอป",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
          )
        }
        val rooted = uiState.rootStatus == RootStatus.ROOTED_ACTIVE
        StatusPill(
          text = if (rooted) "SU ACTIVE" else "POLICY QUEUED",
          containerColor = if (rooted) cs.primaryContainer else cs.tertiaryContainer,
          contentColor = if (rooted) cs.primary else cs.tertiary,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Honest Root enforcement notice if device is not rooted
      if (uiState.rootStatus != RootStatus.ROOTED_ACTIVE) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.small,
          color = cs.tertiaryContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, cs.tertiary.copy(alpha = 0.4f)),
        ) {
          Text(
            text =
              "คุณสามารถกำหนดนโยบาย Root รายแอปล่วงหน้าได้ทันที ทั้งนี้ระบบจะบังคับใช้สิทธิ์ระดับเคอร์เนลจริงเมื่ออุปกรณ์มี Magisk / KernelSU / APatch พร้อมใช้งาน",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onTertiaryContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      // Search box
      OutlinedTextField(
        value = uiState.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(stringResource(R.string.apps_search_hint)) },
        leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(imageVector = Icons.Rounded.Close, contentDescription = "ล้างคำค้นหา")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("apps_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Filter Chips
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(AppFilter.entries) { filter ->
          val selected = uiState.appFilter == filter
          FilterChip(
            selected = selected,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = cs.primaryContainer,
                selectedLabelColor = cs.primary,
              ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("app_filter_${filter.name}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (uiState.isAppsLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = cs.primary)
        }
      } else if (uiState.filteredApps.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Rounded.Apps,
          title = stringResource(R.string.apps_empty_title),
          description = stringResource(R.string.apps_empty_desc),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = uiState.filteredApps, key = { it.packageName }) { app ->
            AppPolicyCard(
              app = app,
              onClick = { selectedApp = app },
            )
          }
        }
      }
    }
  }

  selectedApp?.let { app ->
    // Keep sheet synced with latest uiState copy
    val latestApp = uiState.apps.find { it.packageName == app.packageName } ?: app
    AppPolicyBottomSheet(
      app = latestApp,
      isRooted = uiState.rootStatus == RootStatus.ROOTED_ACTIVE,
      onDismiss = { selectedApp = null },
      onSave = { mode, logging, notify ->
        onSavePolicy(latestApp, mode, logging, notify)
        selectedApp = null
      },
      onTestWithSu = { onTestAppWithSu(latestApp) },
    )
  }
}

@Composable
private fun AppPolicyCard(
  app: InstalledAppItem,
  onClick: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val (pillBg, pillFg) =
    when (app.policy) {
      RootPolicyMode.GRANT -> cs.primaryContainer to cs.primary
      RootPolicyMode.ASK -> cs.tertiaryContainer to cs.tertiary
      RootPolicyMode.DENY -> cs.surfaceContainerHigh to cs.onSurfaceVariant
    }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("app_policy_card_${app.packageName}"),
    shape = MaterialTheme.shapes.medium,
    color = cs.surfaceContainer,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (app.policy == RootPolicyMode.GRANT) cs.primary.copy(alpha = 0.4f) else cs.outlineVariant,
      ),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AppDrawableIcon(drawable = app.icon, contentDescription = app.appName, size = 46.dp)

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = app.appName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (app.isSystemApp) {
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(6.dp))
                  .background(cs.secondaryContainer)
                  .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "SYSTEM",
                style = MaterialTheme.typography.labelSmall,
                color = cs.secondary,
              )
            }
          }
        }
        Text(
          text = app.packageName,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
          color = cs.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "UID ${app.uid} • v${app.versionName}",
          style = MaterialTheme.typography.labelSmall,
          color = cs.onSurfaceVariant.copy(alpha = 0.8f),
        )
      }

      StatusPill(
        text = app.policy.labelTh,
        containerColor = pillBg,
        contentColor = pillFg,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPolicyBottomSheet(
  app: InstalledAppItem,
  isRooted: Boolean,
  onDismiss: () -> Unit,
  onSave: (RootPolicyMode, Boolean, Boolean) -> Unit,
  onTestWithSu: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var mode by remember(app.packageName) { mutableStateOf(app.policy) }
  var logging by remember(app.packageName) { mutableStateOf(app.loggingEnabled) }
  var notifications by remember(app.packageName) { mutableStateOf(app.notificationsEnabled) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = cs.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AppDrawableIcon(drawable = app.icon, contentDescription = app.appName, size = 52.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(text = app.appName, style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
          Text(
            text = "${app.packageName} • UID ${app.uid}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = cs.onSurfaceVariant,
          )
        }
      }

      Text(
        text = "ระดับการเข้าถึง Superuser (SU Policy)",
        style = MaterialTheme.typography.titleSmall,
        color = cs.onSurface,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        RootPolicyMode.entries.forEach { option ->
          val selected = mode == option
          val activeColor =
            when (option) {
              RootPolicyMode.GRANT -> cs.primary
              RootPolicyMode.ASK -> cs.tertiary
              RootPolicyMode.DENY -> cs.error
            }
          Surface(
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { mode = option }
                .testTag("policy_option_${option.name}"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) activeColor.copy(alpha = 0.16f) else cs.surfaceContainer,
            border = BorderStroke(1.5.dp, if (selected) activeColor else cs.outlineVariant),
          ) {
            Box(
              modifier = Modifier.padding(vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = option.labelTh,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) activeColor else cs.onSurfaceVariant,
              )
            }
          }
        }
      }

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("บันทึกประวัติคำสั่ง (Audit Log)", style = MaterialTheme.typography.bodyMedium)
              Text(
                "เก็บประวัติเมื่อแอปนี้ร้องขอสิทธิ์ Root",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
            Switch(checked = logging, onCheckedChange = { logging = it })
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("แจ้งเตือนสถานะ SU", style = MaterialTheme.typography.bodyMedium)
              Text(
                "แสดงผลทุกครั้งที่มีการยกระดับสิทธิ์",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
              )
            }
            Switch(checked = notifications, onCheckedChange = { notifications = it })
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isRooted) {
          OutlinedButton(
            onClick = onTestWithSu,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Rounded.Terminal,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("ตรวจ UID")
          }
        }
        Button(
          onClick = { onSave(mode, logging, notifications) },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_policy_button"),
          colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
        ) {
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("บันทึกสิทธิ์")
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}
