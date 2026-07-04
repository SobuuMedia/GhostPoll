package com.sobuu.ghostpoll.features.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.copyToClipboard
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import com.sobuu.ghostpoll.ui.IconAdd
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.apps_assign
import ghostpoll.composeapp.generated.resources.apps_assign_create_label
import ghostpoll.composeapp.generated.resources.apps_assign_dialog_submit
import ghostpoll.composeapp.generated.resources.apps_assign_dialog_title
import ghostpoll.composeapp.generated.resources.apps_assigned_none
import ghostpoll.composeapp.generated.resources.apps_assigned_users
import ghostpoll.composeapp.generated.resources.apps_copy
import ghostpoll.composeapp.generated.resources.apps_create
import ghostpoll.composeapp.generated.resources.apps_create_dialog_name
import ghostpoll.composeapp.generated.resources.apps_create_dialog_name_hint
import ghostpoll.composeapp.generated.resources.apps_create_dialog_submit
import ghostpoll.composeapp.generated.resources.apps_create_dialog_title
import ghostpoll.composeapp.generated.resources.apps_create_success
import ghostpoll.composeapp.generated.resources.apps_empty_subtitle
import ghostpoll.composeapp.generated.resources.apps_empty_title
import ghostpoll.composeapp.generated.resources.apps_error_create_duplicate
import ghostpoll.composeapp.generated.resources.apps_error_create_invalid
import ghostpoll.composeapp.generated.resources.apps_error_load
import ghostpoll.composeapp.generated.resources.apps_key_copied
import ghostpoll.composeapp.generated.resources.apps_row_created_by
import ghostpoll.composeapp.generated.resources.apps_row_delete
import ghostpoll.composeapp.generated.resources.apps_row_delete_confirm
import ghostpoll.composeapp.generated.resources.apps_row_rotate
import ghostpoll.composeapp.generated.resources.apps_row_rotate_confirm
import ghostpoll.composeapp.generated.resources.apps_subtitle
import ghostpoll.composeapp.generated.resources.apps_title
import ghostpoll.composeapp.generated.resources.cancel
import ghostpoll.composeapp.generated.resources.delete
import ghostpoll.composeapp.generated.resources.loading
import ghostpoll.composeapp.generated.resources.month_1
import ghostpoll.composeapp.generated.resources.month_10
import ghostpoll.composeapp.generated.resources.month_11
import ghostpoll.composeapp.generated.resources.month_12
import ghostpoll.composeapp.generated.resources.month_2
import ghostpoll.composeapp.generated.resources.month_3
import ghostpoll.composeapp.generated.resources.month_4
import ghostpoll.composeapp.generated.resources.month_5
import ghostpoll.composeapp.generated.resources.month_6
import ghostpoll.composeapp.generated.resources.month_7
import ghostpoll.composeapp.generated.resources.month_8
import ghostpoll.composeapp.generated.resources.month_9
import ghostpoll.composeapp.generated.resources.rotate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
fun AppsScreen(
    viewModel: AppsViewModel,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showRotateDialog by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showAssignDialog by remember { mutableStateOf<String?>(null) }
    var appNameInput by remember { mutableStateOf("") }
    var selectedAssignees by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) {
        viewModel.loadApps()
        viewModel.loadUsers()
    }

    LaunchedEffect(viewModel.createdAppKey) {
        if (viewModel.createdAppKey != null) {
            showSuccessDialog = true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                title = stringResource(Res.string.apps_title),
                subtitle = stringResource(Res.string.apps_subtitle)
            )

            when {
                viewModel.isLoading && viewModel.apps.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                viewModel.error == AppsError.Load -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.apps_error_load),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                viewModel.apps.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(Res.string.apps_empty_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(Res.string.apps_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(viewModel.apps, key = { it.id }) { app ->
                            AppCard {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            if (app.createdBy != null) {
                                                val date = formatDate(app.createdAt)
                                                Text(
                                                    text = stringResource(
                                                        Res.string.apps_row_created_by,
                                                        app.createdBy,
                                                        date
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(
                                                        alpha = 0.5f
                                                    )
                                                )
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = app.maskedKey,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontFamily = FontFamily.Monospace
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        viewModel.copyFullKey(app.id)
                                                    }
                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (viewModel.copyingAppId == app.id)
                                                        stringResource(Res.string.loading)
                                                    else if (viewModel.copiedAppId == app.id)
                                                        stringResource(Res.string.apps_key_copied)
                                                    else
                                                        stringResource(Res.string.apps_copy),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable { showRotateDialog = app.id }
                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.apps_row_rotate),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable { showDeleteDialog = app.id }
                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.apps_row_delete),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }

                                if (viewModel.availableUsers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (app.assignedTo.isEmpty())
                                                stringResource(Res.string.apps_assigned_none)
                                            else
                                                stringResource(
                                                    Res.string.apps_assigned_users,
                                                    app.assignedTo.joinToString(", ")
                                                ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable { showAssignDialog = app.id }
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.apps_assign),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .pointerHoverIcon(PointerIcon.Hand),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = IconAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.apps_create),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }

    if (showCreateDialog) {
        val isDuplicate = viewModel.error == AppsError.DuplicateName
        val isInvalid = viewModel.error == AppsError.InvalidName

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                appNameInput = ""
                selectedAssignees = emptySet()
                viewModel.clearError()
            },
            title = {
                Text(
                    text = stringResource(Res.string.apps_create_dialog_title),
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = appNameInput,
                        onValueChange = {
                            appNameInput = it
                            viewModel.clearError()
                        },
                        label = { Text(stringResource(Res.string.apps_create_dialog_name)) },
                        placeholder = { Text(stringResource(Res.string.apps_create_dialog_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isDuplicate) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.apps_error_create_duplicate),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (isInvalid) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.apps_error_create_invalid),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (viewModel.availableUsers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(Res.string.apps_assign_create_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        viewModel.availableUsers.forEach { user ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        selectedAssignees =
                                            if (user.username in selectedAssignees) {
                                                selectedAssignees - user.username
                                            } else {
                                                selectedAssignees + user.username
                                            }
                                    }
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (user.username in selectedAssignees) "☑" else "☐",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = "${user.username} (${user.role})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createApp(appNameInput, selectedAssignees.toList())
                        if (viewModel.error == null) {
                            showCreateDialog = false
                            appNameInput = ""
                            selectedAssignees = emptySet()
                        }
                    },
                    enabled = appNameInput.isNotBlank() && !viewModel.isLoading,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    if (viewModel.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(Res.string.apps_create_dialog_submit))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        appNameInput = ""
                        selectedAssignees = emptySet()
                        viewModel.clearError()
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    showRotateDialog?.let { appId ->
        val app = viewModel.apps.find { it.id == appId }
        AlertDialog(
            onDismissRequest = { showRotateDialog = null },
            title = {
                Text(
                    text = stringResource(Res.string.apps_row_rotate),
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.apps_row_rotate_confirm),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rotateKey(appId)
                        showRotateDialog = null
                    },
                    enabled = !viewModel.isLoading,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    if (viewModel.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(Res.string.rotate))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRotateDialog = null },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    showDeleteDialog?.let { appId ->
        val app = viewModel.apps.find { it.id == appId }
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = {
                Text(
                    text = stringResource(Res.string.apps_row_delete),
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.apps_row_delete_confirm),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteApp(appId)
                        showDeleteDialog = null
                    },
                    enabled = !viewModel.isLoading,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    if (viewModel.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(Res.string.delete))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = null },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    showAssignDialog?.let { appId ->
        val app = viewModel.apps.find { it.id == appId }
        AlertDialog(
            onDismissRequest = { showAssignDialog = null },
            title = {
                Text(
                    text = stringResource(Res.string.apps_assign_dialog_title, app?.name ?: ""),
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column {
                    viewModel.availableUsers.forEach { user ->
                        val isAssigned = app?.assignedTo?.contains(user.username) == true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    if (isAssigned) {
                                        viewModel.unassignUser(appId, user.username)
                                    } else {
                                        viewModel.assignUser(appId, user.username)
                                    }
                                }
                                .pointerHoverIcon(PointerIcon.Hand)
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isAssigned) "☑" else "☐",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = "${user.username} (${user.role})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAssignDialog = null },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(stringResource(Res.string.apps_assign_dialog_submit))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAssignDialog = null },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    if (showSuccessDialog && viewModel.createdAppKey != null) {
        val appKey = viewModel.createdAppKey!!
        var keyCopied by remember { mutableStateOf(false) }

        LaunchedEffect(keyCopied) {
            if (keyCopied) {
                kotlinx.coroutines.delay(2000)
                keyCopied = false
            }
        }

        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                viewModel.clearCreatedKey()
            },
            title = {
                Text(
                    text = stringResource(Res.string.apps_create),
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(Res.string.apps_create_success),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = appKey.apiKey,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        copyToClipboard(appKey.apiKey)
                        keyCopied = true
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(
                        if (keyCopied) stringResource(Res.string.apps_key_copied)
                        else stringResource(Res.string.apps_copy)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSuccessDialog = false
                        viewModel.clearCreatedKey()
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun formatDate(epochMs: Long): String {
    val instant = Instant.fromEpochMilliseconds(epochMs)
    val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
    return "${monthString(dateTime.month.ordinal)} ${dateTime.day}, ${dateTime.year}"
}

@Composable
private fun monthString(m: Int): String = stringResource(
    when (m) {
        1 -> Res.string.month_1
        2 -> Res.string.month_2
        3 -> Res.string.month_3
        4 -> Res.string.month_4
        5 -> Res.string.month_5
        6 -> Res.string.month_6
        7 -> Res.string.month_7
        8 -> Res.string.month_8
        9 -> Res.string.month_9
        10 -> Res.string.month_10
        11 -> Res.string.month_11
        else -> Res.string.month_12
    }
)