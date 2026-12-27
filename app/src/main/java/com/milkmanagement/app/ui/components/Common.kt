package com.milkmanagement.app.ui.components

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.milkmanagement.app.data.memberDisplayName
import com.milkmanagement.app.ui.theme.DfError
import com.milkmanagement.app.ui.theme.DfOnErrorContainer
import com.milkmanagement.app.ui.theme.DfOnPrimary
import com.milkmanagement.app.ui.theme.DfOnSecondary
import com.milkmanagement.app.ui.theme.DfOnSuccessContainer
import com.milkmanagement.app.ui.theme.DfOnSurface
import com.milkmanagement.app.ui.theme.DfOnSurfaceVariant
import com.milkmanagement.app.ui.theme.DfOnWarningContainer
import com.milkmanagement.app.ui.theme.DfOutlineVariant
import com.milkmanagement.app.ui.theme.DfPrimary
import com.milkmanagement.app.ui.theme.DfSecondary
import com.milkmanagement.app.ui.theme.DfSecondaryContainer
import com.milkmanagement.app.ui.theme.DfSuccessContainer
import com.milkmanagement.app.ui.theme.DfSurfaceLow
import com.milkmanagement.app.ui.theme.DfSurfaceLowest
import com.milkmanagement.app.ui.theme.DfText
import com.milkmanagement.app.ui.theme.DfWarning
import com.milkmanagement.app.ui.theme.DfWarningContainer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

val LocalLanguage = compositionLocalOf { "en" }

/** Short bilingual label: English or Tamil depending on the saved language. */
@Composable
fun L(english: String, tamil: String): String =
    if (LocalLanguage.current == "ta") tamil else english

/** Member display name: Tamil spelling when the app language is Tamil. */
@Composable
fun memberName(name: String, nameTa: String): String =
    memberDisplayName(LocalLanguage.current, name, nameTa)

/**
 * Applies the app's chosen language to the framework (default locale + the context's
 * resources), so system dialogs like the date picker and anything formatted with the
 * default locale follow the in-app language instead of the phone's language.
 */
fun applyAppLocale(context: Context, language: String) {
    val locale = Locale(language)
    Locale.setDefault(locale)
    val config = android.content.res.Configuration(context.resources.configuration)
    config.setLocale(locale)
    @Suppress("DEPRECATION")
    context.resources.updateConfiguration(config, context.resources.displayMetrics)
}

/** Date formatting & arithmetic helpers using sortable yyyyMMdd Long keys (API 24 safe). */
object DfDate {
    fun toCalendar(dateKey: Long): Calendar {
        val year = (dateKey / 10000).toInt()
        val month = ((dateKey / 100) % 100).toInt()
        val day = (dateKey % 100).toInt()
        return Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
    }

    fun fromCalendar(c: Calendar): Long =
        c.get(Calendar.YEAR) * 10000L +
            (c.get(Calendar.MONTH) + 1) * 100L +
            c.get(Calendar.DAY_OF_MONTH)

    fun shiftDays(dateKey: Long, delta: Int): Long {
        val c = toCalendar(dateKey)
        c.add(Calendar.DAY_OF_MONTH, delta)
        return fromCalendar(c)
    }

    fun headerDate(dateKey: Long): String =
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(toCalendar(dateKey).time)

    fun fullDate(dateKey: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(toCalendar(dateKey).time)

    fun shortDayMonth(dateKey: Long): String =
        SimpleDateFormat("dd MMM", Locale.US).format(toCalendar(dateKey).time)

    fun dayOfWeekShort(dateKey: Long): String =
        SimpleDateFormat("EEE", Locale.US).format(toCalendar(dateKey).time)

    fun slashDate(dateKey: Long): String =
        SimpleDateFormat("MM/dd/yyyy", Locale.US).format(toCalendar(dateKey).time)

    fun monthYearFull(monthKey: Long): String {
        val year = (monthKey / 100).toInt()
        val month = (monthKey % 100).toInt()
        val c = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(c.time)
    }

    fun monthShort(monthKey: Long): String {
        val year = (monthKey / 100).toInt()
        val month = (monthKey % 100).toInt()
        val c = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return SimpleDateFormat("MMM", Locale.US).format(c.time)
    }

    fun formatTimestamp(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(java.util.Date(millis))
}

fun showDatePicker(context: Context, initialDateKey: Long, onPicked: (Long) -> Unit) {
    val c = DfDate.toCalendar(initialDateKey)
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val key = year * 10000L + (month + 1) * 100L + dayOfMonth
            onPicked(key)
        },
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH),
        c.get(Calendar.DAY_OF_MONTH),
    ).show()
}

/** White DairyFlow card with 16dp radius and 1dp outline-variant border. */
@Composable
fun DairyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = DfSurfaceLowest,
    borderColor: Color = DfOutlineVariant,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

