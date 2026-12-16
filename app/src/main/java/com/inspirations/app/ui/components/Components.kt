package com.inspirations.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.inspirations.app.data.MediaType
import com.inspirations.app.ui.theme.InspoPalette
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.Motion
import com.inspirations.app.ui.theme.pressScale
import com.inspirations.app.util.Dates
import java.time.LocalDate

// ---------- 图标与颜色映射 ----------

fun mediaIcon(type: MediaType): ImageVector = when (type) {
    MediaType.BOOK -> Icons.Rounded.MenuBook
    MediaType.MOVIE -> Icons.Rounded.Movie
    MediaType.MUSIC -> Icons.Rounded.MusicNote
    MediaType.GAME -> Icons.Rounded.SportsEsports
}

fun mediaAccentKey(type: MediaType): String = when (type) {
    MediaType.BOOK -> "amber"
    MediaType.MOVIE -> "indigo"
    MediaType.MUSIC -> "rose"
    MediaType.GAME -> "mint"
}

fun counterIcon(key: String): ImageVector = when (key) {
    "water" -> Icons.Rounded.WaterDrop
    "book" -> Icons.Rounded.MenuBook
    "fitness" -> Icons.Rounded.FitnessCenter
    "meditate" -> Icons.Rounded.SelfImprovement
    "walk" -> Icons.Rounded.DirectionsWalk
    "coffee" -> Icons.Rounded.LocalCafe
    "sleep" -> Icons.Rounded.Bedtime
    "code" -> Icons.Rounded.Code
    "savings" -> Icons.Rounded.Savings
    "brush" -> Icons.Rounded.Brush
    "heart" -> Icons.Rounded.Favorite
    else -> Icons.Rounded.AutoAwesome
}

val counterIconOptions: List<Pair<String, String>> = listOf(
    "water" to "喝水",
    "book" to "阅读",
    "fitness" to "健身",
    "meditate" to "冥想",
    "walk" to "步行",
    "coffee" to "咖啡",
    "sleep" to "睡眠",
    "code" to "编程",
    "savings" to "储蓄",
    "brush" to "创作",
    "heart" to "习惯",
    "spark" to "其他"
)

// ---------- 基础容器 ----------

@Composable
fun InspoBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val palette = LocalInspoPalette.current
    Box(modifier = modifier.background(palette.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.backgroundGlow.copy(alpha = if (palette.dark) 0.55f else 0.85f),
                            Color.Transparent
                        )
                    )
                )
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (palette.dark) 0.10f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    color: Color = LocalInspoPalette.current.card,
    borderColor: Color = LocalInspoPalette.current.border,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalInspoPalette.current
    val border = BorderStroke(1.dp, borderColor)
    if (onClick != null || onLongClick != null) {
        val interaction = remember { MutableInteractionSource() }
        val pressModifier = if (onClick != null) Modifier.pressScale(interaction, pressedScale = 0.985f) else Modifier
        Surface(
            modifier = modifier
                .then(pressModifier)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick ?: {},
                    onLongClick = onLongClick
                ),
            shape = shape,
            color = color,
            contentColor = palette.textPrimary,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = border
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = palette.textPrimary,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = border
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun GradientCard(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    borderColor: Color = LocalInspoPalette.current.border,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .clip(shape)
        .background(Brush.linearGradient(colors))
        .border(1.dp, borderColor, shape)
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Column(
            modifier = base
                .pressScale(interaction, pressedScale = 0.985f)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(contentPadding),
            content = content
        )
    } else {
        Column(modifier = base.padding(contentPadding), content = content)
    }
}

// ---------- 文字样式快捷方式 ----------

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalInspoPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = LocalInspoPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                modifier = Modifier.testTag("header-title"),
                fontSize = 29.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
                maxLines = 1
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        if (onSearch != null) {
            Spacer(Modifier.width(8.dp))
            CircleIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "搜索",
                onClick = onSearch,
                modifier = Modifier.testTag("header-search"),
                size = 40.dp,
                iconSize = 19.dp
            )
        }
    }
}

