package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AuditLogEntry
import com.example.data.CountryLocale
import com.example.data.DeviceSession
import com.example.reliability.PoolMetrics
import com.example.reliability.WorkspaceEvent
import com.example.security.SignedLinkVerification
import com.example.security.UrlCheckResult
import com.example.ui.components.TooltipIconButton
import com.example.ui.viewmodel.UiState
import java.util.Date

@Composable
fun SecurityCenterScreen(
    currentSessionId: String,
    countryLocale: CountryLocale,
    poolMetrics: PoolMetrics,
    recentEvents: List<WorkspaceEvent>,
    sessionsState: UiState<List<DeviceSession>>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    auditChainValid: Boolean,
    isAdmin: Boolean,
    adminCheckDone: Boolean,
    projectsCount: Int,
    onBack: () -> Unit,
    onArchiveStale: () -> Unit,
    onRevokeSession: (DeviceSession) -> Unit,
    onRefreshAdmin: () -> Unit,
    onCheckUrl: (String) -> UrlCheckResult,
    onVerifySignedUrl: (String) -> SignedLinkVerification,
) {
    BackHandler(onBack = onBack)

    var urlInput by remember { mutableStateOf("") }
    var urlStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TooltipIconButton(
                    tooltip = "Back to Profile",
                    onClick = onBack,
                    modifier = Modifier.testTag("security_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Profile")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Security Center", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Devices, encryption & activity log",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Protected",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(end = 16.dp).size(26.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Active Safeguards summary
            item {
                SecurityCard(title = "App Safeguards", icon = Icons.Rounded.Lock) {
                    val checks = listOf(
                        "Private room notes are encrypted before saving",
                        "Sign-in errors use one uniform message",
                        "Outbound links only allow approved HTTPS sites",
                        "Shared room links are signed and expire after 60 min",
                        "Cleartext traffic and unencrypted backups are disabled",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        checks.forEach { text ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(top = 2.dp).size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Note: Edge firewalling, traffic-flood protection, mutual TLS, multi-region hosting, and service discovery run on cloud server infrastructure outside the Android app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Reliability pools, cache stampede guard, auto-archive & live stream
            item {
                SecurityCard(title = "Reliability & Live Stream", icon = Icons.Rounded.History) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Jobs completed: ${poolMetrics.completedJobs} • Coalesced reads: ${poolMetrics.coalescedCacheHits}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Isolated pools — High: ${poolMetrics.highRunning} active • Normal: ${poolMetrics.normalRunning} • Low: ${poolMetrics.lowRunning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onArchiveStale,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("run_auto_archive_button"),
                        ) {
                            Text("Archive Inactive (>90 Days)")
                        }
                        if (recentEvents.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Recent Live Events", style = MaterialTheme.typography.labelLarge)
                            recentEvents.take(5).forEach { ev ->
                                Text(
                                    text = "${ev.category}: ${ev.message} • ${countryLocale.formatDateTime(Date(ev.timestampMs))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Active logged-in devices
            item {
                SecurityCard(title = "Logged-in Devices", icon = Icons.Rounded.Devices) {
                    when (sessionsState) {
                        is UiState.Loading -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        is UiState.Error -> Text(
                            text = sessionsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        is UiState.Success -> {
                            val sessions = sessionsState.data
                            if (sessions.isEmpty()) {
                                Text("No devices recorded yet.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    sessions.forEach { session ->
                                        val isCurrent = session.id == currentSessionId
                                        val seenLabel = session.lastSeenAt?.toDate()?.let { countryLocale.formatDateTime(it) } ?: "Just now"
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = session.deviceName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                        )
                                                        if (isCurrent) {
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Surface(
                                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                                shape = RoundedCornerShape(50.dp),
                                                            ) {
                                                                Text(
                                                                    text = "This device",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "${session.platform} • ${if (session.active) "Active" else "Revoked"} • $seenLabel",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (!isCurrent && session.active) {
                                                    TooltipIconButton(
                                                        tooltip = "Sign out device",
                                                        onClick = { onRevokeSession(session) },
                                                        modifier = Modifier.testTag("revoke_session_${session.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PhonelinkErase,
                                                            contentDescription = "Revoke ${session.deviceName}",
                                                            tint = MaterialTheme.colorScheme.error,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Safe link & signed link verifier
            item {
                SecurityCard(title = "Safe Link Check", icon = Icons.Rounded.Link) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Test any external reference link or RoomCraft signed share link before opening.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                urlStatus = null
                            },
                            label = { Text("Paste link (https://...)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("safe_link_input"),
                        )
                        Button(
                            onClick = {
                                val trimmed = urlInput.trim()
                                urlStatus = if (trimmed.contains("share.roomcraft.app/plan")) {
                                    val check = onVerifySignedUrl(trimmed)
                                    check.valid to check.reason
                                } else {
                                    when (val res = onCheckUrl(trimmed)) {
                                        is UrlCheckResult.Allowed -> true to "Approved secure link (${res.host})"
                                        is UrlCheckResult.Blocked -> false to res.reason
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("verify_link_button"),
                        ) {
                            Text("Check Link Safety")
                        }
                        urlStatus?.let { (ok, msg) ->
                            Surface(
                                color = if (ok) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Admin access gateway
            item {
                SecurityCard(title = "Admin Gateway", icon = Icons.Rounded.AdminPanelSettings) {
                    if (!adminCheckDone) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (isAdmin) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Verified Administrator Access Granted",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                            val activeDevices = (sessionsState as? UiState.Success)?.data?.count { it.active } ?: 0
                            Text(
                                text = "Managed layouts: $projectsCount • Active device sessions: $activeDevices • Activity chain: ${if (auditChainValid) "Intact" else "Review needed"}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Admin controls are locked. Only accounts assigned in the server-managed administrator directory can unlock this section.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onRefreshAdmin,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("recheck_admin_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Recheck Access")
                            }
                        }
                    }
                }
            }

            // Append-only hash-chained activity log
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Activity Log", style = MaterialTheme.typography.titleLarge)
                    }
                    Surface(
                        color = if (auditChainValid) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = if (auditChainValid) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (auditChainValid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (auditChainValid) "Integrity OK" else "Check Chain",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }

            when (auditLogsState) {
                is UiState.Loading -> item {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                is UiState.Error -> item {
                    Text(auditLogsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (auditLogsState.data.isEmpty()) {
                        item {
                            Text(
                                text = "Security events will appear here automatically and cannot be edited or deleted.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(auditLogsState.data.take(20), key = { it.id }) { entry ->
                            val timeStr = entry.createdAt?.toDate()?.let { countryLocale.formatDateTime(it) } ?: "Now"
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.eventEnum.label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = entry.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "#${entry.seq} • ${entry.entryHash.take(10)}… • $timeStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SecurityCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
