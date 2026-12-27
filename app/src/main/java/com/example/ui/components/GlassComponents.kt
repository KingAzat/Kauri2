package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.service.CurrencyFormatter
import com.example.service.FinancialHealthService
import com.example.service.KauriCurrency
import com.example.ui.theme.Blue300
import com.example.ui.theme.Blue400
import com.example.ui.theme.Blue500
import com.example.ui.theme.Blue600
import com.example.ui.theme.Blue700
import com.example.ui.theme.Blue800
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KauriThemeExtras
import com.example.ui.theme.PearlCream
import com.example.ui.theme.PrismLavender
import com.example.ui.theme.PrismRose
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.Sky500

/**
 * Ambient layered backdrop creating Kauri's Liquid Glass depth:
 * subtle emerald, champagne gold, and teal radial atmospheric glows on sand/obsidian canvas.
 */
@Composable
fun AmbientBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val extras = KauriThemeExtras.colors

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (!extras.isDark) {
                // Bright sky-blue to pearl-ivory luminous base gradient (matching reference mood)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF9ACDF7),
                            Color(0xFFD9ECFC),
                            PearlCream,
                            Color(0xFFB5DCFA),
                            Color(0xFF6FB3F2)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Soft pearl-warm sun glow left-center (just like reference image)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFBF2).copy(alpha = 0.90f), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.36f),
                        radius = w * 0.72f
                    )
                )

                // Flowing upper-right glossy blue silk wave
                val topWave = Path().apply {
                    moveTo(0f, h * 0.24f)
                    cubicTo(w * 0.34f, h * 0.08f, w * 0.62f, h * 0.20f, w, h * 0.05f)
                    lineTo(w, h * 0.42f)
                    cubicTo(w * 0.72f, h * 0.30f, w * 0.36f, h * 0.48f, 0f, h * 0.38f)
                    close()
                }
                drawPath(
                    path = topWave,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF).copy(alpha = 0.45f),
                            Sky400.copy(alpha = 0.42f),
                            Blue500.copy(alpha = 0.52f)
                        ),
                        start = Offset(0f, h * 0.12f),
                        end = Offset(w, h * 0.38f)
                    )
                )

                // Dramatic cobalt-to-azure liquid ribbon sweeping diagonally across canvas
                val cobaltWave = Path().apply {
                    moveTo(-w * 0.1f, h * 0.68f)
                    cubicTo(w * 0.28f, h * 0.36f, w * 0.62f, h * 0.72f, w * 1.1f, h * 0.34f)
                    lineTo(w * 1.1f, h * 0.86f)
                    cubicTo(w * 0.68f, h * 1.02f, w * 0.32f, h * 0.78f, -w * 0.1f, h * 0.96f)
                    close()
                }
                drawPath(
                    path = cobaltWave,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            IceCyan.copy(alpha = 0.55f),
                            Blue600.copy(alpha = 0.68f),
                            Blue800.copy(alpha = 0.58f),
                            Sky300.copy(alpha = 0.45f)
                        ),
                        start = Offset(0f, h * 0.45f),
                        end = Offset(w, h * 0.92f)
                    )
                )

                // Crisp glossy highlight ridge along the wave crest
                val ridgePath = Path().apply {
                    moveTo(0f, h * 0.62f)
                    cubicTo(w * 0.30f, h * 0.34f, w * 0.62f, h * 0.64f, w, h * 0.30f)
                }
                drawPath(
                    path = ridgePath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), Color.Transparent)
                    ),
                    style = Stroke(width = 3.dp.toPx())
                )

                // Lower frosted pearl veil so cards and lists stay crisp & readable
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.78f), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.88f),
                        radius = w * 0.75f
                    )
                )
            } else {
                // Dark blue luminous glass mode (only when explicitly chosen in Settings)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF0B1C38), Color(0xFF0D2852), Color(0xFF071326)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Blue600.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.10f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Sky500.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(w * 0.90f, h * 0.38f),
                        radius = size.maxDimension * 0.46f
                    )
                )
            }
        }
        content()
    }
}

/**
 * Adaptive Liquid Glass frosted container honoring the user's Reduce Transparency setting.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val extras = KauriThemeExtras.colors
    // Chromatic iridescent specular rim just like the iOS 26 Liquid Glass reference image
    val borderBrush = Brush.linearGradient(
        colors = if (extras.isDark) {
            listOf(
                Color.White.copy(alpha = 0.40f),
                PrismLavender.copy(alpha = 0.22f),
                Sky400.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.14f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.99f),
                Color.White.copy(alpha = 0.72f),
                PrismLavender.copy(alpha = 0.55f),
                PrismRose.copy(alpha = 0.32f),
                Sky300.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.92f)
            )
        }
    )
    // Luminous translucent frosted fill letting the flowing blue & ivory silk waves peek through
    val glassFillBrush = if (extras.reduceTransparency) {
        Brush.linearGradient(listOf(if (extras.isDark) Color(0xFF172D52) else Color.White, if (extras.isDark) Color(0xFF172D52) else Color.White))
    } else if (extras.isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.16f),
                Blue700.copy(alpha = 0.22f),
                Color(0xFF0C1C38).copy(alpha = 0.58f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.56f),
                Color(0xFFEAF4FF).copy(alpha = 0.62f),
                Color.White.copy(alpha = 0.72f)
            )
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_press"
    )

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (extras.isDark) 2.dp else 10.dp,
                shape = shape,
                ambientColor = extras.glassShadow,
                spotColor = extras.glassShadow
            )
            .clip(shape)
            .background(glassFillBrush)
            .border(BorderStroke(1.1.dp, borderBrush), shape)
            .then(clickableMod)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Spring-animated pressable wrapper keeping Ripple accessibility.
 */
@Composable
fun ScalePressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "scale_press"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Formatted currency amount with tabular numerals and discreet mode masking.
 */
@Composable
fun AmountText(
    amount: Double,
    currency: KauriCurrency,
    discreet: Boolean = false,
    showSign: Boolean = false,
    compact: Boolean = false,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    Text(
        text = CurrencyFormatter.format(amount, currency, showSign = showSign, discreet = discreet, compact = compact),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun IconBadge(
    iconKey: String,
    colorHex: Long,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val tint = Color(colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.34f))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = KauriIcons.byKey(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MonthSelectorPill(
    yearMonth: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = KauriThemeExtras.colors.glassSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("month_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Mois précédent",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = FinancialHealthService.formatYearMonthLabel(yearMonth),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("month_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Mois suivant",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun EmptyStateBlock(
    iconKey: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBadge(iconKey = iconKey, colorHex = 0xFF1E6CE0, size = 56.dp, iconSize = 28.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = KauriThemeExtras.colors.mutedText
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
