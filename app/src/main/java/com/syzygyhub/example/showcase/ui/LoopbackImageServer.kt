package com.syzygyhub.example.showcase.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

private const val SIDE = 120
private const val DECLARED_TOO_LARGE = 11 * 1024 * 1024

/** An image server inside the app: a picture, a picture that claims to be 11 MB, and 404 for the rest. */
internal class LoopbackImageServer : AutoCloseable {
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    val base = "http://127.0.0.1:${server.localPort}"

    init {
        thread(isDaemon = true, name = "demo-images") {
            while (!server.isClosed) {
                val socket =
                    try {
                        server.accept()
                    } catch (e: IOException) {
                        break
                    }
                thread(isDaemon = true) { serve(socket) }
            }
        }
    }

    private fun serve(socket: Socket) {
        try {
            socket.use {
                val reader = it.getInputStream().bufferedReader()
                val path = reader.readLine()?.split(' ')?.getOrNull(1) ?: return
                while (!reader.readLine().isNullOrEmpty()) Unit
                reply(path, it.getOutputStream())
            }
        } catch (e: IOException) {
            // The app hung up, as it does when it refuses a picture.
        }
    }

    private fun reply(
        path: String,
        out: OutputStream,
    ) {
        when (path) {
            "/picture.png" -> {
                val picture = picture()
                out.head("200 OK", picture.size)
                out.write(picture)
            }
            "/huge.png" -> out.head("200 OK", DECLARED_TOO_LARGE)
            else -> out.head("404 Not Found", 0)
        }
        out.flush()
    }

    private fun OutputStream.head(
        status: String,
        length: Int,
    ) = write("HTTP/1.1 $status\r\nContent-Length: $length\r\nConnection: close\r\n\r\n".toByteArray())

    private fun picture(): ByteArray {
        val bitmap = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(91, 82, 196))
        canvas.drawCircle(SIDE / 2f, SIDE / 2f, SIDE / 3f, Paint().apply { color = Color.WHITE })
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    override fun close() = server.close()
}
