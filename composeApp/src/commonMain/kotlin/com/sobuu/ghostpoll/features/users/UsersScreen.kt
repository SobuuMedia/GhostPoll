package com.sobuu.ghostpoll.features.users

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.UserInfo
import com.sobuu.ghostpoll.ui.AppCard
import com.sobuu.ghostpoll.ui.AppHeader
import com.sobuu.ghostpoll.ui.IconAdd
import com.sobuu.ghostpoll.ui.IconTrash
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.cancel
import ghostpoll.composeapp.generated.resources.cd_delete_user
import ghostpoll.composeapp.generated.resources.create
import ghostpoll.composeapp.generated.resources.delete
import ghostpoll.composeapp.generated.resources.delete_user_confirm
import ghostpoll.composeapp.generated.resources.delete_user_title
import ghostpoll.composeapp.generated.resources.email_header
import ghostpoll.composeapp.generated.resources.error_failed_create_user
import ghostpoll.composeapp.generated.resources.error_failed_delete_user
import ghostpoll.composeapp.generated.resources.error_failed_load_users
import ghostpoll.composeapp.generated.resources.error_generic
import ghostpoll.composeapp.generated.resources.invite_user
import ghostpoll.composeapp.generated.resources.invite_user_dialog_title
import ghostpoll.composeapp.generated.resources.name_header
import ghostpoll.composeapp.generated.resources.password
import ghostpoll.composeapp.generated.resources.retry
import ghostpoll.composeapp.generated.resources.role
import ghostpoll.composeapp.generated.resources.role_header
import ghostpoll.composeapp.generated.resources.status_header
import ghostpoll.composeapp.generated.resources.username
import ghostpoll.composeapp.generated.resources.users_members_count
import ghostpoll.composeapp.generated.resources.users_title
import org.jetbrains.compose.resources.stringResource

private val ROLE_COLORS = mapOf(
    "admin" to (Color(0xFF247BA0) to Color(0xFF1A5A7A)),
    "editor" to (Color(0xFFF59E0B) to Color(0xFFB45309)),
    "viewer" to (Color(0xFF60A5FA) to Color(0xFF1D4ED8))
)

private val STATUS_COLORS = mapOf(
    "active" to (Color(0xFFDCFCE7) to Color(0xFF15803D)),
    "inactive" to (Color(0xFFF3F4F6) to Color(0xFF6B7280))
)

@Composable
fun UsersScreen(
    viewModel: UsersViewModel,
    isWide: Boolean,
    onMenuClick: () -> Unit,
    onBack: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf<String?>(null) }
    var newUsername by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf("viewer") }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppHeader(
            title = stringResource(Res.string.users_title),
            subtitle = stringResource(Res.string.users_members_count, viewModel.users.size),
            onMenuClick = onMenuClick.takeIf { !isWide }
        ) {
            Button(
                onClick = {
                    newUsername = ""
                    newPassword = ""
                    newRole = "viewer"
                    showCreateDialog = true
                },
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(IconAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    stringResource(Res.string.invite_user),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        when {
            viewModel.isLoading && viewModel.users.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            viewModel.error != null && viewModel.users.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (val e = viewModel.error) {
                                is UsersError.Load -> e.message
                                    ?: stringResource(Res.string.error_failed_load_users)

                                else -> stringResource(Res.string.error_generic)
                            },
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = { viewModel.loadUsers() }) { Text(stringResource(Res.string.retry)) }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (viewModel.error != null) {
                        AppCard {
                            Text(
                                text = when (val e = viewModel.error) {
                                    is UsersError.Load -> e.message
                                        ?: stringResource(Res.string.error_failed_load_users)

                                    is UsersError.Create -> e.message
                                        ?: stringResource(Res.string.error_failed_create_user)

                                    is UsersError.Delete -> e.message
                                        ?: stringResource(Res.string.error_failed_delete_user)

                                    null -> ""
                                },
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    AppCard {
                        // Table header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TableHeaderCell(
                                stringResource(Res.string.name_header),
                                Modifier.weight(2.2f)
                            )
                            TableHeaderCell(
                                stringResource(Res.string.email_header),
                                Modifier.weight(2f)
                            )
                            TableHeaderCell(
                                stringResource(Res.string.role_header),
                                Modifier.weight(1f)
                            )
                            TableHeaderCell(
                                stringResource(Res.string.status_header),
                                Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(40.dp))
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.1f
                            )
                        )

                        viewModel.users.forEach { user ->
                            UserTableRow(user = user)
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.08f
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Create user dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(Res.string.invite_user_dialog_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newUsername,
                        onValueChange = { newUsername = it },
                        label = { Text(stringResource(Res.string.username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(stringResource(Res.string.password)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedTextField(
                            value = newRole.replaceFirstChar { it.uppercase() },
                            onValueChange = {},
                            label = { Text(stringResource(Res.string.role)) },
                            readOnly = true,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { roleMenuExpanded = true }
                                .pointerHoverIcon(PointerIcon.Hand),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onBackground,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onBackground.copy(
                                    alpha = 0.6f
                                )
                            ),
                            enabled = false
                        )
                        DropdownMenu(
                            expanded = roleMenuExpanded,
                            onDismissRequest = { roleMenuExpanded = false }
                        ) {
                            listOf("admin", "editor", "viewer").forEach { role ->
                                DropdownMenuItem(
                                    text = { Text(role.replaceFirstChar { it.uppercase() }) },
                                    onClick = {
                                        newRole = role
                                        roleMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newUsername.isNotBlank() && newPassword.isNotBlank()) {
                            viewModel.createUser(newUsername.trim(), newPassword, newRole)
                            showCreateDialog = false
                        }
                    },
                    enabled = newUsername.isNotBlank() && newPassword.length >= 4
                ) { Text(stringResource(Res.string.create)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                }) { Text(stringResource(Res.string.cancel)) }
            }
        )
    }

    // Delete confirmation
    deleteConfirm?.let { username ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text(stringResource(Res.string.delete_user_title)) },
            text = { Text(stringResource(Res.string.delete_user_confirm, username)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteUser(username)
                        deleteConfirm = null
                    }
                ) {
                    Text(
                        stringResource(Res.string.delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    deleteConfirm = null
                }) { Text(stringResource(Res.string.cancel)) }
            }
        )
    }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun UserTableRow(user: UserInfo) {
    val (roleBg, roleText) = ROLE_COLORS[user.role] ?: (Color.Gray to Color.DarkGray)
    val (statusBg, statusText) = STATUS_COLORS[user.role] ?: (Color.Gray to Color.DarkGray)
    val avatarColor = Color(
        (user.username.hashCode() * 123).mod(200) + 50,
        (user.username.hashCode() * 456).mod(200) + 50,
        (user.username.hashCode() * 789).mod(200) + 50
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Name + avatar
        Row(
            modifier = Modifier.weight(2.2f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(avatarColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.username.take(2).uppercase(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Column {
                Text(
                    text = user.username.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground
                )

            }
        }

        // Email
        Text(
            text = "${user.username.lowercase()}@sobuu.com",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(2f).padding(horizontal = 8.dp)
        )

        // Role badge
        Box(
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(roleBg.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = user.role.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = roleText
                )
            }
        }

        // Status badge
        Box(
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(statusBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = user.role.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = statusText
                )
            }
        }

        // Delete
        IconButton(
            onClick = { /* delete logic handled by parent */ },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = IconTrash,
                contentDescription = stringResource(Res.string.cd_delete_user),
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
