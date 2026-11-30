package com.flugel.duduk.data.store

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.flugel.duduk.data.model.AdKarsilastirma
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class YeniAyarlarTest {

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
    fun `varsayilan yeni ayarlar beklenen degerlerle okunur`() = runTest(UnconfinedTestDispatcher()) {
        val (depo, _) = testDeposuOlustur(this)
        val ayar = depo.oku()

        assertEquals(KullaniciAyarlari.VARSAYILAN_HAKEM_ADI, ayar.hakemAdi)
        assertTrue(ayar.bildirimAcik)
        assertTrue(ayar.hatirlatma1GunOnce)
        assertTrue(ayar.hatirlatma2SaatOnce)
        assertTrue(ayar.bildirimTurGorev)
        assertTrue(ayar.bildirimTurDegisiklik)
        assertTrue(ayar.bildirimTurSonuc)
        assertEquals(KullaniciAyarlari.VARSAYILAN_HATIRLATMA_ZAMANI_DK, ayar.hatirlatmaZamaniDk)
        assertEquals(VurguRengi.MAVI, ayar.vurguRengi)
        assertFalse(ayar.animasyonlariAzalt)
        assertEquals(KullaniciAyarlari.VARSAYILAN_YENILEME_SIKLIGI_DK, ayar.veriYenilemeDakika)
    }

    @Test
    fun `bildirim turleri ve hatirlatma zamani kalici yazilir ve okunur`() = runTest(UnconfinedTestDispatcher()) {
        val (depo, _) = testDeposuOlustur(this)

        depo.bildirimTurleriKaydet(gorev = true, degisiklik = false, sonuc = false)
        depo.hatirlatmaZamaniKaydet(120)

        val ayar = depo.oku()
        assertTrue(ayar.bildirimTurGorev)
        assertFalse(ayar.bildirimTurDegisiklik)
        assertFalse(ayar.bildirimTurSonuc)
        assertEquals(120, ayar.hatirlatmaZamaniDk)

        // Geçersiz hatırlatma süresi varsayılana çekilir
        depo.hatirlatmaZamaniKaydet(45)
        assertEquals(KullaniciAyarlari.VARSAYILAN_HATIRLATMA_ZAMANI_DK, depo.oku().hatirlatmaZamaniDk)
    }

    @Test
    fun `vurgu rengi animasyon azaltma ve yenileme sikligi kalici yazilir`() = runTest(UnconfinedTestDispatcher()) {
        val (depo, _) = testDeposuOlustur(this)

        depo.vurguRengiKaydet(VurguRengi.ALTIN)
        depo.animasyonlariAzaltKaydet(true)
        depo.veriYenilemeSikligiKaydet(0) // Yalnız el ile

        val guncel = depo.oku()
        assertEquals(VurguRengi.ALTIN, guncel.vurguRengi)
        assertTrue(guncel.animasyonlariAzalt)
        assertEquals(0, guncel.veriYenilemeDakika)

        depo.veriYenilemeSikligiKaydet(30)
        depo.vurguRengiKaydet(VurguRengi.YESIL)
        val ikinci = depo.ayarlarFlow.first()
        assertEquals(30, ikinci.veriYenilemeDakika)
        assertEquals(VurguRengi.YESIL, ikinci.vurguRengi)
    }

    @Test
    fun `mevcut DataStore anahtarlari korunur ve yeni ayarlar onlari bozmaz`() = runTest(UnconfinedTestDispatcher()) {
        val (depo, ds) = testDeposuOlustur(this)

        // Eski sürüm anahtarları doğrudan DataStore sözleşmesindeki adlarla yazılır
        ds.edit { p ->
            p[stringPreferencesKey("hakem_adi")] = "TEST HAKEM"
            p[stringPreferencesKey("hakem_adi_alternatifleri")] = "TEST ALT 1\nTEST ALT 2"
            p[booleanPreferencesKey("bildirim_acik")] = false
            p[booleanPreferencesKey("hatirlatma_1gun")] = false
            p[booleanPreferencesKey("hatirlatma_2saat")] = true
            p[intPreferencesKey("hatirlatma_zamani_dk")] = 30
            p[stringPreferencesKey("vurgu_rengi")] = "bilinmeyen_kod"
            p[intPreferencesKey("veri_yenileme_dk")] = 999
        }

        // Yeni bir ayar güncellemesi eski anahtarları silmemeli/bozmamalı
        depo.animasyonlariAzaltKaydet(true)

        val ayar = depo.oku()
        assertEquals("TEST HAKEM", ayar.hakemAdi)
        assertEquals(listOf("TEST ALT 1", "TEST ALT 2"), ayar.hakemAdiAlternatifleri)
        assertFalse(ayar.bildirimAcik)
        assertFalse(ayar.hatirlatma1GunOnce)
        assertTrue(ayar.hatirlatma2SaatOnce)
        assertEquals(30, ayar.hatirlatmaZamaniDk)
        // Geçersiz kod ve geçersiz süre güvenli varsayılana döner
        assertEquals(VurguRengi.MAVI, ayar.vurguRengi)
        assertEquals(KullaniciAyarlari.VARSAYILAN_YENILEME_SIKLIGI_DK, ayar.veriYenilemeDakika)
        assertTrue(ayar.animasyonlariAzalt)

        // Temizlik: AdKarsilastirma global takma adlarını varsayılana döndür
        AdKarsilastirma.takmaAdlariAyarla(AdKarsilastirma.VARSAYILAN_TAKMA_ADLAR)
    }
}
