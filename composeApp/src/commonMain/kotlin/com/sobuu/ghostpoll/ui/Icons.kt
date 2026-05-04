package com.sobuu.ghostpoll.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

val IconSettings: ImageVector by lazy {
    buildIcon(
        name = "Settings",
        pathData = "M19.14,12.94c0.04-0.3,0.06-0.61,0.06-0.94c0-0.32-0.02-0.64-0.07-0.94" +
                "l2.03-1.58c0.18-0.14,0.23-0.41,0.12-0.61l-1.92-3.32c-0.12-0.22-0.37-0.29-0.59-0.22" +
                "l-2.39,0.96c-0.5-0.38-1.03-0.7-1.62-0.94L14.4,2.81c-0.04-0.24-0.24-0.41-0.48-0.41" +
                "h-3.84c-0.24,0-0.43,0.17-0.47,0.41L9.25,5.35C8.66,5.59,8.12,5.92,7.63,6.29" +
                "L5.24,5.33c-0.22-0.08-0.47,0-0.59,0.22L2.74,8.87C2.62,9.08,2.66,9.34,2.86,9.48" +
                "l2.03,1.58C4.84,11.36,4.8,11.69,4.8,12s0.02,0.64,0.07,0.94l-2.03,1.58" +
                "c-0.18,0.14-0.23,0.41-0.12,0.61l1.92,3.32c0.12,0.22,0.37,0.29,0.59,0.22" +
                "l2.39-0.96c0.5,0.38,1.03,0.7,1.62,0.94l0.36,2.54c0.05,0.24,0.24,0.41,0.48,0.41" +
                "h3.84c0.24,0,0.44-0.17,0.47-0.41l0.36-2.54c0.59-0.24,1.13-0.56,1.62-0.94" +
                "l2.39,0.96c0.22,0.08,0.47,0,0.59-0.22l1.92-3.32c0.12-0.22,0.07-0.47-0.12-0.61" +
                "L19.14,12.94z" +
                "M12,15.6c-1.98,0-3.6-1.62-3.6-3.6s1.62-3.6,3.6-3.6s3.6,1.62,3.6,3.6S13.98,15.6,12,15.6z"
    )
}

val IconArrowBack: ImageVector by lazy {
    buildIcon(
        name = "ArrowBack",
        pathData = "M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"
    )
}

val IconArrowForward: ImageVector by lazy {
    buildIcon(
        name = "ArrowForward",
        pathData = "M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8-8-8-8z"
    )
}

val IconVisibility: ImageVector by lazy {
    buildIcon(
        name = "Visibility",
        pathData = "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5" +
                "c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5" +
                "-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z"
    )
}

val IconVisibilityOff: ImageVector by lazy {
    buildIcon(
        name = "VisibilityOff",
        pathData = "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92" +
                "c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7" +
                "l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46" +
                "C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84" +
                "l.42.42L19.73 22 21 20.73 3.27 3 2 4.27z" +
                "M7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3" +
                " .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5" +
                " 0-.79.2-1.53.53-2.2zm4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z"
    )
}

val IconArchive: ImageVector by lazy {
    buildIcon(
        name = "Archive",
        pathData = "M20.54 5.23l-1.39-1.68C18.88 3.21 18.47 3 18 3H6c-.47 0-.88.21-1.16.55" +
                "L3.46 5.23C3.17 5.57 3 6.02 3 6.5V19c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V6.5" +
                "c0-.48-.17-.93-.46-1.27zM12 17.5L6.5 12H10v-2h4v2h3.5L12 17.5" +
                "zM5.12 5l.81-1h12l.94 1H5.12z"
    )
}

val IconPeople: ImageVector by lazy {
    buildIcon(
        name = "People",
        pathData = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3z" +
                "m-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3z" +
                "m0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5z" +
                "m8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"
    )
}

val IconClose: ImageVector by lazy {
    buildIcon(
        name = "Close",
        pathData = "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41" +
                " 17.59 19 19 17.59 13.41 12z"
    )
}

