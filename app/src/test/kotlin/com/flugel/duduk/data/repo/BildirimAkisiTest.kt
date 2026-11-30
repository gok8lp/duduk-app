package com.flugel.duduk.data.repo

import com.flugel.duduk.data.model.*
import com.flugel.duduk.data.net.VeriKaynagi
import com.flugel.duduk.data.store.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.time.LocalDate

class BildirimAkisiTest {
    @get:Rule val klasor = TemporaryFolder()
    private val ad = "AHMET GÖKALP GÖKSU"
    private val eski = AssignrAtama(week="7-13 Kasım", date="2026-11-13", time="17:30", matchNumber="ESKI", referee2=ad)
    private val yeni = eski.copy(week="14-20 Kasım", date="2026-11-20", matchNumber="YENI")

    private fun depo(dolu: Boolean): DudukDeposu {
        val dosya = klasor.newFolder()
        val arsiv = ArsivDeposu(dosya)
        if (dolu) arsiv.yaz(Birlestirici(ad).assignr(Arsiv(), listOf(eski), emptyList()).arsiv)
        return DudukDeposu(arsiv, OnbellekDeposu(dosya), GomuluKatalog())
    }
    private fun kaynak(atamalar: List<AssignrAtama> = listOf(eski, yeni)) = object : VeriKaynagi {
        override val ad = "TEST"
        override fun tumArsiv() = Birlestirici(ad).assignr(Arsiv(), atamalar, emptyList()).arsiv
        override fun hakemAtamalari() = atamalar
        override fun masaAtamalari() = emptyList<AssignrAtama>()
        override fun salonlar() = emptyList<Salon>()
        override fun ankarabasketGunleri() = emptyList<AbGun>()
        override fun tbfMaclar(faaliyetId: Long, hafta: String) = emptyList<TbfMac>()
        override fun tbfPuanDurumu(faaliyetId: Long) = emptyList<TbfPuanGrubu>()
        override fun tbfLigKatalogu(sezon: String) = emptyList<TbfFaaliyet>()
    }
    private fun yenile(d: DudukDeposu) = d.senkronizeEt(kaynak(), ad, LocalDate.of(2026,11,12), Instant.parse("2026-11-12T00:00:00Z"), tbfZorla=true)

    @Test fun `sunucu arsivinde yeni mac olsa da yeni hafta ve atama bildirimi uretilir`() {
        val rapor = yenile(depo(true))
        assertEquals(1, rapor.degisiklikler.count { it.tur == DegisiklikTuru.YENI_HAFTA })
        assertEquals(1, rapor.degisiklikler.count { it.tur == DegisiklikTuru.YENI_ATAMA })
    }
    @Test fun `ikinci senkron ayni bildirimleri tekrar uretmez`() {
        val d = depo(true)
        yenile(d)
        assertTrue(yenile(d).degisiklikler.isEmpty())
    }
    @Test fun `ilk kurulumda gecmis atamalar bildirim yagmuruna donusmez`() {
        assertTrue(yenile(depo(false)).degisiklikler.isEmpty())
    }
    @Test fun `saat degisikligi arsiv aktarimindan sonra da bildirilir`() {
        val d = depo(true)
        val rapor = d.senkronizeEt(kaynak(listOf(eski.copy(time="19:00"))), ad, LocalDate.of(2026,11,12), Instant.parse("2026-11-12T00:00:00Z"), tbfZorla=true)
        assertEquals(1, rapor.degisiklikler.count { it.tur == DegisiklikTuru.ATAMA_DEGISTI })
        assertEquals(0, rapor.degisiklikler.count { it.tur == DegisiklikTuru.YENI_ATAMA })
    }
    @Test fun `kaldirilan atama arsiv aktarimiyla yeniden etkinlesmez`() {
        val d = depo(true)
        val rapor = d.senkronizeEt(kaynak(listOf(eski.copy(referee2="BAŞKA HAKEM"))), ad, LocalDate.of(2026,11,12), Instant.parse("2026-11-12T00:00:00Z"), tbfZorla=true)
        assertEquals(1, rapor.degisiklikler.count { it.tur == DegisiklikTuru.ATAMA_KALDIRILDI })
    }
}
