package com.wangzan101.mika.settings

/**
 * 主题色:默认黑白([Mono]),另有整套红色主题([Red]),和深浅色([ThemeMode])任意搭配。
 * 其余几种只换强调色(主按钮、选中、开关、用户消息、链接)。各色的取值见 `ui/theme/Colors.kt` 的 `palette`。
 */
enum class ThemeAccent {
    Mono, Red, Blue, Indigo, Purple, Pink, Teal, Graphite;

    companion object {
        fun parse(s: String?): ThemeAccent = entries.firstOrNull { it.name == s } ?: Mono
    }
}
