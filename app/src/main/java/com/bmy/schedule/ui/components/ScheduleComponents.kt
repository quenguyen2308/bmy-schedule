package com.bmy.schedule.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmy.schedule.model.CalendarBgScaleMode
import com.bmy.schedule.model.CalendarIndicatorMode
import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ScheduleItem
import com.bmy.schedule.model.StickyNote
import com.bmy.schedule.model.StickyNoteColor
import com.bmy.schedule.model.ThemePreset
import com.bmy.schedule.ui.CountdownInfo
import com.bmy.schedule.ui.theme.Slate100
import com.bmy.schedule.ui.theme.Slate200
import com.bmy.schedule.ui.theme.Slate400
import com.bmy.schedule.ui.theme.Slate50
import com.bmy.schedule.ui.theme.Slate500
import com.bmy.schedule.ui.theme.Slate600
import com.bmy.schedule.ui.theme.Slate700
import com.bmy.schedule.ui.theme.Slate800
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun BachLocHeaderBar(
    selectedCategory: ScheduleCategory?,
    categories: List<ScheduleCategory>,
    themePreset: ThemePreset,
    onSelectCategory: (ScheduleCategory?) -> Unit,
    onOpenThemeSheet: () -> Unit,
    onOpenImportSheet: () -> Unit,
    onOpenCategorySheet: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = themePreset.softPillBg,
                    border = BorderStroke(1.5.dp, themePreset.softPillBorder),
                    modifier = Modifier.size(42.dp)
                ) {
                    CutePineappleIcon(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = themePreset.softPillBg,
                    border = BorderStroke(1.dp, themePreset.softPillBorder)
                ) {
                    Text(
                        text = "✿ B M Y ♡",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp,
                        color = themePreset.softPillText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onOpenImportSheet,
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Nhập lịch tháng",
                            tint = Slate700,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Nhập lịch",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate700
                        )
                    }
                }

                Surface(
                    onClick = onOpenThemeSheet,
                    shape = RoundedCornerShape(50),
                    color = themePreset.softPillBg,
                    border = BorderStroke(1.dp, themePreset.softPillBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Đổi giao diện",
                            tint = themePreset.softPillText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = themePreset.emoji,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = themePreset.softPillText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
        ) {
            item {
                CategoryFilterChip(
                    emoji = "✨",
                    label = "Tất cả",
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) }
                )
            }
            items(categories, key = { it.id }) { category ->
                CategoryFilterChip(
                    emoji = category.emoji,
                    label = category.shortLabel,
                    selected = selectedCategory?.id == category.id,
                    onClick = {
                        onSelectCategory(if (selectedCategory?.id == category.id) null else category)
                    }
                )
            }
            item {
                Surface(
                    onClick = onOpenCategorySheet,
                    shape = RoundedCornerShape(50),
                    color = themePreset.softPillBg,
                    border = BorderStroke(1.dp, themePreset.softPillBorder)
                ) {
                    Text(
                        text = "⚙️ Danh mục",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = themePreset.softPillText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) Slate800 else Color.White,
        border = BorderStroke(1.dp, if (selected) Slate800 else Slate200),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = emoji, fontSize = 14.sp)
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else Slate600
            )
        }
    }
}

