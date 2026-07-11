package com.ghostpoll.sdk

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ghostpoll.sdk.GhostPollDefaults.darkColors
import com.ghostpoll.sdk.GhostPollDefaults.lightColors

/**
 * Colors used by the GhostPoll dialog.
 *
 * Obtain a pre-built set via [GhostPollDefaults.lightColors], [GhostPollDefaults.darkColors],
 * or the auto-detecting [GhostPollDefaults.colors] composable, then call [copy] to override
 * individual values:
 *
 * ```kotlin
 * GhostPollHost(
 *     colors = GhostPollDefaults.colors().copy(primaryColor = Color(0xFF00B4D8))
 * ) {
 *     App()
 * }
 * ```
 *
 * @param containerColor   Dialog surface background.
 * @param onContainerColor Text and icon color on top of [containerColor].
 * @param primaryColor     Submit button background and selected option indicator.
 * @param onPrimaryColor   Text color inside the submit button.
 */
data class GhostPollColors(
    val containerColor: Color,
    val onContainerColor: Color,
    val primaryColor: Color,
    val onPrimaryColor: Color,
)

/**
 * Default [GhostPollColors] presets.
 *
 * Uses Material 3 baseline values. Both presets guarantee readable contrast in their
 * respective modes regardless of the host application's theme.
 */
object GhostPollDefaults {

    /**
     * Light-mode defaults. Safe to use as a hard-coded baseline in contexts where you
     * know the system is in light mode, or as a starting point for [copy].
     */
    fun lightColors(
        containerColor: Color = Color(0xFFFFFBFE),
        onContainerColor: Color = Color(0xFF1C1B1F),
        primaryColor: Color = Color(0xFF6650A4),
        onPrimaryColor: Color = Color.White,
    ) = GhostPollColors(
        containerColor = containerColor,
        onContainerColor = onContainerColor,
        primaryColor = primaryColor,
        onPrimaryColor = onPrimaryColor,
    )

    /**
     * Dark-mode defaults. Safe to use as a hard-coded baseline in contexts where you
     * know the system is in dark mode, or as a starting point for [copy].
     */
    fun darkColors(
        containerColor: Color = Color(0xFF1C1B1F),
        onContainerColor: Color = Color(0xFFE6E1E5),
        primaryColor: Color = Color(0xFFD0BCFF),
        onPrimaryColor: Color = Color(0xFF381E72),
    ) = GhostPollColors(
        containerColor = containerColor,
        onContainerColor = onContainerColor,
        primaryColor = primaryColor,
        onPrimaryColor = onPrimaryColor,
    )

    /**
     * Auto-detecting composable preset. Reads [isSystemInDarkTheme] and returns
     * [darkColors] or [lightColors] accordingly.
     *
     * Use this as the default value for [GhostPollHost]'s `colors` parameter so the
     * dialog always matches the system theme without any extra configuration.
     */
    @Composable
    fun colors(isDark: Boolean = isSystemInDarkTheme()): GhostPollColors =
        if (isDark) darkColors() else lightColors()
}