// ---------- 按钮与小组件 ----------

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    background: Color = LocalInspoPalette.current.card,
    border: Color? = LocalInspoPalette.current.border,
    tint: Color = LocalInspoPalette.current.textPrimary,
    enabled: Boolean = true
) {
    val palette = LocalInspoPalette.current
    val interaction = remember { MutableInteractionSource() }
    val shape = CircleShape
    val base = modifier
        .size(size)
        .pressScale(interaction, pressedScale = 0.93f, enabled = enabled)
        .clip(shape)
        .background(background)
    val bordered = if (border != null) base.border(1.dp, border, shape) else base
    Box(
        modifier = bordered.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else palette.textTertiary,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun AppIconTile(
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 21.dp,
    solid: Boolean = false
) {
    val palette = LocalInspoPalette.current
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (solid) accent else accent.copy(alpha = if (palette.dark) 0.13f else 0.10f))
            .border(1.dp, accent.copy(alpha = if (solid) 0f else 0.16f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (solid) palette.onAccent else accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun FilterPill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalInspoPalette.current
    val interaction = remember { MutableInteractionSource() }
    val spec = tween<Color>(durationMillis = Motion.FastMs, easing = Motion.EaseOut)
    val containerColor by animateColorAsState(
        targetValue = if (selected) accent else palette.card,
        animationSpec = spec,
        label = "filterContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.onAccent else palette.textSecondary,
        animationSpec = spec,
        label = "filterContent"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else palette.border,
        animationSpec = spec,
        label = "filterBorder"
    )
    Surface(
        onClick = onClick,
        modifier = modifier.pressScale(interaction, pressedScale = 0.95f),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MetaPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    solid: Boolean = false
) {
    val palette = LocalInspoPalette.current
    val shape = CircleShape
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (solid) accent else accent.copy(alpha = if (palette.dark) 0.15f else 0.11f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (solid) palette.onAccent else accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = if (solid) palette.onAccent else accent,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun TagChip(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    hashed: Boolean = true
) {
    val palette = LocalInspoPalette.current
    val shape = RoundedCornerShape(9.dp)
    val surface = modifier
        .clip(shape)
        .background(palette.inset)
        .border(1.dp, palette.border, shape)
    val clickableModifier = if (onClick != null) surface.clickable(onClick = onClick) else surface
    Text(
        text = when {
            !hashed -> text
            text.startsWith("#") -> text
            else -> "#$text"
        },
        color = accent ?: palette.textSecondary,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = clickableModifier.padding(horizontal = 8.dp, vertical = 5.dp)
    )
}

@Composable
fun RatingStars(
    rating: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp,
    onRatingChange: ((Int) -> Unit)? = null
) {
    val palette = LocalInspoPalette.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        for (index in 0 until 5) {
            val filled = index < rating
            val icon = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline
            val clickModifier = if (onRatingChange != null) {
                Modifier
                    .clip(CircleShape)
                    .clickable {
                        val next = index + 1
                        onRatingChange(if (rating == next) 0 else next)
                    }
                    .padding(5.dp)
            } else {
                Modifier.padding(1.5.dp)
            }
            Icon(
                imageVector = icon,
                contentDescription = "评分 ${index + 1} 星",
                tint = if (filled) accent else palette.textTertiary.copy(alpha = 0.65f),
                modifier = Modifier
                    .then(clickModifier)
                    .size(starSize)
            )
        }
    }
}

@Composable
fun ProgressBar(
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = accent.copy(alpha = 0.16f)
) {
    val fraction = progress.coerceIn(0f, 1f)
    val animated = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        animated.animateTo(fraction, tween(durationMillis = 520, easing = Motion.EaseOut))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animated.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.value)
                    .height(height)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@Composable
fun SegmentTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalInspoPalette.current.amber
) {
    val palette = LocalInspoPalette.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(index) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = option,
                    color = if (selected) palette.textPrimary else palette.textTertiary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 14.dp else 0.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(if (selected) accent else Color.Transparent)
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String = "",
    accent: Color = LocalInspoPalette.current.accent,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalInspoPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconTile(icon = icon, accent = accent, size = 54.dp, iconSize = 25.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (message.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = onAction,
                modifier = Modifier.pressScale(interaction, pressedScale = 0.96f),
                shape = CircleShape,
                color = accent,
                contentColor = palette.onAccent,
                tonalElevation = 0.dp,
                interactionSource = interaction
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(actionLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ---------- 输入框 ----------

@Composable
fun InspoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    textStyle: TextStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    singleLine: Boolean = true,
    minHeight: Dp = 52.dp,
    accent: Color = LocalInspoPalette.current.accent,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: androidx.compose.ui.text.input.ImeAction = androidx.compose.ui.text.input.ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    background: Color = LocalInspoPalette.current.inset,
    enabled: Boolean = true,
    maxLength: Int? = null
) {
    val palette = LocalInspoPalette.current
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) accent.copy(alpha = 0.55f) else palette.border,
        animationSpec = tween(durationMillis = Motion.FastMs, easing = Motion.EaseOut),
        label = "fieldBorder"
    )
    val keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction)
    val keyboardActions = KeyboardActions(
        onDone = { onImeAction?.invoke() },
        onGo = { onImeAction?.invoke() },
        onSend = { onImeAction?.invoke() },
        onSearch = { onImeAction?.invoke() }
    )
    BasicTextField(
        value = value,
        onValueChange = { next -> if (maxLength == null || next.length <= maxLength) onValueChange(next) },
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        interactionSource = interaction,
        textStyle = textStyle.copy(color = palette.textPrimary),
        cursorBrush = SolidColor(accent),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .clip(shape)
                    .background(background)
                    .border(1.dp, borderColor, shape)
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(20.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(color = palette.textTertiary),
                            maxLines = if (singleLine) 1 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing()
                }
            }
        }
    )
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val palette = LocalInspoPalette.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(text = trailing, color = palette.textTertiary, fontSize = 12.sp)
        }
    }
}

