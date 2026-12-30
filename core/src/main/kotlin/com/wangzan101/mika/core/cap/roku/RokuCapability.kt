package com.wangzan101.mika.core.cap.roku

import com.wangzan101.mika.core.capability.Capability
import com.wangzan101.mika.core.capability.CapabilityKey
import com.wangzan101.mika.core.capability.CapabilityStatus
import com.wangzan101.mika.core.capability.PromptEnv
import com.wangzan101.mika.core.tool.AgentTool
import com.wangzan101.mika.core.tool.ToolContext

/** 经局域网控制主人的 Roku 电视。 */
internal class RokuCapability(private val port: RokuPort) : Capability {
    override val id: String = ROKU

    override fun status(): CapabilityStatus = CapabilityStatus.Available

    override fun tools(): List<AgentTool> = RokuGroup.tools

    override fun sections(env: PromptEnv): List<String> = emptyList()

    override fun onTaskStart(ctx: ToolContext) {
        ctx[KEY] = port
    }

    companion object {
        const val ROKU = "roku"
        val KEY = CapabilityKey<RokuPort>(ROKU)
    }
}
