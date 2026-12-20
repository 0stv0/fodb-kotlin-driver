package pl.fodb.driver

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class Connection(
    val host: String,
    val port: Int
) : AutoCloseable {

    private val dataspaces = ConcurrentHashMap<String, DataSpace>()

    private var user: String     = ""
    private var password: String = ""

    private var socket: Socket? = null
    private lateinit var input: DataInputStream
    private lateinit var output: DataOutputStream

    private val nextId = AtomicInteger(0)
    private val lock   = Any()

    val isConnected: Boolean get() = socket != null && socket?.isClosed == false

    fun connect(): Connection {
        try {
            val s = Socket(host, port)
            s.tcpNoDelay = true

            this.socket = s
            this.input  = DataInputStream(BufferedInputStream(s.getInputStream()))
            this.output = DataOutputStream(BufferedOutputStream(s.getOutputStream()))

            this.auth()
        } catch (e: IOException) {
            throw FODBException("cannot connect to $host:$port: ${e.message}", e)
        }

        return this
    }

    fun login(user: String, password: String): Connection {
        this.user     = user
        this.password = password
        return this
    }

    fun send(op: Int, payload: ByteArray = ByteArray(0)): Response = synchronized(lock) {
        if (!this.isConnected)
            throw FODBException("not connected")

        try {
            val id = nextId.incrementAndGet()

            output.writeInt(1 + 4 + payload.size)
            output.writeByte(op)
            output.writeInt(id)
            output.write(payload)
            output.flush()

            val len    = input.readInt()
            val status = input.readUnsignedByte()
            val respId = input.readInt()
            val body   = ByteArray(len - 5)
            input.readFully(body)

            if (respId != id) {
                this.close()
                throw FODBException("response id mismatch: expected $id, got $respId")
            }
            Response(status, body)
        } catch (e: IOException) {
            this.close()
            throw FODBException("connection error: ${e.message}", e)
        }
    }

    private fun auth() {
        val payload  = PayloadBuilder().str(user).str(password).build()
        val response = this.send(Op.AUTH, payload)
        if (response.status != Status.OK) {
            this.close()
            throw FODBException("authentication failed")
        }
    }

    fun ping(): Pair<Boolean, Long> {
        val start    = System.nanoTime()
        val payload  = PayloadBuilder.empty()
        val response = this.send(Op.PING, payload)
        return Pair(response.status == Status.OK, (System.nanoTime() - start) / 1000)
    }

    constructor(
        host: String,
        port: Int,
        user: String,
        password: String
    ): this(host, port) {
        this.user     = user
        this.password = password
    }

    operator fun get(name: String): DataSpace = this.dataspaces.getOrPut(name) { DataSpace(name, this) }

    fun ensureDataspace(name: String): DataSpace {
        val payload  = PayloadBuilder().str(name).build()
        val response = this.send(Op.CREATE, payload)
        return when (response.status) {
            Status.OK -> this[name]
            Status.ERR -> {
                if (response.message() == "dataspace already exists")
                    this[name]
                else
                    throw FODBException(response.message())
            }
            Status.UNAUTHORIZED -> throw FODBException("unauthorized")
            else ->  throw FODBException(response.message())
        }
    }

    override fun close() {
        socket?.close()
        socket = null
    }
}