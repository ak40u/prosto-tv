package pro.volkov.prostotv.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.Executors

/**
 * Tiny zero-dependency HTTP server so the user can configure a custom M3U / EPG URL
 * from their phone browser without typing URLs on a TV remote.
 */
class WebConfigServer(
    private val prefs: Prefs,
    private val onConfigUpdated: () -> Unit,
    val port: Int = 8080
) {
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newCachedThreadPool()
    @Volatile
    private var running = false

    fun start(): String {
        if (!running) {
            running = true
            executor.execute {
                try {
                    val ss = ServerSocket(port)
                    serverSocket = ss
                    while (running) {
                        val client = ss.accept()
                        executor.execute { handleClient(client) }
                    }
                } catch (_: Exception) {
                }
            }
        }
        val ip = getLocalIpAddress() ?: "192.168.1.81"
        return "http://$ip:$port"
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0) ?: "GET"

            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            var savedNotice = ""
            if (method.equals("POST", ignoreCase = true) && contentLength in 1..16384) {
                val buf = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = reader.read(buf, read, contentLength - read)
                    if (n <= 0) break
                    read += n
                }
                val body = String(buf, 0, read)
                val params = parseForm(body)
                prefs.customM3uUrl = params["m3u"] ?: ""
                prefs.customEpgUrl = params["epg"] ?: Prefs.DEFAULT_EPG_URL
                prefs.autoPlayLastChannel = params["autoplay"] == "on"
                prefs.useExternalVlc = params["vlc"] == "on"
                onConfigUpdated()
                savedNotice = "<div class='ok'>Настройки сохранены! Каналы и EPG обновляются на ТВ.</div>"
            }

            val html = buildHtml(savedNotice)
            val bytes = html.toByteArray(Charsets.UTF_8)
            val response = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: text/html; charset=utf-8\r\n")
                append("Content-Length: ${bytes.size}\r\n")
                append("Connection: close\r\n\r\n")
            }
            val out = s.getOutputStream()
            out.write(response.toByteArray(Charsets.US_ASCII))
            out.write(bytes)
            out.flush()
        }
    }

    private fun parseForm(body: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        body.split("&").forEach { pair ->
            val kv = pair.split("=", limit = 2)
            if (kv.size == 2) {
                val k = URLDecoder.decode(kv[0], "UTF-8")
                val v = URLDecoder.decode(kv[1], "UTF-8")
                map[k] = v
            }
        }
        return map
    }

    private fun buildHtml(notice: String): String {
        val m3u = escapeHtml(prefs.customM3uUrl)
        val epg = escapeHtml(prefs.customEpgUrl)
        val autoChecked = if (prefs.autoPlayLastChannel) "checked" else ""
        val vlcChecked = if (prefs.useExternalVlc) "checked" else ""
        return """
            <!doctype html>
            <html lang="ru"><head>
            <meta charset="utf-8"/>
            <meta name="viewport" content="width=device-width,initial-scale=1"/>
            <title>Просто ТВ — Настройки</title>
            <style>
              body{font-family:-apple-system,sans-serif;background:#0f172a;color:#e2e8f0;max-width:560px;margin:24px auto;padding:0 16px}
              h1{font-size:22px;margin-bottom:8px}
              p{color:#94a3b8;font-size:14px}
              label{display:block;margin-top:16px;font-size:14px;color:#cbd5e1}
              input[type=text]{width:100%;box-sizing:border-box;padding:10px 12px;margin-top:6px;border-radius:8px;border:1px solid #334155;background:#1e293b;color:#fff;font-size:15px}
              .chk{display:flex;align-items:center;gap:10px;margin-top:14px}
              button{margin-top:20px;width:100%;padding:12px;border:0;border-radius:10px;background:#3b82f6;color:#fff;font-size:16px;font-weight:600;cursor:pointer}
              .ok{background:#14532d;border:1px solid #22c55e;padding:10px 12px;border-radius:8px;margin-bottom:14px;color:#dcfce7}
            </style></head><body>
            <h1>Просто ТВ — Настройки с телефона</h1>
            <p>Встроенные каналы (Первый, СТС, ТНТ, 2х2, музыкальные и др.) работают сразу. Здесь можно добавить свой M3U-плейлист.</p>
            $notice
            <form method="POST">
              <label>Дополнительный M3U плейлист (необязательно):
                <input type="text" name="m3u" value="$m3u" placeholder="https://example.com/playlist.m3u8"/>
              </label>
              <label>URL телепрограммы (XMLTV EPG):
                <input type="text" name="epg" value="$epg"/>
              </label>
              <label class="chk"><input type="checkbox" name="autoplay" $autoChecked/> Открывать последний канал при запуске</label>
              <label class="chk"><input type="checkbox" name="vlc" $vlcChecked/> Открывать потоки во внешнем плеере (VLC)</label>
              <button type="submit">Сохранить на ТВ</button>
            </form>
            </body></html>
        """.trimIndent()
    }

    private fun escapeHtml(s: String): String =
        s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;")

    private fun getLocalIpAddress(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