/** Circular 44dp back button matching Stitch contextual headers. */
@Composable
fun DairyBackButton(onClick: () -> Unit, contentDescription: String? = null) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = DfSurfaceLowest,
        border = BorderStroke(1.dp, DfOutlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = contentDescription ?: L("Back", "பின்செல்"),
                tint = DfOnSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Sticky white contextual header with optional back button, title, subtitle, and trailing content. */
@Composable
fun DairyHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DfSurfaceLowest,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onBack != null) {
                    DairyBackButton(onClick = onBack)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = if (onBack != null) DfText.HeadlineMd else DfText.HeadlineLg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = DfText.LabelSm,
                            color = DfOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (trailing != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        content = trailing,
                    )
                }
            }
            if (extraContent != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    content = extraContent,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = DfOutlineVariant)
        }
    }
}

enum class PillStyle {
    Success,
    Mint,
    Warning,
    Error,
    Neutral,
}

@Composable
fun StatusPill(
    text: String,
    style: PillStyle = PillStyle.Success,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (style) {
        PillStyle.Success -> DfSuccessContainer to DfOnSuccessContainer
        PillStyle.Mint -> DfSecondary to DfOnSecondary
        PillStyle.Warning -> DfWarningContainer to DfOnWarningContainer
        PillStyle.Error -> MaterialTheme.colorScheme.errorContainer to DfOnErrorContainer
        PillStyle.Neutral -> DfSurfaceLow to DfOnSurfaceVariant
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = text,
            style = DfText.LabelSm.copy(color = fg, fontWeight = FontWeight.Medium),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun IconSquare(
    icon: ImageVector,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    bgColor: Color = DfSecondary,
    iconColor: Color = DfPrimary,
    cornerRadius: Dp = 12.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun PrimaryDairyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    minHeight: Dp = 52.dp,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DfPrimary,
            contentColor = DfOnPrimary,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = DfText.LabelLg.copy(color = DfOnPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun SecondaryMintButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    minHeight: Dp = 48.dp,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(12.dp),
        color = DfSecondary,
        border = BorderStroke(1.dp, DfOutlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = DfOnSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = DfText.LabelLg.copy(color = DfOnSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun OutlinedDairyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconTint: Color = DfPrimary,
    textColor: Color = DfOnSurface,
    minHeight: Dp = 48.dp,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, DfOutlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = DfSurfaceLowest,
            contentColor = textColor,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = DfText.LabelLg.copy(color = textColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DairyDatePickerField(
    dateKey: Long,
    onDateChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    displayText: String = DfDate.slashDate(dateKey),
    minHeight: Dp = 48.dp,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(DfSurfaceLowest)
            .border(1.dp, DfOutlineVariant, RoundedCornerShape(12.dp))
            .clickable { showDatePicker(context, dateKey, onDateChange) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = displayText,
            style = DfText.BodyLg.copy(fontFeatureSettings = "tnum"),
            color = DfOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.Outlined.CalendarToday,
            contentDescription = L("Pick date", "தேதியைத் தேர்ந்தெடு"),
            tint = DfOnSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun DairyEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    DairyCard(modifier = modifier, contentPadding = 28.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DfSurfaceLow),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DfOnSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = title,
                style = DfText.TitleMd,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(6.dp))
                action()
            }
        }
    }
}

@Composable
fun BigActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = DfPrimary,
    onClick: () -> Unit,
) {
    DairyCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconSquare(icon = icon, iconColor = tint)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = DfText.TitleMd)
                if (subtitle != null) {
                    Text(subtitle, style = DfText.LabelSm)
                }
            }
        }
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    monoValue: Boolean = false,
    valueColor: Color = DfOnSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = DfText.BodyMd.copy(color = DfOnSurfaceVariant),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (monoValue) {
                DfText.MonoMd.copy(color = valueColor)
            } else {
                DfText.LabelLg.copy(color = valueColor, fontFeatureSettings = "tnum")
            },
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DfSurfaceLowest,
        shape = RoundedCornerShape(16.dp),
        title = { Text(title, style = DfText.HeadlineMd) },
        text = { Text(text, style = DfText.BodyMd.copy(color = DfOnSurfaceVariant)) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text(
                    confirmLabel,
                    style = DfText.LabelLg.copy(
                        color = if (isDestructive) DfError else DfPrimary
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L("Cancel", "ரத்து"), style = DfText.LabelLg.copy(color = DfOnSurfaceVariant))
            }
        },
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = DfText.TitleMd,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
fun VSpace(height: Int) {
    Spacer(Modifier.height(height.dp))
}

private val DOCK_NAV_ROUTES = listOf("dashboard", "consumers", "documents", "reports", "settings")

/** Floating dock-style bottom navigation on every page, with a sliding selection indicator.
 *  Items: Home, Members, Documents (center), Reports, Settings — Milk Entry removed from the bar. */
@Composable
fun DairyBottomNav(
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settingsActive = currentRoute in setOf("settings", "records", "payments")
    val navRoutes = DOCK_NAV_ROUTES
    val selectedIndex = when {
        currentRoute == "dashboard" -> 0
        currentRoute == "consumers" || currentRoute == "profile" -> 1
        currentRoute == "documents" -> 2
        currentRoute == "reports" -> 3
        else -> 4
    }
    val slidePosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 260),
        label = "navSlide",
    )
    var swipeConsumed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .pointerInput(selectedIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { swipeConsumed = false },
                        onHorizontalDrag = { _, dragAmount ->
                            if (!swipeConsumed && kotlin.math.abs(dragAmount) > 6f) {
                                val next = (selectedIndex + if (dragAmount < 0) 1 else -1)
                                    .coerceIn(0, navRoutes.lastIndex)
                                if (next != selectedIndex) {
                                    swipeConsumed = true
                                    onSelect(navRoutes[next])
                                }
                            }
                        },
                    )
                },
            shape = RoundedCornerShape(28.dp),
            color = DfSurfaceLowest,
            border = BorderStroke(1.dp, DfOutlineVariant),
            shadowElevation = 10.dp,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slotWidth = maxWidth / navRoutes.size
                Box(
                    modifier = Modifier
                        .offset(x = slotWidth * slidePosition + 6.dp)
                        .align(Alignment.CenterStart)
                        .padding(top = 8.dp)
                        .size(width = slotWidth - 12.dp, height = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(DfSecondaryContainer.copy(alpha = 0.75f)),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BottomNavItem(
                        label = L("Home", "முகப்பு"),
                        selected = currentRoute == "dashboard",
                        selectedIcon = Icons.Filled.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        onClick = { onSelect("dashboard") },
                        modifier = Modifier.weight(1f),
                    )
                    BottomNavItem(
                        label = L("Members", "உறுப்பினர்"),
                        selected = currentRoute == "consumers" || currentRoute == "profile",
                        selectedIcon = Icons.Filled.Group,
                        unselectedIcon = Icons.Outlined.Group,
                        onClick = { onSelect("consumers") },
                        modifier = Modifier.weight(1f),
                    )
                    // Center Documents menu
                    CenterDocumentsNavItem(
                        selected = currentRoute == "documents",
                        onClick = { onSelect("documents") },
                        modifier = Modifier.weight(1f),
                    )
                    BottomNavItem(
                        label = L("Reports", "அறிக்கை"),
                        selected = currentRoute == "reports",
                        selectedIcon = Icons.Filled.BarChart,
                        unselectedIcon = Icons.Outlined.BarChart,
                        onClick = { onSelect("reports") },
                        modifier = Modifier.weight(1f),
                    )
                    BottomNavItem(
                        label = L("Settings", "அமைப்புகள்"),
                        selected = settingsActive,
                        selectedIcon = Icons.Filled.Settings,
                        unselectedIcon = Icons.Outlined.Settings,
                        onClick = { onSelect("settings") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Raised center Documents button in the bottom navigation bar. */
@Composable
private fun CenterDocumentsNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelColor = if (selected) DfPrimary else DfOnSurfaceVariant
    Column(
        modifier = modifier
            .height(64.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(DfPrimary)
                .border(
                    width = if (selected) 2.dp else 0.dp,
                    color = DfSecondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = L("Documents", "ஆவணங்கள்"),
                tint = DfOnPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = L("Documents", "ஆவணங்கள்"),
            style = DfText.LabelSm.copy(
                fontSize = 11.sp,
                color = labelColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) DfPrimary else DfOnSurfaceVariant
    Column(
        modifier = modifier
            .height(64.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = DfText.LabelSm.copy(
                fontSize = 11.sp,
                color = tint,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Real metadata store for actually generated documents (persisted in SharedPreferences). */
data class SavedDocRecord(
    val id: String,
    val title: String,
    val filePath: String,
    val format: String,
    val mimeType: String,
    val createdAt: Long,
)

object SavedDocsStore {
    private const val PREFS = "milk_docs_prefs"
    private const val KEY_LIST = "saved_docs_v1"
    private const val SEP_REC = "\n;;\n"
    private const val SEP_FIELD = "\t|\t"

    fun list(context: Context): List<SavedDocRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return raw.split(SEP_REC)
            .mapNotNull { entry ->
                val parts = entry.split(SEP_FIELD)
                if (parts.size < 6) return@mapNotNull null
                val path = parts[2]
                if (!File(path).exists()) return@mapNotNull null
                SavedDocRecord(
                    id = parts[0],
                    title = parts[1],
                    filePath = path,
                    format = parts[3],
                    mimeType = parts[4],
                    createdAt = parts[5].toLongOrNull() ?: 0L,
                )
            }
            .sortedByDescending { it.createdAt }
    }

    fun add(context: Context, record: SavedDocRecord) {
        val updated = listOf(record) + list(context).filterNot { it.filePath == record.filePath }
        save(context, updated.take(50))
    }

    fun remove(context: Context, record: SavedDocRecord) {
        runCatching { File(record.filePath).delete() }
        val updated = list(context).filterNot { it.id == record.id }
        save(context, updated)
    }

    private fun save(context: Context, records: List<SavedDocRecord>) {
        val encoded = records.joinToString(SEP_REC) { r ->
            listOf(
                r.id,
                r.title.replace(SEP_FIELD, " ").replace(SEP_REC, " "),
                r.filePath,
                r.format,
                r.mimeType,
                r.createdAt.toString(),
            ).joinToString(SEP_FIELD)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, encoded)
            .apply()
    }
}
