package com.flugel.duduk.data.store

import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.net.DudukJson
import kotlinx.serialization.KSerializer
import java.io.File
import java.security.MessageDigest

/**
 * JSON dosyası üzerinde atomik okuma/yazma (geçici dosyaya yaz → yeniden adlandır).
 * Dosya bozuksa yedek (.bak) denenir; o da yoksa boş değer döner, bozuk dosya .bozuk-<zaman> adıyla saklanır.
 */
class JsonDosyasi<T>(private val dosya: File, private val ser: KSerializer<T>, private val bos: () -> T) {
    private val kilit = Any()

    fun oku(): T = synchronized(kilit) {
        okuDosya(dosya) ?: okuDosya(yedek())?.also { yaz(it) } ?: run {
            if (dosya.exists()) dosya.renameTo(File(dosya.parentFile, dosya.name + ".bozuk-" + System.currentTimeMillis()))
            bos()
        }
    }

    fun yaz(deger: T) = synchronized(kilit) {
        dosya.parentFile?.mkdirs()
        val gecici = File(dosya.parentFile, dosya.name + ".tmp")
        gecici.writeText(DudukJson.encodeToString(ser, deger), Charsets.UTF_8)
        if (dosya.exists()) dosya.copyTo(yedek(), overwrite = true)
        if (!gecici.renameTo(dosya)) {
            dosya.delete()
            check(gecici.renameTo(dosya)) { "Arşiv yazılamadı: ${dosya.absolutePath}" }
        }
    }

    /** Oku → dönüştür → yaz; aynı süreçte eşzamanlı güncellemeleri sıraya koyar. */
    fun guncelle(donustur: (T) -> T): T = synchronized(kilit) { donustur(oku()).also { yaz(it) } }

    private fun yedek() = File(dosya.parentFile, dosya.name + ".bak")

    private fun okuDosya(f: File): T? =
        if (!f.exists() || f.length() == 0L) null
        else runCatching { DudukJson.decodeFromString(ser, f.readText(Charsets.UTF_8)) }.getOrNull()
}

class ArsivDeposu(klasor: File) {
    private val json = JsonDosyasi(File(klasor, "arsiv.json"), Arsiv.serializer()) { Arsiv() }
    fun oku(): Arsiv = json.oku()
    fun yaz(a: Arsiv) = json.yaz(a)
    fun guncelle(f: (Arsiv) -> Arsiv): Arsiv = json.guncelle(f)
}

fun sha256(metin: String): String =
    MessageDigest.getInstance("SHA-256").digest(metin.toByteArray()).joinToString("") { "%02x".format(it) }
