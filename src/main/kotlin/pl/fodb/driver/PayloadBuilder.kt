package pl.fodb.driver

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class PayloadBuilder {

    companion object {
        private val EMPTY = ByteArray(0)
        fun empty(): ByteArray = EMPTY
    }

    private val bytes = ByteArrayOutputStream()
    private val out   = DataOutputStream(this.bytes)

    fun u8(v: Int)     = apply { this.out.writeByte(v) }
    fun i32(v: Int)    = apply { this.out.writeInt(v) }
    fun i64(v: Long)   = apply { this.out.writeLong(v) }
    fun f64(v: Double) = apply { this.out.writeDouble(v) }

    fun str(v: String) = apply {
        val b = v.toByteArray(Charsets.UTF_8)
        require(b.size <= 0xFFFF) { "string too long" }
        this.out.writeShort(b.size)
        this.out.write(b)
    }

    fun bytes(b: ByteArray) = apply {
        this.out.writeInt(b.size)
        this.out.write(b)
    }

    fun build(): ByteArray = this.bytes.toByteArray()
}