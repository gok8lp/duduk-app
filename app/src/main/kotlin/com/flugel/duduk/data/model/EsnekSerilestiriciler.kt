package com.flugel.duduk.data.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/*
 * TBF API'si aynı alanı kimi zaman 22328, kimi zaman 22328.0, kimi zaman "22328.0" olarak döndürüyor
 * (docs §3 "GENEL TUZAK"). Bu serileştiriciler sayı/metin/null fark etmeksizin okur, okunamazsa varsayılana düşer.
 */

private fun JsonDecoder.ilkel(): JsonPrimitive? =
    when (val e = decodeJsonElement()) {
        is JsonNull -> null
        is JsonPrimitive -> e
        else -> null
    }

/** Sayı ya da sayı içeren metni Double olarak okur ("22328.0", 22328, 22328.0). Okunamazsa 0.0. */
object EsnekDouble : KSerializer<Double> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("EsnekDouble", PrimitiveKind.DOUBLE)
    override fun deserialize(decoder: Decoder): Double {
        val d = decoder as? JsonDecoder ?: return decoder.decodeDouble()
        return d.ilkel()?.content?.trim()?.toDoubleOrNull() ?: 0.0
    }
    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeDouble(value)
}

/** Sayıyı Double üzerinden okuyup Int'e çevirir ("4", 4, 4.0). Okunamazsa 0. */
object EsnekInt : KSerializer<Int> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("EsnekInt", PrimitiveKind.INT)
    override fun deserialize(decoder: Decoder): Int {
        val d = decoder as? JsonDecoder ?: return decoder.decodeInt()
        return d.ilkel()?.content?.trim()?.toDoubleOrNull()?.toInt() ?: 0
    }
    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeInt(value)
}

/** Metin, sayı ya da null'u metin olarak okur (skor "52" ya da 52 gelebilir). null → "". */
object EsnekMetin : KSerializer<String> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("EsnekMetin", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): String {
        val d = decoder as? JsonDecoder ?: return decoder.decodeString()
        return d.ilkel()?.content ?: ""
    }
    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}
