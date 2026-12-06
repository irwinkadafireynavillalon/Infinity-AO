package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class KdfLaunchTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val backgroundBase: Color,
    val surfaceBase: Color,
    val cardBase: Color,
    val borderGlow: Color
) {
    INFINITY_CYAN(
        id = "infinity_cyan",
        title = "Infinity Cyan & Obsidiana",
        subtitle = "Tema oficial minimalista: azul cian menta, cian eléctrico y obsidiana profundo",
        primaryAccent = Color(0xFF00E5B8),
        secondaryAccent = Color(0xFF00E5FF),
        tertiaryAccent = Color(0xFF8A2BE2),
        backgroundBase = Color(0xFF070A12),
        surfaceBase = Color(0xFF0D121F),
        cardBase = Color(0xFF101626),
        borderGlow = Color(0xFF1E2942)
    ),
    ORO_PLATA(
        id = "oro_plata",
        title = "KDF Oro Imperial & Plata",
        subtitle = "Dorado dominante con plata bruñida, negro obsidiana y destellos morado Mewtwo",
        primaryAccent = KdfGold,
        secondaryAccent = KdfSilver,
        tertiaryAccent = MewtwoPurpleBright,
        backgroundBase = KdfBlack,
        surfaceBase = KdfObsidian,
        cardBase = KdfCarbonSurface,
        borderGlow = KdfGoldDeep
    ),
    PLATA_ORO(
        id = "plata_oro",
        title = "KDF Plata Titanio & Oro",
        subtitle = "Acero plateado con corona dorada, negro profundo y energía psíquica morada",
        primaryAccent = KdfSilverBright,
        secondaryAccent = KdfGold,
        tertiaryAccent = MewtwoPurple,
        backgroundBase = Color(0xFF08090E),
        surfaceBase = Color(0xFF12141F),
        cardBase = Color(0xFF1A1D2D),
        borderGlow = KdfSilverMetallic
    ),
    MEWTWO_LUX(
        id = "mewtwo_lux",
        title = "KDF Launch Mewtwo Psíquico",
        subtitle = "Morado Mewtwo real con armadura dorada, plata cromada y blanco puro",
        primaryAccent = MewtwoPurpleBright,
        secondaryAccent = KdfGold,
        tertiaryAccent = KdfSilverBright,
        backgroundBase = Color(0xFF090514),
        surfaceBase = MewtwoPurpleDark,
        cardBase = Color(0xFF281646),
        borderGlow = MewtwoPurple
    ),
    ROYAL_CROWN(
        id = "royal_crown",
        title = "KDF A&O Crown Edition",
        subtitle = "Alto contraste negro carbono, oro puro 24K, platino y acentos blancos",
        primaryAccent = KdfGoldLight,
        secondaryAccent = KdfWhite,
        tertiaryAccent = MewtwoPurple,
        backgroundBase = Color(0xFF040406),
        surfaceBase = Color(0xFF0D0D12),
        cardBase = Color(0xFF161620),
        borderGlow = KdfGold
    )
}

data class KdfExtendedColors(
    val theme: KdfLaunchTheme,
    val gold: Color = KdfGold,
    val silver: Color = KdfSilver,
    val mewtwoPurple: Color = MewtwoPurpleBright,
    val pureWhite: Color = KdfWhite,
    val headerBrush: Brush,
    val cardBorderBrush: Brush,
    val accentBadgeBrush: Brush,
    val metallicGoldBrush: Brush,
    val metallicSilverBrush: Brush,
    val goldSilverBorderBrush: Brush,
    val goldSilverGlassBrush: Brush,
    val goldSilverTextBrush: Brush,
    val metallicSurfaceBrush: Brush
)

private val DefaultMetallicGoldBrush = Brush.horizontalGradient(
    listOf(KdfGoldDeep, KdfGold, KdfGoldLight, KdfGold)
)
private val DefaultMetallicSilverBrush = Brush.horizontalGradient(
    listOf(KdfSilverMetallic, KdfSilver, KdfSilverBright, KdfSilver)
)
private val DefaultGoldSilverBorderBrush = Brush.linearGradient(
    listOf(KdfGoldLight, KdfSilverBright, KdfGold, KdfSilverMetallic)
)
private val DefaultGoldSilverGlassBrush = Brush.linearGradient(
    listOf(
        Color(0xD9101626),
        Color(0xB8191C2B),
        Color(0xCC0D121F)
    )
)
private val DefaultGoldSilverTextBrush = Brush.linearGradient(
    listOf(KdfGoldLight, KdfWhite, KdfSilverBright, KdfGold)
)
private val DefaultMetallicSurfaceBrush = Brush.verticalGradient(
    listOf(Color(0xFF141A29), Color(0xFF0B101C), Color(0xFF070A12))
)

