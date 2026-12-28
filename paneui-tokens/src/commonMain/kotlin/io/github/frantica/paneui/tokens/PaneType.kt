package io.github.frantica.paneui.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Text roles. The default face is the platform's own, so apps feel native until a theme decides otherwise. */
/**
 * Built by [paneType]. The constructor and `copy` are internal, so adding a role in a later
 * release never breaks an app.
 */
@Immutable
@ConsistentCopyVisibility
public data class PaneType internal constructor(
    val largeTitle: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    /** The label of the main action on a screen. */
    val largeLabel: TextStyle,
    /** Labels on compact controls and under icons. */
    val smallLabel: TextStyle,
    val caption: TextStyle,
)

/** Pairs a [display] face for titles with a [text] face for everything else. */
public fun paneType(
    display: FontFamily = FontFamily.Default,
    text: FontFamily = FontFamily.Default,
): PaneType = PaneType(
    largeTitle = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.015).em),
    title = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.01).em),
    headline = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    body = TextStyle(fontFamily = text, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    label = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    largeLabel = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.01).em),
    smallLabel = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    caption = TextStyle(fontFamily = text, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
)
