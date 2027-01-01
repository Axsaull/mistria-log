package com.mistrialog.fieldsofmistria.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mistrialog.fieldsofmistria.R
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass

@Composable
fun MistriaBackdrop(
    season: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMistriaGlass.current
    val backdropRes = if (glass.isDark) R.drawable.bg_caldarus_dark else R.drawable.bg_mistria_light

    val seasonTint = when (season) {
        "Spring" -> Color(0xFF7BE3A8)
        "Summer" -> Color(0xFF86EFAC)
        "Fall" -> Color(0xFFF5BE78)
        else -> Color(0xFFC5B4F8)
    }
    val animatedTint by animateColorAsState(
        targetValue = seasonTint,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "seasonTint",
    )

    val veilTop = if (glass.isDark) Color(0xB80A1713) else Color(0xB0EDF6F1)
    val veilMid = if (glass.isDark) Color(0x520A1713) else Color(0x58EDF6F1)
    val veilBot = if (glass.isDark) Color(0xC80A1713) else Color(0xB8EDF6F1)

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = backdropRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to veilTop,
                        0.28f to veilMid,
                        0.72f to veilMid,
                        1.0f to veilBot,
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(animatedTint.copy(alpha = 0.16f), Color.Transparent),
                        radius = 900f,
                    )
                )
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    completed: Boolean = false,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalMistriaGlass.current
    val bgColor by animateColorAsState(
        targetValue = when {
            completed -> glass.glassCompleteBg
            elevated -> glass.glassSurfaceElevated
            else -> glass.glassSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (completed) glass.glassCompleteBorder else glass.glassBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassCardBorder",
    )
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (elevated) 6.dp else 2.dp,
    ) {
        Column(content = content)
    }
}

@Composable
fun AnimatedCheckCircle(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "checkScale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "checkBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else scheme.outline,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "checkBorder",
    )

    Box(
        modifier = modifier
            .size(24.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = scheme.onPrimary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
fun CheckableGlassRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    leadingEmoji: String? = null,
    accentLine: String? = null,
) {
    val glass = LocalMistriaGlass.current
    val scheme = MaterialTheme.colorScheme
    val titleColor = if (checked) glass.glassCompleteFg else scheme.onSurface
    val subColor = if (checked) glass.glassCompleteFg.copy(alpha = 0.85f) else scheme.onSurfaceVariant

    GlassCard(
        modifier = modifier,
        completed = checked,
        cornerRadius = 18.dp,
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingEmoji != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(glass.medallionBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = leadingEmoji, fontSize = 18.sp)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleColor,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!accentLine.isNullOrBlank()) {
                    Text(
                        text = accentLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (checked) glass.glassCompleteFg else scheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AnimatedCheckCircle(checked = checked)
        }
    }
}

@Composable
fun AnimatedGradientProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "progressFill",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(scheme.outlineVariant),
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(height)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(scheme.primary, scheme.secondary)
                        )
                    ),
            )
        }
    }
}

@Composable
fun SpringHeartsRow(
    hearts: Int,
    onSetHearts: (Int) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
) {
    val glass = LocalMistriaGlass.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (target in 1..10) {
            val filled = target <= hearts
            val scale by animateFloatAsState(
                targetValue = if (filled) 1.08f else 0.94f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "heart_$target",
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        onSetHearts(if (hearts == target) target - 1 else target)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (filled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Set $target hearts",
                    tint = if (filled) glass.heartFilled else glass.heartEmpty,
                    modifier = Modifier
                        .size(iconSize)
                        .scale(scale),
                )
            }
        }
    }
}

@androidx.annotation.DrawableRes
fun villagerPortraitRes(idOrName: String): Int? = when (idOrName.trim().lowercase()) {
    "adeline" -> R.drawable.portrait_adeline
    "balor" -> R.drawable.portrait_balor
    "caldarus" -> R.drawable.portrait_caldarus
    "celine" -> R.drawable.portrait_celine
    "darcy" -> R.drawable.portrait_darcy
    "dell" -> R.drawable.portrait_dell
    "dozy" -> R.drawable.portrait_dozy
    "eiland" -> R.drawable.portrait_eiland
    "elsie" -> R.drawable.portrait_elsie
    "errol" -> R.drawable.portrait_errol
    "hayden" -> R.drawable.portrait_hayden
    "hemlock" -> R.drawable.portrait_hemlock
    "henrietta" -> R.drawable.portrait_henrietta
    "holt" -> R.drawable.portrait_holt
    "josephine" -> R.drawable.portrait_josephine
    "juniper" -> R.drawable.portrait_juniper
    "landen" -> R.drawable.portrait_landen
    "louis" -> R.drawable.portrait_louis
    "luc" -> R.drawable.portrait_luc
    "maple" -> R.drawable.portrait_maple
    "march" -> R.drawable.portrait_march
    "merri" -> R.drawable.portrait_merri
    "nora" -> R.drawable.portrait_nora
    "olric" -> R.drawable.portrait_olric
    "reina" -> R.drawable.portrait_reina
    "ryis" -> R.drawable.portrait_ryis
    "seridia" -> R.drawable.portrait_seridia
    "stillwell" -> R.drawable.portrait_stillwell
    "taliferro" -> R.drawable.portrait_taliferro
    "terithia" -> R.drawable.portrait_terithia
    "valen" -> R.drawable.portrait_valen
    "vera" -> R.drawable.portrait_vera
    "wheedle" -> R.drawable.portrait_wheedle
    "zorel" -> R.drawable.portrait_zorel
    else -> null
}

@Composable
fun VillagerAvatarBadge(
    name: String,
    accentHex: String? = null,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    villagerId: String? = null,
) {
    val glass = LocalMistriaGlass.current
    val portraitRes = villagerPortraitRes(villagerId ?: name)
    val ringColor = accentHex?.let {
        runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
    } ?: glass.glassHighlightTop

    if (portraitRes != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(ringColor.copy(alpha = 0.25f))
                .border(1.5.dp, ringColor.copy(alpha = 0.78f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = portraitRes),
                contentDescription = "$name portrait",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        }
    } else {
        val bgColor = accentHex?.let {
            runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
        } ?: glass.medallionBg
        val fgColor = if (accentHex != null) Color.White else Color(0xFF0D2118)

        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.take(1).uppercase(),
                color = fgColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.44f).sp,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