val LocalKdfColors = staticCompositionLocalOf {
    KdfExtendedColors(
        theme = KdfLaunchTheme.INFINITY_CYAN,
        headerBrush = Brush.horizontalGradient(listOf(Color(0xFF070A12), Color(0xFF0D121F), Color(0xFF070A12))),
        cardBorderBrush = Brush.linearGradient(listOf(Color(0xFF00E5B8), Color(0xFF00E5FF), Color(0xFF8A2BE2))),
        accentBadgeBrush = Brush.horizontalGradient(listOf(Color(0xFF00E5B8), Color(0xFF00E5FF))),
        metallicGoldBrush = DefaultMetallicGoldBrush,
        metallicSilverBrush = DefaultMetallicSilverBrush,
        goldSilverBorderBrush = DefaultGoldSilverBorderBrush,
        goldSilverGlassBrush = DefaultGoldSilverGlassBrush,
        goldSilverTextBrush = DefaultGoldSilverTextBrush,
        metallicSurfaceBrush = DefaultMetallicSurfaceBrush
    )
}

@Composable
fun MyApplicationTheme(
    kdfTheme: KdfLaunchTheme = KdfLaunchTheme.INFINITY_CYAN,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = kdfTheme.primaryAccent,
        onPrimary = Color(0xFF051314),
        primaryContainer = Color(0xFF10242B),
        onPrimaryContainer = KdfWhite,
        secondary = kdfTheme.secondaryAccent,
        onSecondary = KdfBlack,
        secondaryContainer = KdfCardSurface,
        onSecondaryContainer = KdfSilverBright,
        tertiary = kdfTheme.tertiaryAccent,
        onTertiary = KdfWhite,
        background = kdfTheme.backgroundBase,
        onBackground = KdfWhite,
        surface = kdfTheme.surfaceBase,
        onSurface = KdfWhite,
        surfaceVariant = kdfTheme.cardBase,
        onSurfaceVariant = KdfSilver,
        outline = kdfTheme.borderGlow
    )

    val extendedColors = KdfExtendedColors(
        theme = kdfTheme,
        headerBrush = Brush.linearGradient(
            listOf(
                kdfTheme.backgroundBase,
                MewtwoPurpleDark,
                Color(0xFF1C1608),
                kdfTheme.backgroundBase
            )
        ),
        cardBorderBrush = Brush.linearGradient(
            listOf(
                kdfTheme.primaryAccent,
                kdfTheme.secondaryAccent,
                kdfTheme.tertiaryAccent,
                kdfTheme.primaryAccent.copy(alpha = 0.6f)
            )
        ),
        accentBadgeBrush = Brush.horizontalGradient(
            listOf(
                kdfTheme.primaryAccent,
                kdfTheme.secondaryAccent
            )
        ),
        metallicGoldBrush = DefaultMetallicGoldBrush,
        metallicSilverBrush = DefaultMetallicSilverBrush,
        goldSilverBorderBrush = Brush.linearGradient(
            listOf(
                KdfGoldLight,
                kdfTheme.primaryAccent,
                KdfSilverBright,
                KdfGold
            )
        ),
        goldSilverGlassBrush = Brush.linearGradient(
            listOf(
                kdfTheme.cardBase.copy(alpha = 0.88f),
                kdfTheme.surfaceBase.copy(alpha = 0.78f),
                kdfTheme.backgroundBase.copy(alpha = 0.92f)
            )
        ),
        goldSilverTextBrush = Brush.linearGradient(
            listOf(
                KdfGoldLight,
                kdfTheme.primaryAccent,
                KdfSilverBright,
                KdfGold
            )
        ),
        metallicSurfaceBrush = Brush.verticalGradient(
            listOf(
                kdfTheme.cardBase,
                kdfTheme.surfaceBase,
                kdfTheme.backgroundBase
            )
        )
    )

    CompositionLocalProvider(LocalKdfColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
