package com.axor.serialization

import kotlin.reflect.KClass

/**
 * Interface for encoding and decoding records.
 */
interface AxorSerializer {
    /**
     * Serializes a value of type [V] to a byte array.
     */
    fun <V : Any> serialize(value: V, valueClass: KClass<V>): ByteArray

    /**
     * Deserializes a byte array to a value of type [V].
     */
    fun <V : Any> deserialize(bytes: ByteArray, valueClass: KClass<V>): V
}
