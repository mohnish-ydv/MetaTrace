package com.mohnish.metatrace.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Void = Color(0xFF050709)
val VoidSoft = Color(0xFF090D10)
val Panel = Color(0xFF0D1316)
val PanelRaised = Color(0xFF111B1D)
val Line = Color(0xFF203035)
val Acid = Color(0xFF78FFB7)
val Cyan = Color(0xFF4DEBFF)
val Amber = Color(0xFFFFC857)
val Danger = Color(0xFFFF5D6C)
val TextMain = Color(0xFFE7FFF1)
val TextDim = Color(0xFF8CA49A)

private val CyberColors = darkColorScheme(
    primary = Acid,
    onPrimary = Void,
    secondary = Cyan,
    onSecondary = Void,
    tertiary = Amber,
    background = Void,
    onBackground = TextMain,
    surface = Panel,
    onSurface = TextMain,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = TextDim,
    error = Danger
)

@Composable
fun MetaTraceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberColors,
        content = content
    )
}
