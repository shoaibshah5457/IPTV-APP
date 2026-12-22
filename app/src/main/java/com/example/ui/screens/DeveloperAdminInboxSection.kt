package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.support.SupportTicket
import com.example.data.support.TicketStatus
import com.example.ui.SupportListUiState
import com.example.ui.components.ReceiverFocusableCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminInboxFilter(val label: String) {
    ALL("All"),
    OPEN("Open"),
    WITH_LINK("With Diagnostic Link"),
    RESOLVED("Resolved")
}

@Composable
fun DeveloperAdminInboxSection(
    ticketsState: SupportListUiState,
    onUpdateTicket: (ticketId: String, status: TicketStatus, adminNote: String) -> Unit,
    onDeleteTicket: (ticketId: String) -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    var filter by remember { mutableStateOf(AdminInboxFilter.ALL) }
    var query by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("developer_admin_inbox"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsGroupCard(
            title = "DEVELOPER TROUBLESHOOTING INBOX",
            subtitle = "Private to verified developer account (Shoaib Shah). Shows feedback and opt-in stream/M3U diagnostic reports submitted by users."
        ) {
            when (ticketsState) {
                is SupportListUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is SupportListUiState.Error -> {
                    Text(
                        text = ticketsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                is SupportListUiState.Success -> {
                    val all = ticketsState.tickets
                    val openCount = all.count { it.statusEnum() == TicketStatus.OPEN }
                    val resolvedCount = all.count { it.statusEnum() == TicketStatus.RESOLVED }
                    val withLinkCount = all.count { it.sharePlaylistDiagnostics && it.diagnosticLink.isNotBlank() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminStatPill("Total", "${all.size}", Modifier.weight(1f))
                        AdminStatPill("Open", "$openCount", Modifier.weight(1f))
                        AdminStatPill("With Link", "$withLinkCount", Modifier.weight(1f))
                        AdminStatPill("Resolved", "$resolvedCount", Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Filter by email, name, M3U link, or message…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_inbox_search")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminInboxFilter.entries.forEach { tab ->
                            val selected = filter == tab
                            ReceiverFocusableCard(
                                onClick = { filter = tab },
                                isSelected = selected,
                                shape = CircleShape,
                                minHeight = 48.dp,
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val q = query.trim().lowercase()
                    val visible = all.filter { t ->
                        val matchesTab = when (filter) {
                            AdminInboxFilter.ALL -> true
                            AdminInboxFilter.OPEN -> t.statusEnum() == TicketStatus.OPEN
                            AdminInboxFilter.RESOLVED -> t.statusEnum() == TicketStatus.RESOLVED
                            AdminInboxFilter.WITH_LINK -> t.sharePlaylistDiagnostics && t.diagnosticLink.isNotBlank()
                        }
                        val matchesQ = q.isEmpty() ||
                            t.displayName.lowercase().contains(q) ||
                            t.userEmail.lowercase().contains(q) ||
                            t.message.lowercase().contains(q) ||
                            t.diagnosticLink.lowercase().contains(q) ||
                            t.deviceSummary.lowercase().contains(q)
                        matchesTab && matchesQ
                    }

                    if (visible.isEmpty()) {
                        Text(
                            text = if (all.isEmpty()) {
                                "No feedback or troubleshooting reports submitted yet."
                            } else {
                                "No reports match your current filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            visible.forEach { ticket ->
                                AdminTicketCard(
                                    ticket = ticket,
                                    onCopyLink = { link ->
                                        clipboard.setText(AnnotatedString(link))
                                        onCopiedMessage("Diagnostic link copied to clipboard.")
                                    },
                                    onUpdate = { newStatus, note ->
                                        onUpdateTicket(ticket.id, newStatus, note)
                                    },
                                    onDelete = { onDeleteTicket(ticket.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AdminTicketCard(
    ticket: SupportTicket,
    onCopyLink: (String) -> Unit,
    onUpdate: (TicketStatus, String) -> Unit,
    onDelete: () -> Unit
) {
    var noteDraft by remember(ticket.id, ticket.adminNote) { mutableStateOf(ticket.adminNote) }
    val isResolved = ticket.statusEnum() == TicketStatus.RESOLVED
    val dateLabel = remember(ticket.createdAt) {
        val millis = ticket.createdAt?.toDate()?.time
        if (millis != null) {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(millis))
        } else {
            "Just now"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                if (isResolved) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ticket.displayName.ifBlank { ticket.userEmail.ifBlank { "App User" } },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        if (ticket.userEmail.isNotBlank()) append("${ticket.userEmail} • ")
                        append("${ticket.categoryEnum().label} • $dateLabel")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = ticket.statusEnum().label.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isResolved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        (if (isResolved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                            .copy(alpha = 0.16f)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Text(
            text = ticket.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (ticket.deviceSummary.isNotBlank()) {
            Text(
                text = "Device & Setup: ${ticket.deviceSummary} (v${ticket.appVersion})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (ticket.sharePlaylistDiagnostics && ticket.diagnosticLink.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = "Shared diagnostic link",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Opt-in Diagnostic Link (${ticket.playlistType.ifBlank { "URL" }})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ticket.diagnosticLink,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = { onCopyLink(ticket.diagnosticLink) }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy diagnostic link",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        OutlinedTextField(
            value = noteDraft,
            onValueChange = { if (it.length <= 500) noteDraft = it },
            label = { Text("Developer reply / troubleshooting note") },
            placeholder = { Text("Write a reply visible to this user…") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isResolved) {
                Button(
                    onClick = { onUpdate(TicketStatus.RESOLVED, noteDraft) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save & Resolve")
                }
            } else {
                FilledTonalButton(
                    onClick = { onUpdate(TicketStatus.OPEN, noteDraft) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reopen")
                }
            }

            OutlinedButton(
                onClick = { onUpdate(ticket.statusEnum(), noteDraft) },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Save Note")
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete ticket",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