val IconDashboard: ImageVector by lazy {
    buildIcon(
        name = "Dashboard",
        pathData = "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"
    )
}

val IconUsers: ImageVector by lazy {
    buildIcon(
        name = "Users",
        pathData = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3z" +
                "m-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3z" +
                "m0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5z"
    )
}

val IconLogout: ImageVector by lazy {
    buildIcon(
        name = "Logout",
        pathData = "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"
    )
}

val IconMenu: ImageVector by lazy {
    buildIcon(
        name = "Menu",
        pathData = "M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z"
    )
}

val IconPoll: ImageVector by lazy {
    buildIcon(
        name = "Poll",
        pathData = "M19 3H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zM9 17H7v-7h2v7zm4 0h-2V7h2v10zm4 0h-2v-4h2v4z"
    )
}

val IconAdd: ImageVector by lazy {
    buildIcon(
        name = "Add",
        pathData = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"
    )
}

val IconGlobe: ImageVector by lazy {
    buildIcon(
        name = "Globe",
        pathData = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 17.93c-3.95-.49-7-3.85-7-7.93 0-.62.08-1.21.21-1.79L9 15v1c0 1.1.9 2 2 2v1.93zm6.9-2.54c-.26-.81-1-1.39-1.9-1.39h-1v-3c0-.55-.45-1-1-1H8v-2h2c.55 0 1-.45 1-1V7h2c1.1 0 2-.9 2-2v-.41c2.93 1.19 5 4.06 5 7.41 0 2.08-.8 3.97-2.1 5.39z"
    )
}

val IconEye: ImageVector by lazy {
    buildIcon(
        name = "Eye",
        pathData = "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z"
    )
}

val IconTrash: ImageVector by lazy {
    buildIcon(
        name = "Trash",
        pathData = "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"
    )
}

private fun buildIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

/**
 * GhostPoll favicon recreated as an ImageVector.
 *
 * Colors from the original SVG:
 * - Background: #0E1F2F (dark navy)
 * - Solid bars: #247BA0 (cerulean)
 * - Ghost bar stroke: #F6F8FF (ghost white)
 */
val FaviconIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Favicon",
        defaultWidth = 32.dp,
        defaultHeight = 32.dp,
        viewportWidth = 32f,
        viewportHeight = 32f
    )
        // Background rounded rect (rx=6)
        .addPath(
            pathData = PathParser().parsePathString(
                "M6,0 L26,0 C29.31,0 32,2.69 32,6 L32,26 C32,29.31 29.31,32 26,32 L6,32 C2.69,32 0,29.31 0,26 L0,6 C0,2.69 2.69,0 6,0 Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFF0E1F2F))
        )
        // Solid bar 1 (x=4, y=5, w=18, h=6, rx=2)
        .addPath(
            pathData = PathParser().parsePathString(
                "M6,5 L20,5 C21.1,5 22,5.9 22,7 L22,9 C22,10.1 21.1,11 20,11 L6,11 C4.9,11 4,10.1 4,9 L4,7 C4,5.9 4.9,5 6,5 Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFF247BA0))
        )
        // Ghost bar (x=4, y=13, w=24, h=6, rx=2) — solid stroke approximation
        .addPath(
            pathData = PathParser().parsePathString(
                "M6,13 L26,13 C27.1,13 28,13.9 28,15 L28,17 C28,18.1 27.1,19 26,19 L6,19 C4.9,19 4,18.1 4,17 L4,15 C4,13.9 4.9,13 6,13 Z"
            ).toNodes(),
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color(0xFFF6F8FF)),
            strokeLineWidth = 1.5f
        )
        // Solid bar 2 (x=4, y=21, w=12, h=6, rx=2)
        .addPath(
            pathData = PathParser().parsePathString(
                "M6,21 L14,21 C15.1,21 16,21.9 16,23 L16,25 C16,26.1 15.1,27 14,27 L6,27 C4.9,27 4,26.1 4,25 L4,23 C4,21.9 4.9,21 6,21 Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFF247BA0))
        )
        .build()
}
