package com.wangzan101.mika.core.cap.roku

import com.wangzan101.mika.core.prompt.Prompts
import com.wangzan101.mika.core.tool.AgentTool
import com.wangzan101.mika.core.tool.ArgError
import com.wangzan101.mika.core.tool.Args
import com.wangzan101.mika.core.tool.Risk
import com.wangzan101.mika.core.tool.ToolContext
import com.wangzan101.mika.core.tool.ToolDef
import com.wangzan101.mika.core.tool.ToolExecution
import com.wangzan101.mika.core.tool.Verb
import com.wangzan101.mika.core.tool.fail
import com.wangzan101.mika.core.tool.int
import com.wangzan101.mika.core.tool.ok
import com.wangzan101.mika.core.tool.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal object RokuGroup {
    val tools: List<AgentTool> get() = listOf(RokuDevices, RokuConnect, RokuControl)
}

private fun ToolContext.roku(): RokuPort = checkNotNull(this[RokuCapability.KEY])

private fun RokuDevice.json(): JsonObject = buildJsonObject {
    put("id", id); put("name", name); put("ip", host); put("model", model); put("is_tv", isTv)
    put("software", software)
    if (controlMode.isNotEmpty()) put("control_by_mobile_apps", controlMode)
}

private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

private suspend fun guarded(block: suspend () -> ToolExecution): ToolExecution = try {
    block()
} catch (e: RokuError) {
    fail(e.code, e.message.orEmpty())
}

internal object RokuDevices : AgentTool {
    override val verb = Verb.RokuDevices
    override val capability get() = RokuCapability.ROKU
    override val label = "查找电视"
    override val risk = Risk.Read
    override val offScreen = true
    override val def = ToolDef("roku_devices", Prompts.tool("roku_devices"))

    override suspend fun execute(a: Args, ctx: ToolContext): ToolExecution = guarded {
        val port = ctx.roku()
        val found = io { port.ecp.discover() }
        ok {
            put("devices", JsonArray(found.map { it.json() }))
            port.saved()?.let { put("authorized", it.json()) }
            if (found.isEmpty()) put("hint", "No Roku found. The phone must be on the same Wi-Fi as the TV. The user can give the TV IP (Settings > Network > About on the TV).")
        }
    }
}

internal object RokuConnect : AgentTool {
    override val verb = Verb.RokuConnect
    // 等主人点确认,外层不套单步总时限
    override val boundedInside = true
    override val capability get() = RokuCapability.ROKU
    override val label = "连接电视"
    override val risk = Risk.Write
    override val offScreen = true
    override val def = ToolDef(
        "roku_connect", Prompts.tool("roku_connect"),
        mapOf(
            "ip" to str("IPv4 address of the TV, from roku_devices or given by the user."),
            "forget" to str("Set to yes to remove the authorized TV instead.", listOf("yes")),
        ),
    )

    override suspend fun execute(a: Args, ctx: ToolContext): ToolExecution = guarded {
        val port = ctx.roku()
        if (a.str("forget") == "yes") {
            port.save(null)
            return@guarded ok { put("forgotten", true) }
        }
        val ip = a.str("ip", max = 45)?.trim() ?: throw ArgError("ip", "required")
        val device = io { port.ecp.deviceInfo(ip) }
        val answer = ctx.ask?.awaitAnswer(port.confirmPrompt(device), listOf(port.confirmYes, port.confirmNo))
        if (answer?.trim() != port.confirmYes) return@guarded fail("not_confirmed", "The user did not confirm this TV. Do not retry unless they ask.")
        port.save(device)
        ok { put("authorized", device.json()) }
    }
}

internal object RokuControl : AgentTool {
    private val ACTIONS = listOf("key", "pause", "resume", "launch", "search", "type", "apps", "status")
    private val KEYS = listOf(
        "Home", "Back", "Select", "Up", "Down", "Left", "Right", "Play", "Rev", "Fwd", "InstantReplay", "Info",
        "Backspace", "Enter", "VolumeUp", "VolumeDown", "VolumeMute", "ChannelUp", "ChannelDown", "PowerOn", "PowerOff",
    )
    private val TV_ONLY = setOf("VolumeUp", "VolumeDown", "VolumeMute", "ChannelUp", "ChannelDown")

