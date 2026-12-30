package com.wangzan101.mika.core.cap.roku

import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.InetSocketAddress

class RokuEcpTest {
    @Test fun sendsCommandsAndReportsRefusal() {
        val seen = mutableListOf<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { x ->
            seen += x.requestMethod + " " + x.requestURI
            val refused = x.requestURI.path.endsWith("PowerOff")
            val body = if (x.requestURI.path == "/query/apps") """<apps><app id="837" version="1">YouTube</app></apps>""" else ""
            x.sendResponseHeaders(if (refused) 403 else 200, body.length.toLong().takeIf { it > 0 } ?: -1)
            x.responseBody.use { it.write(body.toByteArray()) }
        }
        server.start()
        try {
            val d = RokuDevice("s", "TV", "127.0.0.1", server.address.port)
            val ecp = RokuEcp()
            assertEquals(listOf(RokuApp("837", "YouTube")), ecp.apps(d))
            ecp.launch(d, "837", "abc", "live")
            ecp.type(d, "a b")
            assertEquals("blocked", runCatching { ecp.keypress(d, "PowerOff") }.exceptionOrNull().let { (it as RokuError).code })
            assertEquals("POST /launch/837?contentId=abc&mediaType=live", seen[1])
            assertEquals("POST /keypress/Lit_%20", seen[3])
        } finally {
            server.stop(0)
        }
    }

    @Test fun ignoresRepliesFromOutsideTheLocalNetwork() {
        assertEquals("192.168.1.5" to 8060, RokuEcp.parseLocation("HTTP/1.1 200 OK\r\nLOCATION: http://192.168.1.5:8060/\r\n"))
        assertEquals(null, RokuEcp.parseLocation("LOCATION: http://8.8.8.8:8060/"))
    }
}
