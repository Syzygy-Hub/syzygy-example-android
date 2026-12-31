package com.syzygyhub.example.showcase.services

import java.io.DataInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

private const val HANDSHAKE_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
private const val OPCODE_CLOSE = 8
private const val OPCODE_PING = 9
private const val OPCODE_PONG = 10
private const val LENGTH_16_BITS = 126
private const val LENGTH_64_BITS = 127
private const val MAX_PAYLOAD = 65_535

/**
 * A WebSocket server inside the app that sends every message back. It listens on the
 * loopback address only, so nothing leaves the device. Small messages only.
 */
internal class LoopbackEchoServer : AutoCloseable {
    private val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
    private val connections = CopyOnWriteArrayList<Socket>()

    val url = "ws://127.0.0.1:${server.localPort}"

    init {
        thread(isDaemon = true, name = "echo-accept") {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                connections += socket
                thread(isDaemon = true, name = "echo-connection") { serve(socket) }
            }
        }
    }

    override fun close() {
        server.close()
        connections.forEach { it.close() }
    }

    private fun serve(socket: Socket) {
        try {
            socket.use {
                val input = DataInputStream(it.getInputStream().buffered())
                val output = it.getOutputStream()
                handshake(input, output)
                while (echo(input, output)) Unit
            }
        } catch (_: IOException) {
            // The client went away.
        } finally {
            connections -= socket
        }
    }

    private fun handshake(
        input: DataInputStream,
        output: OutputStream,
    ) {
        var key = ""
        while (true) {
            val line = readLine(input)
            if (line.isEmpty()) break
            if (line.startsWith("Sec-WebSocket-Key:", ignoreCase = true)) key = line.substringAfter(':').trim()
        }
        val digest = MessageDigest.getInstance("SHA-1").digest((key + HANDSHAKE_GUID).toByteArray())
        val accept = Base64.getEncoder().encodeToString(digest)
        output.write(
            (
                "HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n" +
                    "Sec-WebSocket-Accept: $accept\r\n\r\n"
            ).toByteArray(),
        )
        output.flush()
    }

    private fun readLine(input: DataInputStream): String {
        val line = StringBuilder()
        while (true) {
            val next = input.readByte().toInt().toChar()
            if (next == '\n') return line.toString().trimEnd('\r')
            line.append(next)
        }
    }

    /** Answers one frame; `false` after a close frame. */
    private fun echo(
        input: DataInputStream,
        output: OutputStream,
    ): Boolean {
        val first = input.readUnsignedByte()
        val second = input.readUnsignedByte()
        val length =
            when (val short = second and 0x7f) {
                LENGTH_16_BITS -> input.readUnsignedShort()
                LENGTH_64_BITS -> throw IOException("Message too long")
                else -> short
            }
        // Frames from a client are always masked.
        val mask = ByteArray(4).also(input::readFully)
        val payload = ByteArray(length).also(input::readFully)
        payload.indices.forEach { payload[it] = (payload[it].toInt() xor mask[it % 4].toInt()).toByte() }
        val opcode = first and 0x0f
        send(output, if (opcode == OPCODE_PING) OPCODE_PONG else opcode, payload)
        return opcode != OPCODE_CLOSE
    }

    private fun send(
        output: OutputStream,
        opcode: Int,
        payload: ByteArray,
    ) {
        require(payload.size <= MAX_PAYLOAD)
        output.write(0x80 or opcode)
        if (payload.size < LENGTH_16_BITS) {
            output.write(payload.size)
        } else {
            output.write(LENGTH_16_BITS)
            output.write(payload.size shr 8)
            output.write(payload.size and 0xff)
        }
        output.write(payload)
        output.flush()
    }
}
