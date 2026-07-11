package com.sobuu.ghostpoll.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.features.login.LoginState
import com.sobuu.ghostpoll.theme.SidebarBackground
import com.sobuu.ghostpoll.theme.SidebarSelected
import com.sobuu.ghostpoll.theme.TextOnSidebar
import com.sobuu.ghostpoll.theme.TextOnSidebarActive
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.app_name
import ghostpoll.composeapp.generated.resources.favicon
import ghostpoll.composeapp.generated.resources.logout
import ghostpoll.composeapp.generated.resources.nav_apps
import ghostpoll.composeapp.generated.resources.nav_archive
import ghostpoll.composeapp.generated.resources.nav_dashboard
import ghostpoll.composeapp.generated.resources.nav_settings
import ghostpoll.composeapp.generated.resources.nav_users
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private data class NavItem(
    val route: String,
    val labelRes: StringResource,
    val icon: ImageVector
)

private val navItems = listOf(
    NavItem("home", Res.string.nav_dashboard, IconDashboard),
    NavItem("users", Res.string.nav_users, IconUsers),
    NavItem("apps", Res.string.nav_apps, IconKey),
    NavItem("archive", Res.string.nav_archive, IconArchive),
    NavItem("settings", Res.string.nav_settings, IconSettings)
)

private fun filteredNavItems(role: String?): List<NavItem> {
    return navItems.filter { item ->
        item.route != "apps" || role == "admin"
    }
}

@Composable
fun AppSidebar(
    currentRoute: String,
    currentUser: LoginState,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(SidebarBackground)
            .padding(vertical = 24.dp, horizontal = 16.dp)
    ) {
        // ── Logo ─────────────────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 8.dp, bottom = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E1F2F)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.favicon),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Color.Unspecified
                )
            }
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White
            )
        }

        // ── Nav items ────────────────────────────────────────────────────────
        filteredNavItems(currentUser.role).forEach { item ->
            val isActive = currentRoute.contains(item.route)
            SidebarNavItem(
                icon = item.icon,
                label = stringResource(item.labelRes),
                isActive = isActive,
                onClick = { onNavigate(item.route) }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Spacer(modifier = Modifier.weight(1f))

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // ── Profile ──────────────────────────────────────────────────────────
        SidebarProfile(
            username = currentUser.username,
            role = currentUser.role ?: "",
            onLogout = onLogout
        )
    }
}

@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isActive) SidebarSelected else Color.Transparent
    val textColor = if (isActive) TextOnSidebarActive else TextOnSidebar
    val iconTint = if (isActive) TextOnSidebarActive else TextOnSidebar

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor
        )
    }
}

@Composable
private fun SidebarProfile(
    username: String,
    role: String,
    onLogout: () -> Unit
) {
    val initial = username.take(1).uppercase()
    val avatarColor = Color(0xFF247BA0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(12.dp),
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
                text = initial,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = username.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            if (role.isNotBlank()) {
                Text(
                    text = role.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextOnSidebar
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onLogout)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = IconLogout,
            contentDescription = null,
            tint = TextOnSidebar,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(Res.string.logout),
            style = MaterialTheme.typography.bodyMedium,
            color = TextOnSidebar
        )
    }
}
