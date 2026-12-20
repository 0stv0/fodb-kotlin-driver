# fodb-kotlin-driver

Kotlin client for [FODB](https://github.com/0stv0/fodb), a key-value database with typed values and a custom binary TCP protocol.

## Requirements

- JDK 25+
- [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) (`kotlinx-serialization-json`) for JSON values
- The `plugin.serialization` Gradle plugin in your project if you store your own classes with `setJsonCast` / `getJsonCast`

## Quick start

```kotlin
Connection("localhost", 7748, "admin", "password").connect().use { con ->
    val users = con.ensureDataspace("users")

    users.setString("bob", "hello")
    users.setLong("bob", 42)

    users.getString("bob")                   // "hello"
    users.getLong("bob")                     // 42
    users.exists("bob", ValueType.INT)       // false
    users.delLong("bob")                     // true
}
```

A key can hold one value per type at the same time, so `"bob"` above stores a `String` and a `Long` independently.

## Connection

| method | description |
|---|---|
| `Connection(host, port)` / `Connection(host, port, user, password)` | create a connection (not connected yet) |
| `login(user, password)` | set credentials, call before `connect()` |
| `connect()` | open the socket and authenticate |
| `ping()` | returns `Pair<Boolean, Long>`: success and round trip in µs |
| `ensureDataspace(name)` | create the dataspace if it does not exist and return it |
| `con[name]` | get a dataspace handle without contacting the server |
| `isConnected` | `true` while the socket is open |
| `close()` | close the connection (also via `use { }`) |

`con[""]` points to the default dataspace `kv0`.

## DataSpace

| type | get | set | delete |
|---|---|---|---|
| String | `getString(key)` | `setString(key, value)` | `delString(key)` |
| Int | `getInt(key)` | `setInt(key, value)` | `delInt(key)` |
| Long | `getLong(key)` | `setLong(key, value)` | `delLong(key)` |
| Double | `getDouble(key)` | `setDouble(key, value)` | `delDouble(key)` |
| Json | `getJson(key)` | `setJson(key, JsonObject)` | `delJson(key)` |
| Json (own class) | `getJsonCast<T>(key)` | `setJsonCast(key, value)` | `delJson(key)` |

- getters return `null` when the key has no value of that type
- `delete` functions return `true` if something was removed
- `exists(key, ValueType.X)` checks a single key/type pair

### JSON with your own classes

```kotlin
@Serializable
data class User(val name: String, val age: Int)

ds.setJsonCast("user:1", User("bob", 20))
val user: User? = ds.getJsonCast<User>("user:1")
```

## Errors

Every error is thrown as `FODBException`: bad credentials, a missing dataspace, an invalid dataspace name, network failures and protocol errors. Network and protocol errors close the connection, and later calls throw `"not connected"`.

## Thread safety

One `Connection` can be shared between threads. Requests are sent one at a time, and each response is matched to its request by id.
