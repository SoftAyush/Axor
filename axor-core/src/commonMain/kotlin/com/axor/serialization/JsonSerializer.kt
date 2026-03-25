package com.axor.serialization

import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.reflect.KClass

/**
 * A JSON-based implementation of [AxorSerializer] using kotlinx-serialization.
 */
class JsonSerializer(private val json: Json = Json { ignoreUnknownKeys = true }) : AxorSerializer {

    @OptIn(InternalSerializationApi::class)
    override fun <V : Any> serialize(value: V, valueClass: KClass<V>): ByteArray {
        val serializer = valueClass.serializer()
        return json.encodeToString(serializer, value).encodeToByteArray()
    }

    @OptIn(InternalSerializationApi::class)
    override fun <V : Any> deserialize(bytes: ByteArray, valueClass: KClass<V>): V {
        val serializer = valueClass.serializer()
        return json.decodeFromString(serializer, bytes.decodeToString())
    }
}