@Composable
fun MonthlyCountdownBanner(
    currentMonth: YearMonth,
    totalCount: Int,
    specialCount: Int,
    countdown: CountdownInfo?,
    themePreset: ThemePreset,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(26.dp), ambientColor = themePreset.activeDayShadow)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(themePreset.bannerGradient))
    ) {
        // Decorative translucent circles
        Box(
            modifier = Modifier
                .size(110.dp)
                .align(Alignment.TopEnd)
                .offset(x = 24.dp, y = (-24).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
        )
        Box(
            modifier = Modifier
                .size(92.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-18).dp, y = 30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BannerArrowButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Tháng trước",
                    onClick = onPrevMonth
                )
                Text(
                    text = "Tháng ${currentMonth.monthValue}, ${currentMonth.year}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.width(164.dp)
                )
                BannerArrowButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = "Tháng sau",
                    onClick = onNextMonth
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$totalCount lịch trình • $specialCount sự kiện đặc biệt",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                    modifier = Modifier.widthIn(min = 96.dp, max = 165.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "SẮP DIỄN RA",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (countdown != null) {
                                "${countdown.badgeText} • ${countdown.eventTitle}"
                            } else {
                                "Trống lịch"
                            },
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            softWrap = true,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerArrowButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun MonthlyCalendarCard(
    currentMonth: YearMonth,
    selectedDay: Int,
    monthSchedules: List<ScheduleItem>,
    indicatorMode: CalendarIndicatorMode,
    themePreset: ThemePreset,
    calendarBgPath: String?,
    calendarBgAlpha: Float,
    calendarBgScaleMode: CalendarBgScaleMode,
    onSelectDay: (Int) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleIndicatorMode: () -> Unit,
    onOpenBackgroundPicker: () -> Unit
) {
    val eventsByDay = remember(monthSchedules) {
        monthSchedules.groupBy { it.day }
    }
    val watermarkBitmap = remember(calendarBgPath) {
        calendarBgPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    val hasWatermark = watermarkBitmap != null
    val today = remember { LocalDate.now() }
    var dragAccumulated by remember { mutableStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate100),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(currentMonth) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                    onDragEnd = {
                        if (dragAccumulated > 80f) {
                            onPrevMonth()
                        } else if (dragAccumulated < -80f) {
                            onNextMonth()
                        }
                        dragAccumulated = 0f
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            if (watermarkBitmap != null) {
                val resolvedContentScale = when (calendarBgScaleMode) {
                    CalendarBgScaleMode.FILL_HEIGHT -> ContentScale.FillHeight
                    CalendarBgScaleMode.FILL_WIDTH -> ContentScale.FillWidth
                    CalendarBgScaleMode.FIT -> ContentScale.Fit
                    CalendarBgScaleMode.CROP -> ContentScale.Crop
                }
                Image(
                    bitmap = watermarkBitmap,
                    contentDescription = null,
                    contentScale = resolvedContentScale,
                    alignment = Alignment.Center,
                    alpha = calendarBgAlpha,
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenBackgroundPicker,
                        shape = RoundedCornerShape(50),
                        color = if (hasWatermark) themePreset.softPillBg else Slate50,
                        border = BorderStroke(
                            1.dp,
                            if (hasWatermark) themePreset.softPillBorder else Slate200
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = "Chọn ảnh nền lịch",
                                tint = if (hasWatermark) themePreset.softPillText else Slate600,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (hasWatermark) "Đổi ảnh nền" else "Ảnh nền",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasWatermark) themePreset.softPillText else Slate600,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleIndicatorMode,
                        shape = RoundedCornerShape(50),
                        color = themePreset.softPillBg,
                        border = BorderStroke(1.dp, themePreset.softPillBorder)
                    ) {
                        Text(
                            text = if (indicatorMode == CalendarIndicatorMode.STICKER_EMOJI) {
                                "✨ Kiểu: Sticker Emoji"
                            } else {
                                "🎨 Kiểu: Chấm màu"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = themePreset.softPillText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

            Spacer(modifier = Modifier.height(12.dp))

            val dayHeaders = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEachIndexed { idx, label ->
                    val textColor = when (idx) {
                        5 -> Color(0xFFFB7185)
                        6 -> Color(0xFFF43F5E)
                        else -> Slate400
                    }
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = currentMonth,
                transitionSpec = {
                    val forward = targetState.isAfter(initialState)
                    (slideInHorizontally(animationSpec = tween(220)) { width ->
                        if (forward) width / 3 else -width / 3
                    } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(180)) { width ->
                            if (forward) -width / 3 else width / 3
                        } + fadeOut(tween(150)))
                },
                label = "month_swipe"
            ) { monthState ->
                val daysInMonth = monthState.lengthOfMonth()
                val firstDayOffset = monthState.atDay(1).dayOfWeek.value - 1
                val rows = 6

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val day = cellIndex - firstDayOffset + 1
                                if (day in 1..daysInMonth) {
                                    val dayEvents = eventsByDay[day].orEmpty()
                                    CalendarDayCell(
                                        day = day,
                                        isSelected = day == selectedDay,
                                        isToday = monthState.year == today.year &&
                                            monthState.monthValue == today.monthValue &&
                                            day == today.dayOfMonth,
                                        hasWatermark = hasWatermark,
                                        dayEvents = dayEvents,
                                        indicatorMode = indicatorMode,
                                        themePreset = themePreset,
                                        onClick = { onSelectDay(day) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(60.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    hasWatermark: Boolean,
    dayEvents: List<ScheduleItem>,
    indicatorMode: CalendarIndicatorMode,
    themePreset: ThemePreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasEvents = dayEvents.isNotEmpty()
    val isSpecial = dayEvents.any { it.category.isSpecial }

    val bgColor = when {
        isSelected -> themePreset.activeDayColor
        hasEvents -> if (hasWatermark) themePreset.softPillBg.copy(alpha = 0.80f) else themePreset.softPillBg
        isToday -> themePreset.softPillBg.copy(alpha = 0.72f)
        else -> if (hasWatermark) Slate50.copy(alpha = 0.68f) else Slate50
    }
    val textColor = when {
        isSelected -> Color.White
        isToday -> themePreset.softPillText
        else -> Slate800
    }
    val border = when {
        !isSelected && isToday -> BorderStroke(1.5.dp, themePreset.activeDayColor)
        !isSelected && hasEvents -> BorderStroke(1.dp, themePreset.softPillBorder)
        else -> null
    }

    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = border,
            shadowElevation = if (isSelected) 4.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = day.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor
                )
                if (hasEvents) {
                    Spacer(modifier = Modifier.height(2.dp))
                    if (indicatorMode == CalendarIndicatorMode.STICKER_EMOJI) {
                        val emojiSize = if (dayEvents.size == 1) 16.sp else 13.sp
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            dayEvents.take(2).forEach { event ->
                                Text(text = event.category.emoji, fontSize = emojiSize)
                            }
                            if (dayEvents.size > 2) {
                                Text(
                                    text = "+${dayEvents.size - 2}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textColor
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            dayEvents.take(3).forEach { event ->
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else event.category.barColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isSpecial) {
            Text(
                text = "👑",
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-4).dp)
            )
        }
    }
}

@Composable
fun StickyNotesCarousel(
    notes: List<StickyNote>,
    selectedDay: Int,
    currentMonth: Int,
    onPinNote: (Long) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "📌 Ghi chú trong tháng (Chưa chốt ngày)",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Slate700,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (notes.isEmpty()) {
            Text(
                text = "Không có ghi chú chưa chốt ngày trong tháng này.",
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                color = Slate400,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    val palette = StickyNoteColor.at(note.colorIndex)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.bgColor,
                        border = BorderStroke(1.dp, palette.borderColor),
                        modifier = Modifier.width(192.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${note.category.emoji} ${note.category.shortLabel}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textColor.copy(alpha = 0.8f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Xoá ghi chú",
                                    tint = palette.textColor.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onDeleteNote(note.id) }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = note.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textColor,
                                lineHeight = 16.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Ghim vào ngày $selectedDay/$currentMonth →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textDecoration = TextDecoration.Underline,
                                color = palette.textColor,
                                modifier = Modifier.clickable { onPinNote(note.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayAgendaSection(
    selectedDay: Int,
    currentMonth: Int,
    daySchedules: List<ScheduleItem>,
    themePreset: ThemePreset,
    onToggleDone: (Long) -> Unit,
    onEditItem: (ScheduleItem) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val dayStr = selectedDay.toString().padStart(2, '0')
        val monthStr = currentMonth.toString().padStart(2, '0')
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = "Lịch trình ngày $dayStr/$monthStr",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate800
            )
            Text(
                text = "${daySchedules.size} hoạt động được ghi chú",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Slate400
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = Pair(selectedDay, daySchedules),
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "agenda_transition"
        ) { (_, items) ->
            if (items.isEmpty()) {
                EmptyDayAgendaCard()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { item ->
                        AgendaItemCard(
                            item = item,
                            themePreset = themePreset,
                            onToggleDone = { onToggleDone(item.id) },
                            onClick = { onEditItem(item) },
                            onDelete = { onDeleteItem(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDayAgendaCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.85f))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = Slate200,
                style = Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                ),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "🗓️", fontSize = 26.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Chưa có lịch trình nào trong ngày này",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Slate500
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Bấm \"+ Thêm lịch\" để ghi chú hoạt động của BMY 🍍",
                fontSize = 11.sp,
                color = Slate400,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AgendaItemCard(
    item: ScheduleItem,
    themePreset: ThemePreset,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var sparkleTrigger by remember { mutableStateOf(0) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate100),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.done) 0.72f else 1f)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(item.category.barColor)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = item.category.pillBg,
                            border = BorderStroke(1.dp, item.category.pillBorder)
                        ) {
                            Text(
                                text = "${item.category.emoji} ${item.category.label}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = item.category.pillText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "• ${item.day.toString().padStart(2, '0')}/${item.month.toString().padStart(2, '0')}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate400
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = item.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.done) Slate400 else Slate800,
                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                    )

                    if (item.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.note,
                            fontSize = 11.sp,
                            color = Slate500,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            if (!item.done) sparkleTrigger++
                            onToggleDone()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.done) Color(0xFF10B981) else Color.White,
                        border = BorderStroke(
                            1.5.dp,
                            if (item.done) Color(0xFF10B981) else themePreset.softPillBorder
                        ),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Đánh dấu hoàn thành",
                                tint = if (item.done) Color.White else Slate400,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Xoá lịch",
                            tint = Slate400,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (sparkleTrigger > 0) {
                SparkleBurstOverlay(
                    trigger = sparkleTrigger,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 24.dp, top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SparkleBurstOverlay(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    if (progress.value < 1f) {
        val emojis = listOf("✨", "💖", "🌟", "🎉")
        Row(
            modifier = modifier
                .offset(y = (-26 * progress.value).dp)
                .alpha(1f - progress.value),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            emojis.forEach { em ->
                Text(text = em, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun CutePineappleIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left & right mint crown leaves
        val leftLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.34f)
            cubicTo(w * 0.36f, h * 0.22f, w * 0.22f, h * 0.20f, w * 0.24f, h * 0.28f)
            cubicTo(w * 0.28f, h * 0.34f, w * 0.40f, h * 0.36f, w * 0.50f, h * 0.36f)
            close()
        }
        drawPath(leftLeaf, color = Color(0xFF059669))

        val rightLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.34f)
            cubicTo(w * 0.64f, h * 0.22f, w * 0.78f, h * 0.20f, w * 0.76f, h * 0.28f)
            cubicTo(w * 0.72f, h * 0.34f, w * 0.60f, h * 0.36f, w * 0.50f, h * 0.36f)
            close()
        }
        drawPath(rightLeaf, color = Color(0xFF059669))

        // Center hero leaf
        val centerLeaf = Path().apply {
            moveTo(w * 0.50f, h * 0.36f)
            cubicTo(w * 0.40f, h * 0.18f, w * 0.45f, h * 0.06f, w * 0.50f, h * 0.06f)
            cubicTo(w * 0.55f, h * 0.06f, w * 0.60f, h * 0.18f, w * 0.50f, h * 0.36f)
            close()
        }
        drawPath(
            centerLeaf,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF34D399), Color(0xFF10B981))
            )
        )

        // Pineapple plump body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFDE047), Color(0xFFFBBF24), Color(0xFFF59E0B)),
                start = Offset(w * 0.25f, h * 0.30f),
                end = Offset(w * 0.78f, h * 0.94f)
            ),
            topLeft = Offset(w * 0.20f, h * 0.31f),
            size = Size(w * 0.60f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
        )

        // Soft glossy highlight
        drawRoundRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(w * 0.27f, h * 0.38f),
            size = Size(w * 0.11f, h * 0.24f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Cute kawaii eyes
        drawCircle(
            color = Color(0xFF1E293B),
            radius = w * 0.045f,
            center = Offset(w * 0.39f, h * 0.59f)
        )
        drawCircle(
            color = Color(0xFF1E293B),
            radius = w * 0.045f,
            center = Offset(w * 0.61f, h * 0.59f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.016f,
            center = Offset(w * 0.38f, h * 0.575f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.016f,
            center = Offset(w * 0.60f, h * 0.575f)
        )

        // Rosy cheeks
        drawOval(
            color = Color(0xFFFB7185).copy(alpha = 0.8f),
            topLeft = Offset(w * 0.28f, h * 0.64f),
            size = Size(w * 0.11f, h * 0.065f)
        )
        drawOval(
            color = Color(0xFFFB7185).copy(alpha = 0.8f),
            topLeft = Offset(w * 0.61f, h * 0.64f),
            size = Size(w * 0.11f, h * 0.065f)
        )

        // Tiny happy smile
        val smile = Path().apply {
            moveTo(w * 0.45f, h * 0.66f)
            quadraticTo(w * 0.50f, h * 0.72f, w * 0.55f, h * 0.66f)
        }
        drawPath(
            smile,
            color = Color(0xFF1E293B),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )
    }
}
