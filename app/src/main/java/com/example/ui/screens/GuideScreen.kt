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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GuideStep
import com.example.model.RootMethod
import com.example.ui.RootUiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun GuideScreen(
  uiState: RootUiState,
  onSelectMethod: (RootMethod) -> Unit,
  onToggleStep: (RootMethod, Int) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme
  val clipboard = LocalClipboardManager.current
  val copiedLabel = stringResource(R.string.guide_copied)

  val steps = uiState.guideSteps
  val completedCount =
    steps.count { uiState.completedGuideSteps.contains("${uiState.selectedGuideMethod.name}_${it.stepNumber}") }
  val progress = if (steps.isEmpty()) 0f else completedCount.toFloat() / steps.size.toFloat()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.guide_title),
          style = MaterialTheme.typography.headlineSmall,
          color = cs.onBackground,
        )

        // Device-tailored profile banner
        val t = uiState.telemetry
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          color = cs.surfaceContainer,
          border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = null,
                tint = cs.secondary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.guide_device_profile),
                style = MaterialTheme.typography.titleSmall,
                color = cs.secondary,
              )
            }
            Text(
              text = "${t.manufacturer} ${t.model} (${t.deviceCodename})",
              style = MaterialTheme.typography.titleMedium,
              color = cs.onSurface,
            )
            Text(
              text =
                "Android ${t.androidRelease} (SDK ${t.sdkInt}) • ${t.primaryAbi} • Slot: ${t.slotSuffix}",
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
              color = cs.onSurfaceVariant,
            )
            val targetImg = if (t.requiresInitBoot) "init_boot.img (Android 13+)" else "boot.img (Android 12 หรือต่ำกว่า)"
            StatusPill(
              text = "พาร์ติชันเป้าหมาย: $targetImg",
              containerColor = cs.primaryContainer,
              contentColor = cs.primary,
            )
          }
        }

        // Method selector
        Text(
          text = "เลือกวิธีรูทที่เหมาะกับอุปกรณ์",
          style = MaterialTheme.typography.titleSmall,
          color = cs.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          RootMethod.entries.forEach { method ->
            val selected = uiState.selectedGuideMethod == method
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(MaterialTheme.shapes.medium)
                  .clickable { onSelectMethod(method) }
                  .testTag("guide_method_${method.name}"),
              shape = MaterialTheme.shapes.medium,
              color = if (selected) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainer,
              border = BorderStroke(1.5.dp, if (selected) cs.primary else cs.outlineVariant),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = method.displayName,
                      style = MaterialTheme.typography.titleMedium,
                      color = if (selected) cs.primary else cs.onSurface,
                    )
                    StatusPill(
                      text = method.badge,
                      containerColor = if (selected) cs.primary.copy(alpha = 0.2f) else cs.surfaceContainerHigh,
                      contentColor = if (selected) cs.primary else cs.onSurfaceVariant,
                    )
                  }
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = method.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                  )
                }
                if (selected) {
                  Box(
                    modifier =
                      Modifier.size(26.dp).clip(CircleShape).background(cs.primary),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = cs.onPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // Progress tracker
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "ความคืบหน้าขั้นตอน (${uiState.selectedGuideMethod.displayName})",
            style = MaterialTheme.typography.labelLarge,
            color = cs.onSurface,
          )
          Text(
            text = "$completedCount / ${steps.size} ขั้นตอน",
            style = MaterialTheme.typography.labelSmall,
            color = cs.primary,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
          color = cs.primary,
          trackColor = cs.surfaceContainerHigh,
        )
      }
    }

    items(items = steps, key = { "${uiState.selectedGuideMethod.name}_${it.stepNumber}" }) { step ->
      val isDone =
        uiState.completedGuideSteps.contains("${uiState.selectedGuideMethod.name}_${step.stepNumber}")
      Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
        GuideStepCard(
          step = step,
          isCompleted = isDone,
          onToggle = { onToggleStep(uiState.selectedGuideMethod, step.stepNumber) },
          onCopyCommand = { cmd ->
            clipboard.setText(AnnotatedString(cmd))
            onShowMessage(copiedLabel)
          },
        )
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun GuideStepCard(
  step: GuideStep,
  isCompleted: Boolean,
  onToggle: () -> Unit,
  onCopyCommand: (String) -> Unit,
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = cs.surfaceContainer,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (isCompleted) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant,
      ),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(if (isCompleted) cs.primary else cs.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = step.stepNumber.toString(),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (isCompleted) cs.onPrimary else cs.secondary,
          )
        }
        Text(
          text = step.title,
          style = MaterialTheme.typography.titleMedium,
          color = cs.onSurface,
          modifier = Modifier.weight(1f),
        )
        Checkbox(
          checked = isCompleted,
          onCheckedChange = { onToggle() },
          colors = CheckboxDefaults.colors(checkedColor = cs.primary, checkmarkColor = cs.onPrimary),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("guide_step_check_${step.stepNumber}"),
        )
      }

      Text(
        text = step.description,
        style = MaterialTheme.typography.bodyMedium,
        color = cs.onSurfaceVariant,
      )

      step.command?.let { cmd ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.small,
          color = Color(0xFF070A0F),
          border = BorderStroke(1.dp, cs.outline),
        ) {
          Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = cmd,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
              color = Color(0xFF79FFD0),
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { onCopyCommand(cmd) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.guide_copy_cmd),
                tint = cs.secondary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      step.warning?.let { warn ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.small,
          color = cs.tertiaryContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, cs.tertiary.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = cs.tertiary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = warn,
              style = MaterialTheme.typography.bodySmall,
              color = cs.onTertiaryContainer,
            )
          }
        }
      }
    }
  }
}
