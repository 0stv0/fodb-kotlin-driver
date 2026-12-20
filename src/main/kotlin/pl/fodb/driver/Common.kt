package pl.fodb.driver

import java.io.IOException

object Op {
    const val AUTH   = 0x01
    const val PING   = 0x02
    const val GET    = 0x03
    const val SET    = 0x04
    const val DEL    = 0x05
    const val EXISTS = 0x06
    const val CREATE = 0x07
}

object Status {
    const val OK           = 0x00
    const val ERR          = 0x01
    const val NOT_FOUND    = 0x02
    const val UNAUTHORIZED = 0x03
}

object ValueType {
    const val STRING = 0x01
    const val INT    = 0x02
    const val DOUBLE = 0x03
    const val LONG   = 0x04
    const val JSON   = 0x05
}

class FODBException(msg: String, cause: Throwable? = null) : Exception(msg, cause)

class Response(val status: Int, val payload: ByteArray) {
    fun found(): Boolean = when (status) {
        Status.OK -> true
        Status.NOT_FOUND ->
            if (payload.isEmpty()) false
        else throw FODBException(message())
        Status.UNAUTHORIZED -> throw FODBException("unauthorized")
        else -> throw FODBException(message())
    }

    fun message(): String = String(payload, Charsets.UTF_8)
}