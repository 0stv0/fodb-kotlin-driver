package pl.fodb.driver

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

data class DataSpace(
    val name: String,
    val con: Connection
) {

    // Getters
    fun getString(key: String): String?   = this.get(key, ValueType.STRING)?.string()
    fun getInt(key: String): Int?         = this.get(key, ValueType.INT)?.i32()
    fun getDouble(key: String): Double?   = this.get(key, ValueType.DOUBLE)?.f64()
    fun getLong(key: String): Long?       = this.get(key, ValueType.LONG)?.i64()
    fun getJson(key: String): JsonObject? = this.get(key, ValueType.JSON)?.let { Json.parseToJsonElement(it.string()).jsonObject }

    inline fun <reified T> getJsonCast(key: String): T?
        = this.get(key, ValueType.JSON)?.let { Json.decodeFromString<T>(it.string()) }

    @PublishedApi
    internal fun get(key: String, type: Int): PayloadReader? {
        val payload  = PayloadBuilder().str(this.name).str(key).u8(type).build()
        val response = this.con.send(Op.GET, payload)

        if (!response.found())
            return null

        return PayloadReader(response.payload).apply { u8() }
    }

    // Setters
    fun setString(key: String, value: String) = this.set(key, ValueType.STRING) { bytes(value.toByteArray(Charsets.UTF_8)) }
    fun setInt(key: String, value: Int)       = this.set(key, ValueType.INT) { i32(value) }
    fun setDouble(key: String, value: Double) = this.set(key, ValueType.DOUBLE) { f64(value) }
    fun setLong(key: String, value: Long)     = this.set(key, ValueType.LONG) { i64(value) }

    fun setJson(key: String, value: JsonObject) =
        this.set(key, ValueType.JSON) { bytes(value.toString().toByteArray(Charsets.UTF_8)) }

    inline fun <reified T> setJsonCast(key: String, value: T) =
        this.set(key, ValueType.JSON) { bytes(Json.encodeToString(value).toByteArray(Charsets.UTF_8)) }

    @PublishedApi
    internal fun set(key: String, type: Int, data: PayloadBuilder.() -> Unit) {
        val payload  = PayloadBuilder().str(this.name).str(key).u8(type).apply(data).build()
        val response = this.con.send(Op.SET, payload)
        response.found()
    }

    // Exists
    fun exists(key: String, type: Int): Boolean {
        val payload  = PayloadBuilder().str(this.name).str(key).u8(type).build()
        val response = this.con.send(Op.EXISTS, payload)
        return when(response.status) {
            Status.OK -> PayloadReader(response.payload).u8() == 1
            Status.NOT_FOUND -> throw FODBException("dataspace not found")
            Status.UNAUTHORIZED -> throw FODBException("unauthorized")
            else -> throw FODBException(response.message())
        }
    }

    // Del
    fun delString(key: String): Boolean = this.delete(key, ValueType.STRING)
    fun delInt(key: String): Boolean    = this.delete(key, ValueType.INT)
    fun delDouble(key: String): Boolean = this.delete(key, ValueType.DOUBLE)
    fun delLong(key: String): Boolean   = this.delete(key, ValueType.LONG)
    fun delJson(key: String): Boolean   = this.delete(key, ValueType.JSON)

    fun delete(key: String, type: Int): Boolean {
        val payload = PayloadBuilder().str(this.name).str(key).u8(type).build()
        return this.con.send(Op.DEL, payload).found()
    }
}