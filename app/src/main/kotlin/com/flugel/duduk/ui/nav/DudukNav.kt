package com.flugel.duduk.ui.nav

sealed interface AltEkran {
    data object Yok : AltEkran
    data class MacAyrinti(val macAnahtari: String) : AltEkran
    data object KazancVeUcret : AltEkran
    data object Ayarlar : AltEkran
    /** Haber/duyuru ayrıntısı (a11 HaberAyrinti); [baglanti] duyurunun mutlak URL'si, yığın kodu `haber:<baglanti>`. */
    data class HaberAyrinti(val baglanti: String) : AltEkran
    /** Ankara'nın en iyi yaklaşan maçları (b1 EnIyiMaclarScreen). */
    data object EnIyiMaclar : AltEkran
    /** Kural & hakem işareti hızlı başvuru (v0.4.0, kurallar lane'i). */
    data object KuralBasvuru : AltEkran
    /** Ay/hafta takvimi ve .ics aktarımı (v0.4.0, takvim lane'i). */
    data object Takvim : AltEkran
    /** TBF'deki diğer liglerin haftalık fikstürü (v0.4.0). */
    data object LigFiksturleri : AltEkran
    /** Sezon dağılımı ve Canvas grafikler (v0.4.0, dagilim lane'i). */
    data class SezonDagilimi(val sezon: String? = null) : AltEkran
    /** Genel arama ekranı (b4 AramaScreen). */
    data object Arama : AltEkran
    /** Takım analiz ekranı (b2 TakimAnalizScreen). */
    data class Takim(
        val takimAdi: String,
        val ligAdi: String? = null,
        val grupAdi: String? = null,
        val faaliyetId: Long? = null,
    ) : AltEkran
    /** Hakem / görevli profil ekranı (b6 HakemProfilScreen). */
    data class HakemProfil(val ad: String) : AltEkran
}
