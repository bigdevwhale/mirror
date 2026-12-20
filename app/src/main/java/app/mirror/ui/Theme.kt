package app.mirror.ui


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import app.mirror.R

/** Oranienbaum: a thin high-contrast didone for titles – the lettering of an old dressmaker's shop sign. */
val Display = FontFamily(Font(R.font.oranienbaum))
/** Spectral: running text. */
val Body = FontFamily(
    Font(R.font.spectral, FontWeight.Normal), Font(R.font.spectral_medium, FontWeight.Medium),
    Font(R.font.spectral_semibold, FontWeight.SemiBold), Font(R.font.spectral_italic, FontWeight.Normal, FontStyle.Italic),
)
/** Old Standard italic: the mirror's own voice, like the type of a pre-revolution fairy-tale book. */
val Voice = FontFamily(Font(R.font.oldstandard_italic, FontWeight.Normal, FontStyle.Italic))
/** IBM Plex Mono: everything printed on tags, labels, receipts and drawer cards. */
val Mono = FontFamily(Font(R.font.plexmono, FontWeight.Normal), Font(R.font.plexmono_medium, FontWeight.Medium))

object C {
    val wall = Color(0xFFA9655F)
    val cherry = Color(0xFF5E2A22)
    val cherryDark = Color(0xFF3A1813)
    val lacquer = Color(0xFF6B2219)
    val brass = Color(0xFFC9A257)
    val brassDark = Color(0xFF8A6A2E)
    val brassLight = Color(0xFFEBD49A)
    val paper = Color(0xFFF2E9D8)
    val paper2 = Color(0xFFE7DAC0)
    val kraft = Color(0xFFC79A64)
    val kraftInk = Color(0xFF3B2414)
    val ink = Color(0xFF2B201B)
    val ink2 = Color(0xFF6A5646)
    val thread = Color(0xFFA63A2C)
    val cream = Color(0xFFF6EAD6)
    val linen = Color(0xFFEFE5CF)
    val green = Color(0xFF3E5A3A)
    val receipt = Color(0xFFF4E3DA)
    val stamp = Color(0xFF8A2A22)
    val veil = Color(0x99140A08)
}

@Composable
fun MirrorTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(primary = C.cherry, background = C.wall, surface = C.paper, onSurface = C.ink),
    content = content,
)
