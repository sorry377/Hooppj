package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RootAuditLogEntity
import com.example.ui.LogFilter
import com.example.ui.RootUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(
  uiState: RootUiState,
  onFilterChange: (LogFilter) -> Unit,
  onClearLogs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cs = MaterialTheme.colorScheme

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
        Text(
          text = stringResource(R.string.logs_title),
          style = MaterialTheme.typography.headlineSmall,
          color = cs.onBackground,
          modifier = Modifier.weight(1f),
        )
        if (uiState.logs.isNotEmpty()) {
          OutlinedButton(
            onClick = onClearLogs,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_logs_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.logs_clear))
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(LogFilter.entries) { filter ->
          FilterChip(
            selected = uiState.logFilter == filter,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = cs.primaryContainer,
                selectedLabelColor = cs.primary,
              ),
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (uiState.filteredLogs.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Rounded.History,
          title = stringResource(R.string.logs_empty_title),
          description = stringResource(R.string.logs_empty_desc),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = uiState.filteredLogs, key = { it.id }) { log ->
            AuditLogCard(log = log)
          }
        }
      }
    }
  }
}

@Composable
private fun AuditLogCard(log: RootAuditLogEntity) {
  val cs = MaterialTheme.colorScheme
  val formattedTime =
    remember(log.timestamp) {
      SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
    }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = cs.surfaceContainer,
    border = BorderStroke(1.dp, cs.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = log.actionTitle,
          style = MaterialTheme.typography.titleSmall,
          color = cs.onSurface,
          modifier = Modifier.weight(1f),
        )
        StatusPill(
          text = if (log.success) "EXIT ${log.exitCode}" else "ERR ${log.exitCode}",
          containerColor = if (log.success) cs.primaryContainer else cs.errorContainer,
          contentColor = if (log.success) cs.primary else cs.error,
        )
      }

      Text(
        text = "$formattedTime • ${log.packageName}",
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
      )

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = Color(0xFF070A0F),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "$ ${log.command}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = cs.secondary,
          )
          Text(
            text = log.output,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = Color(0xFFD6E2F0),
          )
        }
      }
    }
  }
}
