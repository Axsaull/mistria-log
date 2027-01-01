package com.mistrialog.fieldsofmistria.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Caldarus Grove (Dark) Palette — Deep Enchanted Forest Glass
val CaldarusPrimaryDark = Color(0xFF7BE3A8)
val CaldarusOnPrimaryDark = Color(0xFF042415)
val CaldarusPrimaryContainerDark = Color(0xFF14563A)
val CaldarusOnPrimaryContainerDark = Color(0xFFD8FDE8)

val CaldarusSecondaryDark = Color(0xFFC5B4F8)
val CaldarusOnSecondaryDark = Color(0xFF1C103B)
val CaldarusSecondaryContainerDark = Color(0xFF223D32)
val CaldarusOnSecondaryContainerDark = Color(0xFFDAFCE9)

val CaldarusTertiaryDark = Color(0xFFF5BE78)
val CaldarusOnTertiaryDark = Color(0xFF361D04)
val CaldarusTertiaryContainerDark = Color(0xFF5C3912)
val CaldarusOnTertiaryContainerDark = Color(0xFFFFEAD0)

val CaldarusErrorDark = Color(0xFFFFB4AB)
val CaldarusOnErrorDark = Color(0xFF690005)
val CaldarusErrorContainerDark = Color(0xFF93000A)
val CaldarusOnErrorContainerDark = Color(0xFFFFDAD6)

val CaldarusSurfaceDark = Color(0xFF0A1713)
val CaldarusSurfaceContainerLowDark = Color(0xD80D1E18)
val CaldarusSurfaceContainerDark = Color(0xDC10241C)
val CaldarusSurfaceContainerHighDark = Color(0xE8163026)
val CaldarusOnSurfaceDark = Color(0xFFEEF7F2)
val CaldarusOnSurfaceVariantDark = Color(0xFFB9D2C5)
val CaldarusOutlineDark = Color(0x4DCEEBDC)
val CaldarusOutlineVariantDark = Color(0x28CEEBDC)

// Sunlit Mistria Meadow (Light) Palette — Bright Morning Pastoral Glass
val MistriaPrimaryLight = Color(0xFF136F45)
val MistriaOnPrimaryLight = Color(0xFFFFFFFF)
val MistriaPrimaryContainerLight = Color(0xFFCBF5DE)
val MistriaOnPrimaryContainerLight = Color(0xFF06301C)

val MistriaSecondaryLight = Color(0xFF5B3FA6)
val MistriaOnSecondaryLight = Color(0xFFFFFFFF)
val MistriaSecondaryContainerLight = Color(0xFFDCF2E5)
val MistriaOnSecondaryContainerLight = Color(0xFF0A3B24)

val MistriaTertiaryLight = Color(0xFFB45309)
val MistriaOnTertiaryLight = Color(0xFFFFFFFF)
val MistriaTertiaryContainerLight = Color(0xFFFFE7CC)
val MistriaOnTertiaryContainerLight = Color(0xFF421E02)

val MistriaErrorLight = Color(0xFFB42318)
val MistriaOnErrorLight = Color(0xFFFFFFFF)
val MistriaErrorContainerLight = Color(0xFFFEE4E2)
val MistriaOnErrorContainerLight = Color(0xFF7A271A)

val MistriaSurfaceLight = Color(0xFFEDF6F1)
val MistriaSurfaceContainerLowLight = Color(0xD8FFFFFF)
val MistriaSurfaceContainerLight = Color(0xE4FFFFFF)
val MistriaSurfaceContainerHighLight = Color(0xF0F4FBF7)
val MistriaOnSurfaceLight = Color(0xFF0D2118)
val MistriaOnSurfaceVariantLight = Color(0xFF345243)
val MistriaOutlineLight = Color(0x470D2118)
val MistriaOutlineVariantLight = Color(0x200D2118)

@Immutable
data class MistriaGlassPalette(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassCompleteBg: Color,
    val glassCompleteBorder: Color,
    val glassCompleteFg: Color,
    val glassBorder: Color,
    val glassHighlightTop: Color,
    val medallionBg: Color,
    val heartFilled: Color,
    val heartEmpty: Color,
    val catVillagersBg: Color,
    val catVillagersFg: Color,
    val catFishBg: Color,
    val catFishFg: Color,
    val catInsectsBg: Color,
    val catInsectsFg: Color,
    val catFloraBg: Color,
    val catFloraFg: Color,
    val catArchBg: Color,
    val catArchFg: Color,
    val catSealsBg: Color,
    val catSealsFg: Color,
    val catQuestsBg: Color,
    val catQuestsFg: Color,
)

val DarkGlassPalette = MistriaGlassPalette(
    isDark = true,
    glassSurface = Color(0xCC10241C),
    glassSurfaceElevated = Color(0xE6163026),
    glassCompleteBg = Color(0xD0145238),
    glassCompleteBorder = Color(0x757BE3A8),
    glassCompleteFg = Color(0xFFECFFF5),
    glassBorder = Color(0x30DCFAEB),
    glassHighlightTop = Color(0x38E1FFF0),
    medallionBg = Color(0xF2F2FCF6),
    heartFilled = Color(0xFFFF82AB),
    heartEmpty = Color(0xFF6B8878),
    catVillagersBg = Color(0xCC523686),
    catVillagersFg = Color(0xFFE7DCFF),
    catFishBg = Color(0xCC184E6C),
    catFishFg = Color(0xFFCBEEFF),
    catInsectsBg = Color(0xCC185838),
    catInsectsFg = Color(0xFFCBF8DD),
    catFloraBg = Color(0xCC365C22),
    catFloraFg = Color(0xFFDCF8C6),
    catArchBg = Color(0xCC764C1A),
    catArchFg = Color(0xFFFFE5BC),
    catSealsBg = Color(0xCC423480),
    catSealsFg = Color(0xFFE1D8FF),
    catQuestsBg = Color(0xCC762A42),
    catQuestsFg = Color(0xFFFFD4E2),
)

val LightGlassPalette = MistriaGlassPalette(
    isDark = false,
    glassSurface = Color(0xDCFFFFFF),
    glassSurfaceElevated = Color(0xEEFFFFFF),
    glassCompleteBg = Color(0xE0CBF5DE),
    glassCompleteBorder = Color(0x5C136F45),
    glassCompleteFg = Color(0xFF06301C),
    glassBorder = Color(0xD8FFFFFF),
    glassHighlightTop = Color(0xF0FFFFFF),
    medallionBg = Color(0xF5FFFFFF),
    heartFilled = Color(0xFFD43C67),
    heartEmpty = Color(0xFF799485),
    catVillagersBg = Color(0xE6F3E8FF),
    catVillagersFg = Color(0xFF4C2282),
    catFishBg = Color(0xE6D6F1FC),
    catFishFg = Color(0xFF0E4A69),
    catInsectsBg = Color(0xE6D6F5E1),
    catInsectsFg = Color(0xFF12522D),
    catFloraBg = Color(0xE6E2F6D2),
    catFloraFg = Color(0xFF2B5414),
    catArchBg = Color(0xE6FEECCE),
    catArchFg = Color(0xFF754008),
    catSealsBg = Color(0xE6EBE4FF),
    catSealsFg = Color(0xFF3E277D),
    catQuestsBg = Color(0xE6FEE2EA),
    catQuestsFg = Color(0xFF801E3A),
)

val LocalMistriaGlass = staticCompositionLocalOf { DarkGlassPalette }