    override val verb = Verb.RokuControl
    override val capability get() = RokuCapability.ROKU
    override val label = "控制电视"
    override val risk = Risk.Write
    override val offScreen = true
    override val def = ToolDef(
        "roku_control", Prompts.tool("roku_control"),
        mapOf(
            "action" to str("What to do.", ACTIONS),
            "key" to str("Remote key, for action key.", KEYS),
            "times" to int("How many times to press the key, default 1.", 1, 20),
            "app" to str("App name or id, for launch and search (for example YouTube)."),
            "content_id" to str("Content id to open inside the app, for launch (for YouTube, the video id)."),
            "media_type" to str("Media type of content_id.", listOf("movie", "series", "episode", "live", "video")),
            "text" to str("Words for search or type."),
        ),
        listOf("action"),
    )

    override suspend fun execute(a: Args, ctx: ToolContext): ToolExecution = guarded {
        val port = ctx.roku()
        var device = port.saved()
            ?: return@guarded fail("not_connected", "No TV is authorized yet. Call roku_devices, then roku_connect.")
        val ecp = port.ecp
        // 电视换了 IP:按序列号重新找一次,只在读设备信息失败时做,不会重复发命令
        val alive = io { runCatching { ecp.deviceInfo(device.host, device.port) }.getOrNull() }
        if (alive?.id != device.id) {
            device = io { ecp.discover() }.firstOrNull { it.id == device.id }
                ?: return@guarded fail("unreachable", "The TV ${device.name} is not answering. It may be off or on another network.")
            port.save(device)
        }
        val d = device
        when (a.str("action")) {
            "key" -> {
                val key = a.str("key")?.takeIf { it in KEYS } ?: throw ArgError("key", "must be one of ${KEYS.joinToString()}")
                if (key in TV_ONLY && !d.isTv) return@guarded fail("unsupported", "$key works only on Roku TVs.")
                val times = a.int("times", 1, 20) ?: 1
                repeat(times) {
                    if (it > 0) delay(150)
                    io { ecp.keypress(d, key) }
                }
                ok { put("sent", key); put("times", times) }
            }
            "pause", "resume" -> {
                val want = if (a.str("action") == "pause") "pause" else "play"
                val state = io { ecp.playerState(d) }
                // Play 键是开关:已经是想要的状态就不按
                if (state == want) return@guarded ok { put("already", state) }
                io { ecp.keypress(d, "Play") }
                ok { put("sent", "Play"); put("state_before", state.ifEmpty { "unknown" }) }
            }
            "launch" -> {
                val app = findApp(ecp, d, a.str("app") ?: throw ArgError("app", "required"))
                    ?: return@guarded fail("app_not_found", "That app is not installed on the TV. Use action apps to list them.")
                io { ecp.launch(d, app.id, a.str("content_id", max = 200), a.str("media_type")) }
                ok { put("launched", app.name) }
            }
            "search" -> {
                val text = a.str("text", max = 100) ?: throw ArgError("text", "required")
                val app = a.str("app")?.let { findApp(ecp, d, it) }
                io { ecp.search(d, text, app?.id) }
                ok { put("search_sent", text); put("note", "The TV accepted the request; what it shows depends on its software.") }
            }
            "type" -> {
                val text = a.str("text", max = 100) ?: throw ArgError("text", "required")
                io { ecp.type(d, text) }
                ok { put("typed", text) }
            }
            "apps" -> {
                val apps = io { ecp.apps(d) }
                ok { put("apps", JsonArray(apps.map { buildJsonObject { put("id", it.id); put("name", it.name) } })) }
            }
            "status" -> {
                val active = io { ecp.activeApp(d) }
                val state = io { ecp.playerState(d) }
                ok { put("device", d.json()); put("active_app", active); put("player", state) }
            }
            else -> throw ArgError("action", "must be one of ${ACTIONS.joinToString()}")
        }
    }

    private suspend fun findApp(ecp: RokuEcp, d: RokuDevice, query: String): RokuApp? {
        val apps = io { ecp.apps(d) }
        val q = query.trim()
        return apps.firstOrNull { it.id == q || it.name.equals(q, ignoreCase = true) }
            ?: apps.firstOrNull { it.name.contains(q, ignoreCase = true) }
    }
}
