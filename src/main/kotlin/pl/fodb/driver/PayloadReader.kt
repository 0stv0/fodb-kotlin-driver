package pl.fodb.driver

import java.io.ByteArrayInputStream
import java.io.DataInputStream

class PayloadReader(val bytes: ByteArray) {
    private val input = DataInputStream(ByteArrayInputStream(this.bytes))

    fun u8(): Int     = this.input.readUnsignedByte()
    fun i32(): Int    = this.input.readInt()
    fun i64(): Long   = this.input.readLong()
    fun f64(): Double = this.input.readDouble()

    fun bytes(): ByteArray {
        val b = ByteArray(this.input.readInt())
        this.input.readFully(b)
        return b
    }

    fun string(): String = String(this.bytes(), Charsets.UTF_8)
}