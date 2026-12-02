package com.bmy.schedule.model

import androidx.compose.ui.graphics.Color

enum class ThemePreset(
    val id: String,
    val displayName: String,
    val emoji: String,
    val bannerGradient: List<Color>,
    val fabGradient: List<Color>,
    val activeDayColor: Color,
    val activeDayShadow: Color,
    val softPillBg: Color,
    val softPillText: Color,
    val softPillBorder: Color
) {
    PEACH(
        id = "peach",
        displayName = "Dreamy Peach",
        emoji = "🌸",
        bannerGradient = listOf(Color(0xFFEC4899), Color(0xFFF43F5E), Color(0xFFFBBF24)),
        fabGradient = listOf(Color(0xFFEC4899), Color(0xFFF43F5E)),
        activeDayColor = Color(0xFFEC4899),
        activeDayShadow = Color(0xFFFBCFE8),
        softPillBg = Color(0xFFFDF2F8),
        softPillText = Color(0xFFBE185D),
        softPillBorder = Color(0xFFFBCFE8)
    ),
    BERRY(
        id = "berry",
        displayName = "Neon Berry",
        emoji = "💜",
        bannerGradient = listOf(Color(0xFF9333EA), Color(0xFFC026D3), Color(0xFFEC4899)),
        fabGradient = listOf(Color(0xFF9333EA), Color(0xFFC026D3)),
        activeDayColor = Color(0xFF9333EA),
        activeDayShadow = Color(0xFFE9D5FF),
        softPillBg = Color(0xFFFAF5FF),
        softPillText = Color(0xFF7E22CE),
        softPillBorder = Color(0xFFE9D5FF)
    ),
    MINT(
        id = "mint",
        displayName = "Mint Sky",
        emoji = "🧊",
        bannerGradient = listOf(Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFF0EA5E9)),
        fabGradient = listOf(Color(0xFF14B8A6), Color(0xFF0EA5E9)),
        activeDayColor = Color(0xFF0D9488),
        activeDayShadow = Color(0xFF99F6E4),
        softPillBg = Color(0xFFF0FDFA),
        softPillText = Color(0xFF0F766E),
        softPillBorder = Color(0xFF99F6E4)
    ),
    SUNSET(
        id = "sunset",
        displayName = "Golden Sunset",
        emoji = "🌅",
        bannerGradient = listOf(Color(0xFFF97316), Color(0xFFF59E0B), Color(0xFFF43F5E)),
        fabGradient = listOf(Color(0xFFF97316), Color(0xFFF59E0B)),
        activeDayColor = Color(0xFFF97316),
        activeDayShadow = Color(0xFFFED7AA),
        softPillBg = Color(0xFFFFF7ED),
        softPillText = Color(0xFFC2410C),
        softPillBorder = Color(0xFFFED7AA)
    );

    companion object {
        fun fromId(id: String?): ThemePreset =
            entries.firstOrNull { it.id == id } ?: PEACH
    }
}

enum class CategoryColorStyle(
    val id: String,
    val displayName: String,
    val barColor: Color,
    val pillBg: Color,
    val pillText: Color,
    val pillBorder: Color
) {
    PINK("pink", "Hồng", Color(0xFFEC4899), Color(0xFFFCE7F3), Color(0xFFBE185D), Color(0xFFFBCFE8)),
    PURPLE("purple", "Tím", Color(0xFFA855F7), Color(0xFFF3E8FF), Color(0xFF7E22CE), Color(0xFFE9D5FF)),
    AMBER("amber", "Vàng cam", Color(0xFFF59E0B), Color(0xFFFEF3C7), Color(0xFFB45309), Color(0xFFFDE68A)),
    SKY("sky", "Xanh dương", Color(0xFF0EA5E9), Color(0xFFE0F2FE), Color(0xFF0369A1), Color(0xFFBAE6FD)),
    ROSE("rose", "Đỏ hồng", Color(0xFFF43F5E), Color(0xFFFFE4E6), Color(0xFFBE123C), Color(0xFFFECDD3)),
    EMERALD("emerald", "Xanh lá", Color(0xFF10B981), Color(0xFFD1FAE5), Color(0xFF047857), Color(0xFFA7F3D0)),
    INDIGO("indigo", "Chàm", Color(0xFF6366F1), Color(0xFFE0E7FF), Color(0xFF4338CA), Color(0xFFC7D2FE)),
    TEAL("teal", "Ngọc", Color(0xFF14B8A6), Color(0xFFCCFBF1), Color(0xFF0F766E), Color(0xFF99F6E4));

    companion object {
        fun fromId(id: String?): CategoryColorStyle =
            entries.firstOrNull { it.id == id } ?: PINK
    }
}