// ---------- 编辑器顶部栏、日期步进 ----------

@Composable
fun EditorTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true,
    actionModifier: Modifier = Modifier
) {
    val palette = LocalInspoPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "关闭",
            onClick = onBack,
            size = 42.dp,
            iconSize = 20.dp
        )
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = onAction,
                enabled = actionEnabled,
                modifier = Modifier
                    .then(actionModifier)
                    .pressScale(interaction, pressedScale = 0.95f, enabled = actionEnabled),
                shape = CircleShape,
                color = if (actionEnabled) palette.accent else palette.cardElevated,
                contentColor = if (actionEnabled) palette.onAccent else palette.textTertiary,
                tonalElevation = 0.dp,
                interactionSource = interaction
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        } else {
            Spacer(Modifier.size(42.dp))
        }
    }
}

@Composable
fun DateStepper(
    dateIso: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalInspoPalette.current.accent,
    allowFuture: Boolean = true,
    minDateIso: String? = null
) {
    val palette = LocalInspoPalette.current
    val date = Dates.parseOrToday(dateIso)
    val today = LocalDate.now()
    val maxDate = if (allowFuture) null else today
    val minDate = Dates.parse(minDateIso)
    val canGoPrev = minDate == null || date.isAfter(minDate)
    val canGoNext = maxDate == null || date.isBefore(maxDate)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.inset,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleIconButton(
                icon = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = "前一天",
                onClick = { onChange(Dates.iso(date.minusDays(1))) },
                background = palette.card,
                border = palette.border,
                tint = if (canGoPrev) palette.textPrimary else palette.textTertiary,
                enabled = canGoPrev,
                size = 36.dp,
                iconSize = 22.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = Dates.fullDate(date),
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(Dates.weekdayShort(date))
                        when (date) {
                            today -> append(" · 今天")
                            today.minusDays(1) -> append(" · 昨天")
                            today.plusDays(1) -> append(" · 明天")
                        }
                    },
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            CircleIconButton(
                icon = Icons.Rounded.KeyboardArrowRight,
                contentDescription = "后一天",
                onClick = { onChange(Dates.iso(date.plusDays(1))) },
                background = palette.card,
                border = palette.border,
                tint = if (canGoNext) palette.textPrimary else palette.textTertiary,
                enabled = canGoNext,
                size = 36.dp,
                iconSize = 22.dp
            )
        }
    }
}

