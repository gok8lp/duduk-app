package com.flugel.duduk.data.store

import com.flugel.duduk.data.model.MacNotlari
import com.flugel.duduk.data.model.MacNotlariArsivi
import com.flugel.duduk.data.model.MacNotu
import com.flugel.duduk.data.model.MacRaporu
import com.flugel.duduk.data.net.DudukJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Maç notları ve maç sonu raporlarını tek bir JSON dosyasında (`filesDir/mac-notlari.json`) saklar.
 *
 * - Tüm yazmalar `suspend` olup [Dispatchers.IO] üzerinde çalışır.
 * - Atomik yazım: önce `.tmp` dosyasına yazar, ardından hedef dosya üzerine taşır/yeniden adlandırır.
 * - Bozuk veya okunamayan dosyada çökmeden boş harita döner.
 * - Kurucuda disk G/Ç yapmaz; ilk okuma [yukle] (veya testlerde [oku]) ile yapılır.
 */
class MacNotuDeposu(
    dosyaVeyaKlasor: File,
    private val saat: () -> Long = System::currentTimeMillis,
) {
    val dosya: File = if (dosyaVeyaKlasor.isDirectory) {
        File(dosyaVeyaKlasor, DOSYA_ADI)
    } else {
        dosyaVeyaKlasor
    }

    private val kilit = Any()
    private val _notlarFlow = MutableStateFlow<Map<String, MacNotlari>>(emptyMap())
    val notlarFlow: StateFlow<Map<String, MacNotlari>> = _notlarFlow.asStateFlow()

    /** Dosyadan senkron okur ve [notlarFlow] akışını günceller (yalnızca IO iş parçacığı veya testlerden çağırın). */
    fun oku(): Map<String, MacNotlari> = synchronized(kilit) {
        val okunan = okuSenkron()
        _notlarFlow.value = okunan
        okunan
    }

    /** Ana iş parçacığını bloklamadan [Dispatchers.IO] üzerinde dosyadan yükler. */
    suspend fun yukle(): Map<String, MacNotlari> = withContext(Dispatchers.IO) {
        oku()
    }

    fun macIcin(macAnahtari: String): MacNotlari? = _notlarFlow.value[macAnahtari]

    /** Verilen haritayı atomik olarak yazar ve [notlarFlow] durumunu günceller. */
    suspend fun yaz(kayitlar: Map<String, MacNotlari>) = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            val temiz = kayitlar.filterValues { it.icerikVarMi }
            diskeYaz(temiz)
            _notlarFlow.value = temiz
        }
    }

    /**
     * Maç görev notunu kaydeder. [metin] boş/boşluksa notu temizler; ilgili raporu korur.
     * Eğer hem not hem rapor boş kalırsa maç kaydını dosyadan kaldırır.
     */
    suspend fun notKaydet(macAnahtari: String, metin: String): MacNotlari? = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            val simdi = saat()
            val harita = okuSenkron().toMutableMap()
            val mevcut = harita[macAnahtari]
            val yeniNot = if (metin.isBlank()) {
                null
            } else {
                MacNotu(
                    macAnahtari = macAnahtari,
                    metin = metin,
                    olusturmaMs = mevcut?.not?.olusturmaMs?.takeIf { it > 0L } ?: simdi,
                    guncellemeMs = simdi,
                )
            }
            val guncel = MacNotlari(
                macAnahtari = macAnahtari,
                not = yeniNot,
                rapor = mevcut?.rapor,
            )
            if (guncel.icerikVarMi) {
                harita[macAnahtari] = guncel
            } else {
                harita.remove(macAnahtari)
            }
            diskeYaz(harita)
            _notlarFlow.value = harita
            harita[macAnahtari]
        }
    }

    /**
     * Maç sonu raporunu normalize ederek kaydeder; mevcut görev notunu korur.
     */
    suspend fun raporKaydet(rapor: MacRaporu): MacNotlari? = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            val simdi = saat()
            val harita = okuSenkron().toMutableMap()
            val mevcut = harita[rapor.macAnahtari]
            val temizRapor = rapor.normalizeEt().copy(guncellemeMs = simdi)
            val guncel = MacNotlari(
                macAnahtari = rapor.macAnahtari,
                not = mevcut?.not,
                rapor = if (temizRapor.bosMu) null else temizRapor,
            )
            if (guncel.icerikVarMi) {
                harita[rapor.macAnahtari] = guncel
            } else {
                harita.remove(rapor.macAnahtari)
            }
            diskeYaz(harita)
            _notlarFlow.value = harita
            harita[rapor.macAnahtari]
        }
    }

    /** Bir maça ait tüm not ve rapor kaydını siler. Kayıt varsa `true` döner. */
    suspend fun sil(macAnahtari: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            val harita = okuSenkron().toMutableMap()
            val silindi = harita.remove(macAnahtari) != null
            if (silindi) {
                diskeYaz(harita)
                _notlarFlow.value = harita
            }
            silindi
        }
    }

    /** Yalnızca görev notunu siler; rapor varsa korur. */
    suspend fun notSil(macAnahtari: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            val harita = okuSenkron().toMutableMap()
            val mevcut = harita[macAnahtari] ?: return@synchronized false
            if (mevcut.not == null) return@synchronized false
            val guncel = mevcut.copy(not = null)
            if (guncel.icerikVarMi) {
                harita[macAnahtari] = guncel
            } else {
                harita.remove(macAnahtari)
            }
            diskeYaz(harita)
            _notlarFlow.value = harita
            true
        }
    }

    /** Yalnızca maç sonu raporunu siler; görev notu varsa korur. */
    suspend fun raporSil(macAnahtari: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            val harita = okuSenkron().toMutableMap()
            val mevcut = harita[macAnahtari] ?: return@synchronized false
            if (mevcut.rapor == null) return@synchronized false
            val guncel = mevcut.copy(rapor = null)
            if (guncel.icerikVarMi) {
                harita[macAnahtari] = guncel
            } else {
                harita.remove(macAnahtari)
            }
            diskeYaz(harita)
            _notlarFlow.value = harita
            true
        }
    }

    /** Tüm not ve rapor kayıtlarını temizler. */
    suspend fun tumunuSil() = withContext(Dispatchers.IO) {
        synchronized(kilit) {
            diskeYaz(emptyMap())
            _notlarFlow.value = emptyMap()
        }
    }

    private fun okuSenkron(): Map<String, MacNotlari> {
        if (!dosya.exists() || dosya.length() == 0L) return emptyMap()
        return runCatching {
            val ham = dosya.readText(Charsets.UTF_8)
            if (ham.isBlank()) return emptyMap()
            DudukJson.decodeFromString(MacNotlariArsivi.serializer(), ham).kayitlar
        }.getOrElse { emptyMap() }
    }

    private fun diskeYaz(harita: Map<String, MacNotlari>) {
        val ustKlasor = dosya.parentFile
        ustKlasor?.mkdirs()
        val gecici = File(ustKlasor, "${dosya.name}.tmp")
        val icerik = DudukJson.encodeToString(
            MacNotlariArsivi.serializer(),
            MacNotlariArsivi(surum = 1, kayitlar = harita),
        )
        gecici.writeText(icerik, Charsets.UTF_8)
        if (!gecici.renameTo(dosya)) {
            val tasindi = runCatching {
                Files.move(
                    gecici.toPath(),
                    dosya.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
                true
            }.recoverCatching {
                Files.move(
                    gecici.toPath(),
                    dosya.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                true
            }.getOrDefault(false)

            if (!tasindi) {
                dosya.delete()
                check(gecici.renameTo(dosya)) {
                    "Maç notları dosyası yazılamadı: ${dosya.absolutePath}"
                }
            }
        }
    }

    companion object {
        const val DOSYA_ADI = "mac-notlari.json"
    }
}
