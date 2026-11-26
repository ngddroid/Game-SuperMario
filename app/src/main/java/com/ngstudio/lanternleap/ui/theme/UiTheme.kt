package com.ngstudio.lanternleap.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ngstudio.lanternleap.R

object Fonts {
    val display = FontFamily(Font(R.font.lilita_one))
    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    val body = FontFamily(
        Font(R.font.fredoka, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(450))),
        Font(R.font.fredoka, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.fredoka, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )
}

/** A complete app skin. Changing the theme recolours every screen, button and the home diorama. */
class UiTheme(
    val id: String,
    val bgTop: Color, val bgBottom: Color,
    val hillFar: Color, val hillNear: Color,
    val panel: Color, val panelDark: Color, val panelBorder: Color,
    val primary: Color, val primaryDark: Color,
    val accent: Color, val accentDark: Color,
    val danger: Color, val dangerDark: Color,
    val text: Color, val textDim: Color, val ink: Color,
    val dark: Boolean = false,
) {
    companion object {
        fun byId(id: String) = ThemeBook.byId(id)
    }
}

val LocalUi = staticCompositionLocalOf { ThemeBook.themes[0] }
val ui: UiTheme @Composable get() = LocalUi.current

/** Audio facade for UI code (wired to the synth engine in LanternApp). */
object AudioBus {
    @Volatile var sfx: ((String, Float) -> Unit)? = null
    @Volatile var music: ((String) -> Unit)? = null
    @Volatile var jingle: ((String) -> Unit)? = null
    @Volatile var stop: (() -> Unit)? = null
    @Volatile var tempoBoost: ((Boolean) -> Unit)? = null
    @Volatile var comet: ((Boolean) -> Unit)? = null
    @Volatile var paused: ((Boolean) -> Unit)? = null
    @Volatile var volumes: ((Float, Float) -> Unit)? = null
    fun play(name: String, pitch: Float = 1f) { sfx?.invoke(name, pitch) }
    fun tap() = play("UI_TAP")
    fun back() = play("UI_BACK")
}
