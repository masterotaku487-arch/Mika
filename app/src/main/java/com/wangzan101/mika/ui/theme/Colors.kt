package com.wangzan101.mika.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.wangzan101.mika.settings.ThemeAccent

/**
 * 界面用到的全部颜色。页面一律从 [MikaTheme.colors] 取,不写死色值。
 * 实色只用在强调(主按钮、选中、开关、用户消息)和状态(成功、需要你、出错);图标块一律中性。
 */
@Immutable
data class MikaColors(
    /** 页面背景。 */
    val bg: Color,
    /** 卡片、分组。 */
    val surface: Color,
    /** 浅填充:次按钮、分段控件底、代码块底。 */
    val fill: Color,
    /** 文字三级:正文、次要、辅助。 */
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    /** 正文与辅助之间:比正文淡一点点的字(插话收成小字后用它)。 */
    val inkSoft: Color,
    /** 分隔线。 */
    val hair: Color,
    /** 卡片描边。 */
    val edge: Color,
    val accent: Color,
    val accentSoft: Color,
    /** 强调色上的文字和图标。 */
    val onAccent: Color,
    val ok: Color,
    val okSoft: Color,
    /** 「需要你」:[warn] 用于文字,[warnSolid] 用于圆点、描边。 */
    val warn: Color,
    val warnSolid: Color,
    val warnSoft: Color,
    val bad: Color,
    val badSoft: Color,
    /** 图标块的底。 */
    val neutralSoft: Color,
    /** Mika 回答的底:比页面背景深一点点的灰,和用户的蓝色气泡区分开。 */
    val answer: Color,
    /** 灰色胶囊、关着的开关。 */
    val greySoft: Color,
    /** 悬浮玻璃(输入栏、浮在内容上的按钮)的底和描边。 */
    val glass: Color,
    val glassEdge: Color,
    /** 卡片阴影;深色下卡片只靠描边,为透明。 */
    val cardShadow: Color,
    /** 悬浮元素的阴影。 */
    val floatShadow: Color,
    /** 开关的圆钮。 */
    val thumb: Color,
    /**
     * 图表里分类的颜色(例如每家服务商一种),按固定的先后取;超出的归到 [seriesOther]。
     * 只给图形上色,文字一律用 ink 三级。
     */
    val series: List<Color>,
    val seriesOther: Color,
    /** 图表的网格线。 */
    val grid: Color,
    val isDark: Boolean,
    /** 聊天页 Mika 回答的实色底。 */
    val chatAnswer: Color,
    /** 简约列表页的页面底和分组底。 */
    val plainBg: Color,
    val plainSurface: Color,
) {
    /** 换一种强调色,其余不变;淡底的透明度和原来一样(浅色 10%、深色 16%)。 */
    fun withAccent(accent: Color, onAccent: Color) = copy(
        accent = accent, accentSoft = accent.copy(alpha = if (isDark) 0x29 / 255f else 0x1A / 255f), onAccent = onAccent,
    )

    /**
     * 聊天页用的颜色:浅色下页面是纯白,Mika 的回答是浅灰实色气泡,用户气泡是实色淡强调色;
     * 深色下回答是比页面亮一级的实色。实色不叠透明黑,避免发灰发脏。
     */
    fun forChat(): MikaColors = copy(
        bg = if (isDark) bg else surface,
        answer = chatAnswer,
        glass = if (isDark) glass else Color(0xF5FFFFFF),
    )

    /**
     * 简约列表页(设置、AI 电话)的配色:浅色页面上放纯白分组,分组不描边不投影。
     * 深色下页面最深,分组亮一级。
     */
    fun forPlainList(): MikaColors = copy(bg = plainBg, surface = plainSurface, edge = Color.Transparent, cardShadow = Color.Transparent)

    /** 用户气泡的底:淡强调色压成实色。 */
    val userBubble: Color
        get() = accent.copy(alpha = if (isDark) 0.24f else 0.09f).compositeOver(if (isDark) bg else surface)
}

val LightColors = MikaColors(
    bg = Color(0xFFF5F5F5),
    surface = Color(0xFFFFFFFF),
    fill = Color(0x0A000000),
    ink = Color(0xFF111111),
    ink2 = Color(0xFF5E5E5E),
    ink3 = Color(0xFF9A9A9A),
    inkSoft = Color(0xFF444444),
    hair = Color(0x12000000),
    edge = Color(0x0D000000),
    accent = Color(0xFF000000),
    accentSoft = Color(0x1A000000),
    onAccent = Color(0xFFFFFFFF),
    ok = Color(0xFF1F9D55),
    okSoft = Color(0x1F1F9D55),
    warn = Color(0xFFB86E00),
    warnSolid = Color(0xFFFF9F0A),
    warnSoft = Color(0x1FFF9F0A),
    bad = Color(0xFFE5483D),
    badSoft = Color(0x1AE5483D),
    neutralSoft = Color(0x0B000000),
    answer = Color(0x09000000),
    greySoft = Color(0x1F767680),
    glass = Color(0xB8FFFFFF),
    glassEdge = Color(0x0F000000),
    cardShadow = Color(0xFF000000),
    floatShadow = Color(0xFF000000),
    thumb = Color(0xFFFFFFFF),
    series = listOf(Color(0xFF2A78D6), Color(0xFFEB6834), Color(0xFF1BAF7A)),
    seriesOther = Color(0xFFB4B5BC),
    grid = Color(0x0F000000),
    isDark = false,
    chatAnswer = Color(0xFFF4F4F4),
    plainBg = Color(0xFFF2F2F2),
    plainSurface = Color(0xFFFFFFFF),
)

