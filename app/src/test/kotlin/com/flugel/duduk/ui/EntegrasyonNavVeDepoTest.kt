package com.flugel.duduk.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.store.AyarlarDeposu
import com.flugel.duduk.ui.nav.AltEkran
import com.flugel.duduk.ui.screens.altEkranCoz
import com.flugel.duduk.ui.screens.kodla
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class EntegrasyonNavVeDepoTest {

    @get:Rule
    val klasor = TemporaryFolder()

    private fun testDeposuOlustur(kapsam: TestScope): Pair<AyarlarDeposu, androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>> {
        val dosya = klasor.newFolder("datastore").resolve("duduk_ayarlar.preferences_pb")
        val ds = PreferenceDataStoreFactory.create(
            scope = kapsam.backgroundScope,
            produceFile = { dosya },
        )
        return AyarlarDeposu(ds) to ds
    }

    @Test
    fun `yeni ve eski AltEkran rotalari kodla ve altEkranCoz ile gidis donus korunur`() {
        val rotalar = listOf(
            AltEkran.EnIyiMaclar,
            AltEkran.Arama,
            AltEkran.Takim(
                takimAdi = "ÇAYYOLU AKADEMİ SK (A)",
                ligAdi = "U 14 ERKEK A",
                grupAdi = "A",
                faaliyetId = 22328L,
            ),
            AltEkran.Takim(takimAdi = "ANKARA DSİ|ÖZEL"),
            AltEkran.HakemProfil("AHMET GÖKALP GÖKSU"),
            AltEkran.MacAyrinti("ANK-2026-1|2026-11-22|19:00"),
            AltEkran.HaberAyrinti("https://www.ankarabasket.org.tr/haber/1"),
            AltEkran.KazancVeUcret,
            AltEkran.Ayarlar,
        )

        rotalar.forEach { rota ->
            assertEquals(rota, altEkranCoz(rota.kodla()))
        }
        assertNull(altEkranCoz(AltEkran.Yok.kodla()))
        assertNull(altEkranCoz("bilinmeyen_rota"))
    }

    @Test
    fun `son aramalar ve hedefler DataStore uzerinden mevcut anahtarlari bozmadan saklanir`() =
        runTest(UnconfinedTestDispatcher()) {
            val (depo, ds) = testDeposuOlustur(this)

            ds.edit { p ->
                p[stringPreferencesKey("hakem_adi")] = "MEVCUT HAKEM"
                p[booleanPreferencesKey("bildirim_acik")] = false
            }

            depo.sonAramaEkle("Çankaya")
            depo.sonAramaEkle("TED Ankara")
            depo.sonAramaEkle("cankaya") // Türkçe katlamaya göre tekrarsız başa alınır
            depo.hedefleriKaydet(aylikMac = 12, aylikKazancTl = 15000)

            val ilk = depo.oku()
            assertEquals("MEVCUT HAKEM", ilk.hakemAdi)
            assertFalse(ilk.bildirimAcik)
            assertEquals(listOf("cankaya", "TED Ankara"), ilk.sonAramalar)
            assertEquals(12, ilk.hedefAylikMac)
            assertEquals(15000, ilk.hedefAylikKazancTl)

            depo.sonAramaSil("TED Ankara")
            assertEquals(listOf("cankaya"), depo.oku().sonAramalar)

            depo.sonAramalariTemizle()
            depo.hedefleriKaydet(aylikMac = null, aylikKazancTl = 0)
            val temiz = depo.oku()
            assertEquals(emptyList<String>(), temiz.sonAramalar)
            assertNull(temiz.hedefAylikMac)
            assertNull(temiz.hedefAylikKazancTl)

            AdKarsilastirma.takmaAdlariAyarla(AdKarsilastirma.VARSAYILAN_TAKMA_ADLAR)
        }
}
