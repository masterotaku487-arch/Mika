package com.wangzan101.mika.core.cap.roku

import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder

/** 局域网里的一台 Roku。[id] 是序列号,换了 IP 也认得出。 */
data class RokuDevice(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = RokuEcp.PORT,
    val model: String = "",
    val isTv: Boolean = false,
    val software: String = "",
    /** ecp-setting-mode:enabled / permissive / limited / disabled;老系统不报时为空。 */
    val controlMode: String = "",
)

data class RokuApp(val id: String, val name: String)

/** [code] 给模型看:blocked(电视设置拒绝)、unreachable、unsupported、http。 */
class RokuError(val code: String, message: String) : IOException(message)

/**
 * Roku 官方的本地控制协议(External Control Protocol,TCP 8060)和 SSDP 发现。只用 JDK,阻塞调用,调用方放到 IO 线程。
 * 只连本机网络里的地址。
 */
class RokuEcp(private val connectTimeoutMs: Int = 3_000, private val readTimeoutMs: Int = 5_000) {

    fun discover(waitMs: Int = 3_000): List<RokuDevice> {
        val locations = java.util.Collections.synchronizedSet(LinkedHashSet<Pair<String, Int>>())
        val addresses = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { runCatching { it.isUp && !it.isLoopback && !it.isPointToPoint }.getOrDefault(false) }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>().filter { it.isSiteLocalAddress }
        }.getOrDefault(emptyList())
        val request = ("M-SEARCH * HTTP/1.1\r\nHost: 239.255.255.250:1900\r\nMan: \"ssdp:discover\"\r\n" +
            "ST: roku:ecp\r\nMX: 2\r\n\r\n").toByteArray()
        // 每个局域网地址各发各收,手机同时开着移动数据时也走 Wi-Fi
        val threads = addresses.ifEmpty { listOf<InetAddress?>(null) }.map { local ->
            Thread {
                runCatching {
                    DatagramSocket(InetSocketAddress(local, 0)).use { socket ->
                        val target = InetSocketAddress("239.255.255.250", 1900)
                        repeat(2) { socket.send(DatagramPacket(request, request.size, target)) }
                        val end = System.currentTimeMillis() + waitMs
                        val buffer = ByteArray(2048)
                        while (true) {
                            val left = (end - System.currentTimeMillis()).toInt()
                            if (left <= 0) break
                            socket.soTimeout = left
                            val packet = DatagramPacket(buffer, buffer.size)
                            try { socket.receive(packet) } catch (_: SocketTimeoutException) { break }
                            parseLocation(String(packet.data, 0, packet.length))?.let(locations::add)
                        }
                    }
                }
            }.apply { start() }
        }
        threads.forEach { it.join(waitMs + 1_000L) }
        return locations.toList().mapNotNull { (host, port) -> runCatching { deviceInfo(host, port) }.getOrNull() }.distinctBy { it.id }
    }

    fun deviceInfo(host: String, port: Int = PORT): RokuDevice {
        val xml = request("GET", host, port, "/query/device-info")
        val serial = tag(xml, "serial-number") ?: tag(xml, "device-id") ?: throw RokuError("unsupported", "$host is not a Roku")
        return RokuDevice(
            id = serial,
            name = tag(xml, "user-device-name") ?: tag(xml, "friendly-device-name") ?: tag(xml, "model-name") ?: "Roku",
            host = host, port = port,
            model = tag(xml, "model-name").orEmpty(),
            isTv = tag(xml, "is-tv") == "true",
            software = tag(xml, "software-version").orEmpty(),
            controlMode = tag(xml, "ecp-setting-mode").orEmpty(),
        )
    }

    fun apps(d: RokuDevice): List<RokuApp> = APP.findAll(request("GET", d.host, d.port, "/query/apps"))
        .map { RokuApp(it.groupValues[1], unescape(it.groupValues[2])) }.toList()

    fun activeApp(d: RokuDevice): String =
        ACTIVE.find(request("GET", d.host, d.port, "/query/active-app"))?.groupValues?.get(1)?.let(::unescape).orEmpty()

    /** 播放状态:play、pause、close、none……读不到为空。 */
    fun playerState(d: RokuDevice): String = runCatching {
        PLAYER.find(request("GET", d.host, d.port, "/query/media-player"))?.groupValues?.get(1)
    }.getOrNull().orEmpty()

    fun keypress(d: RokuDevice, key: String) {
        request("POST", d.host, d.port, "/keypress/" + encode(key))
    }

    /** 往电视当前的输入框里打字。 */
    fun type(d: RokuDevice, text: String) {
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            keypress(d, "Lit_" + String(Character.toChars(cp)))
            i += Character.charCount(cp)
        }
    }

    fun launch(d: RokuDevice, appId: String, contentId: String? = null, mediaType: String? = null) {
        val query = listOfNotNull(contentId?.let { "contentId=" + encode(it) }, mediaType?.let { "mediaType=" + encode(it) })
        val suffix = if (query.isEmpty()) "" else query.joinToString("&", "?")
        request("POST", d.host, d.port, "/launch/" + encode(appId) + suffix)
    }

    /** 系统搜索。新版系统可能已经去掉这个接口,那时报 unsupported。 */
    fun search(d: RokuDevice, keyword: String, providerId: String?) {
        val provider = providerId?.let { "&provider-id=" + encode(it) }.orEmpty()
        request("POST", d.host, d.port, "/search/browse?keyword=" + encode(keyword) + provider + "&launch=true&match-any=true")
    }

    private fun request(method: String, host: String, port: Int, path: String): String {
        if (!isLanHost(host)) throw RokuError("unsupported", "$host is not a local network address")
        val c = URL("http", host, port, path).openConnection(Proxy.NO_PROXY) as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = connectTimeoutMs
            c.readTimeout = readTimeoutMs
            c.instanceFollowRedirects = false
            if (method == "POST") {
                c.doOutput = true
                c.setFixedLengthStreamingMode(0)
                c.outputStream.close()
            }
            val status = c.responseCode
            if (status == 401 || status == 403) throw RokuError(
                "blocked",
                "The TV refused the command (HTTP $status). On the TV: Settings > System > Advanced system settings > " +
                    "Control by mobile apps > Network access > Enabled (or Permissive).",
            )
            if (status == 404 || status == 410 || status == 501) throw RokuError("unsupported", "This Roku does not support $path (HTTP $status)")
            if (status !in 200..299) throw RokuError("http", "The TV answered HTTP $status")
            return c.inputStream.bufferedReader().use { it.readText() }
        } catch (e: RokuError) {
            throw e
        } catch (e: IOException) {
            throw RokuError("unreachable", "Could not reach the TV at $host. Check that it is on and on the same Wi-Fi. ${e.message.orEmpty()}")
        } finally {
            c.disconnect()
        }
    }

    companion object {
        const val PORT = 8060

        private val APP = Regex("""<app\s[^>]*?\bid="([^"]+)"[^>]*>([^<]*)</app>""")
        private val ACTIVE = Regex("""<app[^>]*>([^<]*)</app>""")
        private val PLAYER = Regex("""<player[^>]*?\bstate="([^"]+)"""")

        private fun tag(xml: String, name: String): String? =
            Regex("<$name>([^<]*)</$name>").find(xml)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }?.let(::unescape)

        private fun unescape(s: String) = s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
            .replace("&apos;", "'").replace("&amp;", "&")

        private fun encode(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

        /** 只认 IPv4 私有网段和回环(测试用)。不做域名解析。 */
        fun isLanHost(host: String): Boolean {
            val p = host.split('.').map { it.toIntOrNull() ?: return false }
            if (p.size != 4 || p.any { it !in 0..255 }) return false
            return p[0] == 10 || p[0] == 127 || (p[0] == 172 && p[1] in 16..31) || (p[0] == 192 && p[1] == 168) ||
                (p[0] == 169 && p[1] == 254)
        }

        /** SSDP 回复里的 LOCATION;不是局域网地址的不要。 */
        fun parseLocation(reply: String): Pair<String, Int>? {
            val line = reply.lineSequence().firstOrNull { it.startsWith("location:", ignoreCase = true) } ?: return null
            val url = runCatching { URL(line.substringAfter(':').trim()) }.getOrNull() ?: return null
            return if (isLanHost(url.host)) url.host to (if (url.port > 0) url.port else PORT) else null
        }
    }
}