// ---------- 弹窗 ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemActionSheet(
    title: String,
    subtitle: String? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalInspoPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val panelColor = if (palette.dark) Color(0xFF252528) else palette.card
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = panelColor,
        contentColor = palette.textPrimary,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .tapHapticFeedback()
                .testTag("item-action-sheet")
        ) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionSheetButton(
                label = "编辑",
                icon = Icons.Rounded.Edit,
                tint = palette.textPrimary,
                background = palette.inset,
                borderColor = palette.border,
                modifier = Modifier.testTag("item-action-edit"),
                onClick = {
                    onDismiss()
                    onEdit()
                }
            )
            Spacer(Modifier.height(8.dp))
            ActionSheetButton(
                label = "删除",
                icon = Icons.Rounded.Delete,
                tint = palette.danger,
                background = palette.danger.copy(alpha = if (palette.dark) 0.12f else 0.08f),
                borderColor = palette.danger.copy(alpha = 0.26f),
                modifier = Modifier.testTag("item-action-delete"),
                onClick = {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun ActionSheetButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    background: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = background,
        contentColor = tint,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}


@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "取消",
    destructive: Boolean = false,
    icon: ImageVector? = null
) {
    val palette = LocalInspoPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().tapHapticFeedback(),
            shape = RoundedCornerShape(28.dp),
            color = palette.card,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, palette.border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                if (icon != null) {
                    AppIconTile(
                        icon = icon,
                        accent = if (destructive) palette.danger else palette.accent,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = message,
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val cancelInteraction = remember { MutableInteractionSource() }
                    val confirmInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).pressScale(cancelInteraction, pressedScale = 0.97f),
                        shape = CircleShape,
                        color = palette.cardElevated,
                        contentColor = palette.textPrimary,
                        border = BorderStroke(1.dp, palette.border),
                        tonalElevation = 0.dp,
                        interactionSource = cancelInteraction
                    ) {
                        Text(
                            text = dismissText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 13.dp)
                        )
                    }
                    Surface(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).pressScale(confirmInteraction, pressedScale = 0.97f),
                        shape = CircleShape,
                        color = if (destructive) palette.danger else palette.accent,
                        contentColor = if (destructive) palette.onDanger else palette.onAccent,
                        tonalElevation = 0.dp,
                        interactionSource = confirmInteraction
                    ) {
                        Text(
                            text = confirmText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 13.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---------- 滚动/尺寸辅助 ----------

@Composable
fun rememberDp(px: Float): Dp = with(LocalDensity.current) { px.toDp() }

@Composable
fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

// 在根布局上监听未移动的点击并触发系统按键震动，不消费事件，不影响子组件点击
@Composable
fun Modifier.tapHapticFeedback(): Modifier {
    val view = LocalView.current
    return this.pointerInput(view) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val pointerId = down.id
                val start = down.position
                var moved = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (!change.pressed) {
                        if (!moved && (change.position - start).getDistance() <= viewConfiguration.touchSlop) {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                        break
                    }
                    if ((change.position - start).getDistance() > viewConfiguration.touchSlop) moved = true
                }
            }
        }
    }
}