val DarkColors = MikaColors(
    bg = Color(0xFF000000),
    surface = Color(0xFF141414),
    fill = Color(0x0FFFFFFF),
    ink = Color(0xFFF5F5F5),
    ink2 = Color(0xFFA6A6A6),
    ink3 = Color(0xFF6E6E6E),
    inkSoft = Color(0xFFC8C8C8),
    hair = Color(0x14FFFFFF),
    edge = Color(0x0FFFFFFF),
    accent = Color(0xFFFFFFFF),
    accentSoft = Color(0x29FFFFFF),
    onAccent = Color(0xFF000000),
    ok = Color(0xFF3CCF7A),
    okSoft = Color(0x243CCF7A),
    warn = Color(0xFFFFB340),
    warnSolid = Color(0xFFFF9F0A),
    warnSoft = Color(0x29FF9F0A),
    bad = Color(0xFFFF6961),
    badSoft = Color(0x24FF6961),
    neutralSoft = Color(0x12FFFFFF),
    answer = Color(0x0DFFFFFF),
    greySoft = Color(0x38767680),
    glass = Color(0xB8141414),
    glassEdge = Color(0x14FFFFFF),
    cardShadow = Color.Transparent,
    floatShadow = Color(0xFF000000),
    thumb = Color(0xFFFFFFFF),
    series = listOf(Color(0xFF3987E5), Color(0xFFD95926), Color(0xFF199E70)),
    seriesOther = Color(0xFF5A5B62),
    grid = Color(0x12FFFFFF),
    isDark = true,
    chatAnswer = Color(0xFF1C1C1C),
    plainBg = Color(0xFF000000),
    plainSurface = Color(0xFF1C1C1C),
)

/** 红色主题:页面、卡片带一点红,强调色是红。 */
val RedLightColors = LightColors.copy(
    bg = Color(0xFFFFF4F4),
    ink = Color(0xFF1F1011),
    ink2 = Color(0xFF6B5456),
    ink3 = Color(0xFFA58F91),
    inkSoft = Color(0xFF4E393B),
    hair = Color(0x1F8E0B1F),
    edge = Color(0x148E0B1F),
    accent = Color(0xFFC8102E),
    accentSoft = Color(0x1AC8102E),
    chatAnswer = Color(0xFFFBECEE),
    plainBg = Color(0xFFFBEDEE),
)

val RedDarkColors = DarkColors.copy(
    bg = Color(0xFF12060A),
    surface = Color(0xFF210D12),
    ink = Color(0xFFF8EEEF),
    ink2 = Color(0xFFC0A3A7),
    ink3 = Color(0xFF85696D),
    inkSoft = Color(0xFFDCC8CA),
    hair = Color(0x24FF6B78),
    edge = Color(0x1AFF6B78),
    accent = Color(0xFFFF3B4E),
    accentSoft = Color(0x29FF3B4E),
    onAccent = Color(0xFFFFFFFF),
    glass = Color(0xB8210D12),
    chatAnswer = Color(0xFF261116),
    plainBg = Color(0xFF12060A),
    plainSurface = Color(0xFF241015),
)

/** 按深浅色和主题色取整套颜色。黑白就是 [LightColors] / [DarkColors];红色是整套红色主题;别的颜色只换强调色那三项。 */
fun palette(dark: Boolean, accent: ThemeAccent): MikaColors {
    val base = if (dark) DarkColors else LightColors
    return when (accent) {
        ThemeAccent.Mono -> base
        ThemeAccent.Red -> if (dark) RedDarkColors else RedLightColors
        else -> accentTone(accent, dark).let { (color, on) -> base.withAccent(color, on) }
    }
}

/**
 * 强调色在浅色 / 深色下的取值,和它上面的文字、图标色。
 * 文字的对比度不低于默认蓝色,和页面背景的对比度不低于 3:1(见 `AccentPaletteTest`)。
 */
fun accentTone(accent: ThemeAccent, dark: Boolean): Pair<Color, Color> = when (accent) {
    ThemeAccent.Mono -> (if (dark) DarkColors else LightColors).let { it.accent to it.onAccent }
    ThemeAccent.Red -> (if (dark) RedDarkColors else RedLightColors).let { it.accent to it.onAccent }
    ThemeAccent.Blue -> Color(if (dark) 0xFF3D97FF else 0xFF0A7CFF) to Color.White
    ThemeAccent.Indigo -> Color(if (dark) 0xFF7D7AFF else 0xFF5856D6) to Color.White
    ThemeAccent.Purple -> Color(if (dark) 0xFFBF5AF2 else 0xFF9B3FD9) to Color.White
    ThemeAccent.Pink -> Color(if (dark) 0xFFFF4F80 else 0xFFE0306A) to Color.White
    ThemeAccent.Teal -> Color(if (dark) 0xFF1E9E97 else 0xFF0A8F8A) to Color.White
    // 深色下的石墨是浅灰,上面配深色字
    ThemeAccent.Graphite -> if (dark) Color(0xFFE5E5EA) to Color(0xFF1C1C1E) else Color(0xFF3A3A3C) to Color.White
}

/** 没有包在 [MikaTheme] 里时(比如界面测试)按浅色。 */
val LocalMikaColors = staticCompositionLocalOf { LightColors }
