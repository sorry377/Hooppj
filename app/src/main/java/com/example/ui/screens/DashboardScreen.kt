package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CheckStep
import com.example.model.RootStatus
import com.example.model.StepProgress
import com.example.ui.RootUiState
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryTile
import com.example.ui.components.TerminalOutputBox
import com.example.ui.components.statusColors
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun DashboardScreen(
  uiState: RootUiState,
  onOneTapRoot: () -> Unit,
  onRefreshTelemetry: () -> Unit,
  onRunQuickCommand: (title: String, command: String, requiresSu: Boolean) -> Unit,
  onNavigateToGuide: () -> Unit,
  onNavigateToApps: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val (pillContainer, pillContent) = statusColors(uiState.rootStatus)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.dashboard_title),
              style = MaterialTheme.typography.headlineMedium,
              color = cs.onBackground,
            )
            Text(
              text = stringResource(R.string.dashboard_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onRefreshTelemetry,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_telemetry_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.btn_recheck_root),
              tint = cs.secondary,
            )
          }
        }

        // Hero One-Tap Root Core Card
        HeroRootCoreCard(
          uiState = uiState,
          pillContainer = pillContainer,
          pillContent = pillContent,
          onOneTapRoot = onOneTapRoot,
          onNavigateToGuide = onNavigateToGuide,
          onNavigateToApps = onNavigateToApps,
        )

        // Live Verification Pipeline
        AnimatedVisibility(visible = uiState.checkSteps.isNotEmpty()) {
          VerificationPipelineCard(steps = uiState.checkSteps)
        }

        // Quick Kernel / Diagnostic Tools
        Text(
          text = stringResource(R.string.section_quick_tools),
          style = MaterialTheme.typography.titleMedium,
          color = cs.onBackground,
        )

        val isRooted = uiState.rootStatus == RootStatus.ROOTED_ACTIVE
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          val tools =
            listOf(
              Triple("UID & Context", "id", isRooted),
              Triple("Kernel Info", "uname -a", false),
              Triple("SELinux", "getenforce", isRooted),
              Triple("Mounts", "mount | head -n 6", isRooted),
              Triple("SU Paths", "which su || echo 'su not in PATH'", false),
            )
          items(tools) { (label, cmd, reqSu) ->
            QuickToolChip(
              label = label,
              requiresSu = reqSu,
              onClick = { onRunQuickCommand(label, cmd, reqSu) },
            )
          }
        }

        AnimatedVisibility(visible = uiState.lastCommandOutput.isNotBlank()) {
          TerminalOutputBox(
            output = uiState.lastCommandOutput,
            title = "REALTIME KERNEL / SHELL OUTPUT",
          )
        }

        // System Telemetry Grid
        Text(
          text = stringResource(R.string.section_telemetry),
          style = MaterialTheme.typography.titleMedium,
          color = cs.onBackground,
        )

        val t = uiState.telemetry
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryTile(
              label = "รุ่นอุปกรณ์",
              value = "${t.manufacturer} ${t.model} (${t.deviceCodename})",
              icon = Icons.Rounded.PhoneAndroid,
              accentColor = cs.secondary,
              modifier = Modifier.weight(1f),
            )
            TelemetryTile(
              label = "ระบบ Android",
              value = "Android ${t.androidRelease} • API ${t.sdkInt}",
              icon = Icons.Rounded.VerifiedUser,
              accentColor = cs.primary,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryTile(
              label = "สถาปัตยกรรม & Kernel",
              value = "${t.primaryAbi}\n${t.kernelVersion.take(26)}",
              icon = Icons.Rounded.Memory,
              accentColor = cs.secondary,
              modifier = Modifier.weight(1f),
            )
            TelemetryTile(
              label = "Bootloader & AVB",
              value = "${t.bootloaderLocked}\nVerified: ${t.verifiedBootState}",
              icon = Icons.Rounded.Security,
              accentColor = cs.tertiary,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TelemetryTile(
              label = "พาร์ติชันรูท & Slot",
              value = "${if (t.requiresInitBoot) "init_boot.img" else "boot.img"} • Slot ${t.slotSuffix}",
              icon = Icons.Rounded.Storage,
              accentColor = cs.primary,
              modifier = Modifier.weight(1f),
            )
            TelemetryTile(
              label = "ตัวจัดการ Root ในเครื่อง",
              value = t.detectedRootManager ?: "ยังไม่พบ Magisk / KernelSU",
              icon = Icons.Rounded.DeveloperBoard,
              accentColor = if (t.detectedRootManager != null) cs.primary else cs.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun HeroRootCoreCard(
  uiState: RootUiState,
  pillContainer: Color,
  pillContent: Color,
  onOneTapRoot: () -> Unit,
  onNavigateToGuide: () -> Unit,
  onNavigateToApps: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  val statusLabel =
    when (uiState.rootStatus) {
      RootStatus.IDLE -> "READY • STANDBY"
      RootStatus.CHECKING -> "SCANNING KERNEL..."
      RootStatus.ROOTED_ACTIVE -> "ROOTED • UID=0 ACTIVE"
      RootStatus.NOT_ROOTED -> "UNROOTED • STOCK"
      RootStatus.DENIED -> "SU DENIED"
    }

  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 1.09f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulseScale",
    )

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, pillContent.copy(alpha = 0.35f)),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_kernel_hero),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = 0.24f,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(cs.surface.copy(alpha = 0.72f), cs.surfaceContainer.copy(alpha = 0.96f))
              )
            )
      )

      Column(
        modifier = Modifier.padding(20.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatusPill(
            text = statusLabel,
            containerColor = pillContainer,
            contentColor = pillContent,
          )
          Text(
            text = "Android ${uiState.telemetry.androidRelease}",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
          )
        }

        // Tactile Central One-Tap Root Core Button
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(vertical = 6.dp),
        ) {
          val activeRingScale =
            if (uiState.rootStatus == RootStatus.CHECKING || uiState.rootStatus == RootStatus.ROOTED_ACTIVE)
              pulseScale
            else 1f
          Box(
            modifier =
              Modifier.size(134.dp)
                .scale(activeRingScale)
                .clip(CircleShape)
                .background(pillContent.copy(alpha = 0.10f))
                .border(1.5.dp, pillContent.copy(alpha = 0.35f), CircleShape)
          )
          Surface(
            modifier =
              Modifier.size(106.dp)
                .clip(CircleShape)
                .clickable(
                  enabled = uiState.rootStatus != RootStatus.CHECKING,
                  onClick = onOneTapRoot,
                )
                .testTag("one_tap_root_button"),
            shape = CircleShape,
            color = pillContainer,
            border = BorderStroke(2.dp, pillContent),
            tonalElevation = 6.dp,
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              if (uiState.rootStatus == RootStatus.CHECKING) {
                CircularProgressIndicator(
                  modifier = Modifier.size(32.dp),
                  color = pillContent,
                  strokeWidth = 3.dp,
                )
              } else {
                Icon(
                  imageVector =
                    if (uiState.rootStatus == RootStatus.ROOTED_ACTIVE) Icons.Rounded.Shield
                    else Icons.Rounded.PowerSettingsNew,
                  contentDescription = stringResource(R.string.btn_one_tap_root),
                  tint = pillContent,
                  modifier = Modifier.size(34.dp),
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  when (uiState.rootStatus) {
                    RootStatus.CHECKING -> "กำลังเช็ค..."
                    RootStatus.ROOTED_ACTIVE -> "SU ACTIVE"
                    else -> "ROOT CHECK"
                  },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pillContent,
              )
            }
          }
        }

        Text(
          text = uiState.rootSummaryTitle,
          style = MaterialTheme.typography.titleLarge,
          color = cs.onSurface,
        )
        Text(
          text = uiState.rootSummaryDetail,
          style = MaterialTheme.typography.bodyMedium,
          color = cs.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onOneTapRoot,
            enabled = uiState.rootStatus != RootStatus.CHECKING,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("primary_root_cta"),
            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
          ) {
            Icon(
              imageVector = Icons.Rounded.AdminPanelSettings,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (uiState.rootStatus == RootStatus.CHECKING)
                  stringResource(R.string.btn_checking_root)
                else stringResource(R.string.btn_one_tap_root),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (uiState.rootStatus == RootStatus.NOT_ROOTED || uiState.rootStatus == RootStatus.DENIED) {
            OutlinedButton(
              onClick = onNavigateToGuide,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("go_to_guide_button"),
              border = BorderStroke(1.dp, cs.tertiary),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.tertiary),
            ) {
              Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.btn_go_to_guide),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          } else {
            OutlinedButton(
              onClick = onNavigateToApps,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("go_to_apps_button"),
              border = BorderStroke(1.dp, cs.secondary),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.secondary),
            ) {
              Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "จัดการแอป (${uiState.grantedCount})",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VerificationPipelineCard(steps: List<CheckStep>) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = cs.surfaceContainerLow,
    border = BorderStroke(1.dp, cs.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "ขั้นตอนการตรวจสอบระบบ (Live Diagnostics)",
        style = MaterialTheme.typography.titleSmall,
        color = cs.onSurface,
      )
      steps.forEach { step ->
        val (icon, tint) =
          when (step.progress) {
            StepProgress.PASSED -> Icons.Rounded.CheckCircle to cs.primary
            StepProgress.FAILED -> Icons.Rounded.ErrorOutline to cs.error
            StepProgress.RUNNING -> Icons.Rounded.HourglassTop to cs.secondary
            StepProgress.INFO -> Icons.Rounded.Info to cs.tertiary
            StepProgress.PENDING -> Icons.AutoMirrored.Rounded.ArrowForward to cs.onSurfaceVariant
          }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = step.title,
            tint = tint,
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = step.title,
              style = MaterialTheme.typography.labelLarge,
              color = cs.onSurface,
            )
            Text(
              text = step.detail,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
              color = cs.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickToolChip(
  label: String,
  requiresSu: Boolean,
  onClick: () -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, if (requiresSu) cs.primary.copy(alpha = 0.45f) else cs.outline),
    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = if (requiresSu) "# $label" else "$ $label",
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
        color = if (requiresSu) cs.primary else cs.secondary,
      )
    }
  }
}
