package com.wangzan101.mika.core.cap.roku

/** 主人确认过的那台电视,由 App 存下;确认框的文字也由 App 按界面语言给。 */
interface RokuPort {
    fun saved(): RokuDevice?

    fun save(device: RokuDevice?)

    fun confirmPrompt(device: RokuDevice): String

    val confirmYes: String

    val confirmNo: String

    val ecp: RokuEcp get() = RokuEcp()
}