data class ScheduleCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val emoji: String,
    val isSpecial: Boolean,
    val colorStyleId: String = CategoryColorStyle.PINK.id,
    val updatedAt: Long = 0L
) {
    private val style: CategoryColorStyle
        get() = CategoryColorStyle.fromId(colorStyleId)

    val barColor: Color get() = style.barColor
    val pillBg: Color get() = style.pillBg
    val pillText: Color get() = style.pillText
    val pillBorder: Color get() = style.pillBorder

    companion object {
        val CONCERT = ScheduleCategory(
            id = "concert",
            label = "Sự kiện / Fancon",
            shortLabel = "Sự kiện",
            emoji = "🎤",
            isSpecial = true,
            colorStyleId = CategoryColorStyle.PINK.id
        )
        val BROADCAST = ScheduleCategory(
            id = "broadcast",
            label = "Phát sóng",
            shortLabel = "Phát sóng",
            emoji = "📺",
            isSpecial = false,
            colorStyleId = CategoryColorStyle.PURPLE.id
        )
        val FILMING = ScheduleCategory(
            id = "filming",
            label = "Quay phim / Show",
            shortLabel = "Quay phim",
            emoji = "🎬",
            isSpecial = false,
            colorStyleId = CategoryColorStyle.AMBER.id
        )
        val MAGAZINE = ScheduleCategory(
            id = "magazine",
            label = "Tạp chí / Brand",
            shortLabel = "Tạp chí",
            emoji = "📸",
            isSpecial = false,
            colorStyleId = CategoryColorStyle.SKY.id
        )
        val BIRTHDAY = ScheduleCategory(
            id = "birthday",
            label = "Kỷ niệm / Sinh nhật",
            shortLabel = "Kỷ niệm",
            emoji = "🎂",
            isSpecial = true,
            colorStyleId = CategoryColorStyle.ROSE.id
        )
        val LIVE = ScheduleCategory(
            id = "live",
            label = "Livestream",
            shortLabel = "Livestream",
            emoji = "💌",
            isSpecial = false,
            colorStyleId = CategoryColorStyle.EMERALD.id
        )

        fun defaults(): List<ScheduleCategory> = listOf(
            CONCERT,
            BROADCAST,
            FILMING,
            MAGAZINE,
            BIRTHDAY,
            LIVE
        )

        fun fromId(
            id: String?,
            categories: List<ScheduleCategory> = defaults()
        ): ScheduleCategory =
            categories.firstOrNull { it.id == id }
                ?: defaults().firstOrNull { it.id == id }
                ?: categories.firstOrNull()
                ?: BROADCAST
    }
}

enum class CalendarIndicatorMode {
    STICKER_EMOJI,
    COLOR_DOTS
}

enum class CalendarBgScaleMode(
    val id: String,
    val label: String
) {
    FILL_HEIGHT("fill_height", "Theo dọc"),
    FILL_WIDTH("fill_width", "Theo ngang"),
    FIT("fit", "Vừa khung"),
    CROP("crop", "Lấp đầy");

    companion object {
        fun fromId(id: String?): CalendarBgScaleMode =
            entries.firstOrNull { it.id == id } ?: FILL_HEIGHT
    }
}

data class ScheduleItem(
    val id: Long,
    val day: Int,
    val month: Int,
    val year: Int,
    val category: ScheduleCategory,
    val title: String,
    val time: String,
    val note: String,
    val done: Boolean,
    val updatedAt: Long = id
)

data class StickyNote(
    val id: Long,
    val month: Int,
    val year: Int,
    val category: ScheduleCategory,
    val title: String,
    val colorIndex: Int
)

enum class StickyNoteColor(
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color
) {
    AMBER(Color(0xE6FEF3C7), Color(0xFFFDE68A), Color(0xFF78350F)),
    PINK(Color(0xE6FCE7F3), Color(0xFFFBCFE8), Color(0xFF831843)),
    EMERALD(Color(0xE6D1FAE5), Color(0xFFA7F3D0), Color(0xFF064E3B)),
    PURPLE(Color(0xE6F3E8FF), Color(0xFFE9D5FF), Color(0xFF581C87));

    companion object {
        fun at(index: Int): StickyNoteColor =
            entries[Math.floorMod(index, entries.size)]
    }
}
