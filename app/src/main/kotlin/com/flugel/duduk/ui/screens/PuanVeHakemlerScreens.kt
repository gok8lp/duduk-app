package com.flugel.duduk.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.DigerLigPuanGrubu
import com.flugel.duduk.data.model.DigerLigPuanSatiri
import com.flugel.duduk.data.model.DigerLigYardimcisi
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.LigKaydi
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.domain.HakemListeOgesi
import com.flugel.duduk.domain.HakemOzeti
import com.flugel.duduk.domain.HakemProfiliHesaplayici
import com.flugel.duduk.domain.HakemRolFiltresi
import com.flugel.duduk.domain.HakemSiralama
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.dudukListeDolgusu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import java.time.Instant
import java.time.format.DateTimeFormatter
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing

// ============================================================================
// HLTV 3.0.67 Koyu Tema Renk ve Ölçü Sabitleri (tasarim-degerleri.md §2, §4, §5)
// Entegrasyon aşamasında com.flugel.duduk.ui.theme.DudukHltvColors / DudukDimens
// içine taşınmak üzere private sabit olarak tanımlanmıştır.
// ============================================================================







/**
 * HLTV Ranking karşılığı: TBF Puan Durumu ekranı.
 * - Üstte HLTV alt çizgili sekmeler ("TBF Sıralaması | Diğer Ligler") ve faaliyet/grup filtre şeritleri
 * - Her grupta HLTV Ranking bölüm başlığı + sağda hafta/sezon tarih çipi
 * - HLTV Ranking satırı (`z9d.java:1185-1328` / `rl2.java:814-980`):
 *   sol sütunda sıra no (`#1` altın `#AD7005`, `#2` gümüş `#A1A1A1`, `#3` bronz `#A73F20`),
 *   `36.dp` takım logosu, ortada takım adı ve altında puan / G-M özeti, sağda işaretli averaj.
 */
@Composable
fun PuanDurumuScreen(
    faaliyetler: List<TbfFaaliyet>,
    seciliFaaliyetId: Long,
    gruplar: List<TbfPuanGrubu>,
    dinamikLigler: Collection<LigKaydi>,
    yenileniyor: Boolean,
    faaliyetSecildiginde: (Long) -> Unit,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    takimLogolari: Map<String, String> = emptyMap(),
    sonGuncellemeMs: Long? = null,
    takimSecildiginde: ((TbfPuanSatiri) -> Unit)? = null,
    digerLigGruplari: List<DigerLigPuanGrubu> = emptyList(),
    kaynakAcildiginde: ((String) -> Unit)? = null,
    digerLigTakimSecildiginde: ((DigerLigPuanGrubu, DigerLigPuanSatiri) -> Unit)? = null,
) {
    // Puan tablosu olan başlıca Ankara faaliyetlerini öne çıkar
    val gosterilenFaaliyetler = remember(faaliyetler) {
        val anaIdler = setOf(22320L, 22328L, 22329L, 22330L, 22331L, 22332L, 22333L)
        faaliyetler.sortedByDescending { it.kimlik in anaIdler }
    }
    val seciliFaaliyet = remember(gosterilenFaaliyetler, seciliFaaliyetId) {
        gosterilenFaaliyetler.firstOrNull { it.kimlik == seciliFaaliyetId }
    }
    var ustSekme by remember { mutableIntStateOf(0) } // 0: TBF Sıralaması, 1: TBF Dışı / Diğer Ligler
    var seciliGrupAdi by rememberSaveable(seciliFaaliyetId) {
        mutableStateOf(gruplar.firstOrNull()?.grup)
    }
    val taninmayanLigler = remember(dinamikLigler) {
        dinamikLigler.filter { it.durum == LigDurumu.TANINMAYAN }
            .distinctBy { "${it.matchType}|${it.league}" }
    }
    val tbfDisiLigler = remember(dinamikLigler) {
        DigerLigYardimcisi.tbfDisiLigleriSuz(dinamikLigler)
    }

    val guncellemeMetni = remember(sonGuncellemeMs) {
        if (sonGuncellemeMs != null && sonGuncellemeMs > 0L) {
            runCatching {
                DateTimeFormatter.ofPattern("dd.MM.yyyy")
                    .withZone(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
                    .format(Instant.ofEpochMilli(sonGuncellemeMs))
            }.getOrNull()
        } else {
            null
        }
    }

    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    LazyColumn(
        state = listeDurumu,
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
        contentPadding = icerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Üst Sekmeler + TBF Faaliyet ve Grup Seçici Şeritleri
        item(key = "puan_ust_panel") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "puan_ust_panel", indeks = 0)
                    .clip(DudukShape.Small)
                    .background(DudukHltvColors.SurfaceLevel1)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
            ) {
                HltvRankingSekmeCubugu(
                    sekmeler = listOf(
                        "TBF Sıralaması (${gosterilenFaaliyetler.size})",
                        "Diğer Ligler (${tbfDisiLigler.size})",
                    ),
                    seciliIndeks = ustSekme,
                    sekmeSecildiginde = { ustSekme = it },
                )

                if (ustSekme == 0) {
                    HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "TBF FAALİYETİ / LİG",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = DudukHltvColors.TextSecondary,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(gosterilenFaaliyetler, key = { it.kimlik }) { f ->
                                HltvSecimCipi(
                                    etiket = f.faaliyetAdi.removePrefix("Ankara "),
                                    secili = f.kimlik == seciliFaaliyetId,
                                    tiklandiginda = { faaliyetSecildiginde(f.kimlik) },
                                )
                            }
                        }

                        if (gruplar.size > 1) {
                            Text(
                                text = "GRUP (${gruplar.size})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                color = DudukHltvColors.TextSecondary,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item(key = "grup_tumu") {
                                    HltvSecimCipi(
                                        etiket = "Tüm Gruplar (${gruplar.size})",
                                        secili = seciliGrupAdi == null,
                                        tiklandiginda = { seciliGrupAdi = null },
                                    )
                                }
                                items(gruplar, key = { it.grup }) { g ->
                                    HltvSecimCipi(
                                        etiket = g.grup.removePrefix("ANKARA "),
                                        secili = g.grup == seciliGrupAdi,
                                        tiklandiginda = {
                                            seciliGrupAdi = if (seciliGrupAdi == g.grup) null else g.grup
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (ustSekme == 0) {
            if (yenileniyor && gruplar.isEmpty()) {
                item(key = "puan_iskelet") { IskeletGorunumu(3) }
            } else if (gruplar.isEmpty()) {
                item(key = "puan_bos") {
                    BosDurumKarti(
                        baslik = "Bu lig için TBF puan tablosu boş",
                        aciklama = "Seçilen faaliyette henüz oynanmış grup tablosu yayınlanmamış veya aşağı çekerek yenileyebilirsiniz.",
                    )
                }
            } else {
                val gosterilenGruplar = gruplar.filter { seciliGrupAdi == null || it.grup == seciliGrupAdi }
                itemsIndexed(gosterilenGruplar, key = { _, g -> g.grup }) { indeks, grup ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "puan_grup_${grup.grup}", indeks = indeks + 1),
                    ) {
                        PuanGrubuKarti(
                            grup = grup,
                            sezonAdi = seciliFaaliyet?.sezonAdi?.takeIf { it.isNotBlank() } ?: "2026-2027",
                            guncellemeTarihi = guncellemeMetni,
                            takimLogolari = takimLogolari,
                            takimSecildiginde = takimSecildiginde,
                        )
                    }
                }
            }

            if (taninmayanLigler.isNotEmpty()) {
                item(key = "puan_taninmayan_alt") {
                    TaninmayanLiglerKarti(taninmayanLigler)
                }
            }
        } else {
            item(key = "diger_ligler_bolumu") {
                DigerLiglerPuanBolumu(
                    gruplar = digerLigGruplari,
                    tbfDisiLigler = tbfDisiLigler,
                    yukleniyor = yenileniyor && digerLigGruplari.isEmpty(),
                    hataMesaji = null,
                    kaynakAcildiginde = kaynakAcildiginde,
                    takimSecildiginde = digerLigTakimSecildiginde,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

/**
 * HLTV Ranking Grup Bölümü + Sıralama Satırları (`z9d.java:1185-1328`, `rl2.java:814-980`):
 * - Üstte Bölüm Başlığı (`grup.grup`) ve sağda Tarih / Hafta Çipi (`"7. Hafta · 2026-2027"`)
 * - Altında HLTV Level-1 kutu içinde sıralama satırları:
 *   Sıra No (`#1` altın, `#2` gümüş, `#3` bronz, `#4+` gri) | `36.dp` Takım Logosu |
 *   Takım Adı + altında Puan / G-M / O / A-Y | Sağda Averaj (`+146` / `-32`).
 */
@Composable
private fun PuanGrubuKarti(
    grup: TbfPuanGrubu,
    sezonAdi: String,
    guncellemeTarihi: String?,
    takimLogolari: Map<String, String>,
    takimSecildiginde: ((TbfPuanSatiri) -> Unit)?,
) {
    var acikTakimAdi by remember(grup.grup) { mutableStateOf<String?>(null) }
    val hafta = grup.standings.firstOrNull()?.hafta
    val tarihCipiMetni = remember(hafta, grup.weeksByGroup, sezonAdi, guncellemeTarihi) {
        val haftaParca = when {
            hafta != null && hafta > 0 -> "$hafta. Hafta"
            grup.weeksByGroup.isNotEmpty() -> "${grup.weeksByGroup.last()}. Hafta"
            else -> null
        }
        val tarihParca = guncellemeTarihi ?: sezonAdi
        if (haftaParca != null) "$haftaParca · $tarihParca" else tarihParca
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // HLTV Ranking Bölüm Başlığı + Tarih Çipi
        HltvBolumBasligiVeTarihCipi(
            baslik = grup.grup.removePrefix("ANKARA "),
            cipMetni = tarihCipiMetni,
        )

        // HLTV Sıralama Listesi Kartı
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(DudukShape.Small)
                .background(DudukHltvColors.SurfaceLevel1)
                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
        ) {
            grup.standings.forEachIndexed { indeks, s ->
                val secili = acikTakimAdi == s.takimAdi
                val siraRengi = hltvSiraRengi(s.sira, vurgulananKullanici = false)
                val avMetin = if (s.averaj >= 0) "+${s.averaj}" else "${s.averaj}"
                val avRengi = when {
                    s.averaj > 0 -> DudukHltvColors.WinBarGreen
                    s.averaj < 0 -> DudukHltvColors.AlertCoral
                    else -> DudukHltvColors.TextSecondary
                }
                val logo = s.teamLogo.takeIf { it.isNotBlank() } ?: takimLogolari[s.takimAdi]

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (secili) DudukHltvColors.SelectedRowBg else DudukHltvColors.SurfaceLevel1)
                        .dudukTiklanabilir {
                            acikTakimAdi = if (secili) null else s.takimAdi
                            takimSecildiginde?.invoke(s)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // 1. Sıra No (`z9d.java:1243-1276`)
                        Box(
                            modifier = Modifier.width(DudukDimens.rankColumnWidth),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = "#${s.sira}",
                                fontSize = 13.sp,
                                fontWeight = if (s.sira <= 3) FontWeight.Bold else FontWeight.SemiBold,
                                color = siraRengi,
                            )
                        }

                        // 2. Takım Logosu (`z9d.java:1294`)
                        TakimLogosu(
                            takimAdi = s.takimAdi,
                            logoUrl = logo,
                            boyut = DudukDimens.teamLogoRanking,
                        )

                        Spacer(Modifier.width(12.dp))

                        // 3. Orta Sütun: Takım Adı + Altında Puan / G-M (`rl2.java:942-959`)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = s.takimAdi,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DudukHltvColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val altBilgi = buildString {
                                append("${s.puan} Puan · ${s.g}G-${s.m}M · ${s.o}O (${s.a}:${s.y})")
                                if (s.ihrac > 0) append(" · İhraç")
                            }
                            Text(
                                text = altBilgi,
                                fontSize = 12.sp,
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // 4. Sağ Sütun: Averaj (`z9d.java:1308`)
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = avMetin,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = avRengi,
                            )
                            Text(
                                text = "AV",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DudukHltvColors.TextSecondary,
                            )
                        }
                    }

                    // Satıra tıklandığında açılan detaylı TBF istatistik şeridi
                    AnimatedVisibility(
                        visible = secili,
                        enter = expandVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeIn(tween(DudukHareket.SURE_HIZLI_MS)),
                        exit = shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeOut(tween(DudukHareket.SURE_HIZLI_MS)),
                    ) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(DudukShape.Chip)
                                    .background(DudukHltvColors.SurfaceLevel2)
                                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HltvDetayMetrik("Oynanan", "${s.o}")
                                HltvDetayMetrik("Galibiyet", "${s.g}")
                                HltvDetayMetrik("Mağlubiyet", "${s.m}")
                                HltvDetayMetrik("Atılan", "${s.a}")
                                HltvDetayMetrik("Yenen", "${s.y}")
                                HltvDetayMetrik("Puan", "${s.puan}")
                            }
                        }
                    }
                }

                if (indeks < grup.standings.lastIndex) {
                    HorizontalDivider(
                        thickness = DudukDimens.dividerThickness,
                        color = DudukHltvColors.ListDivider,
                    )
                }
            }
        }
    }
}

@Composable
private fun TaninmayanLiglerKarti(taninmayanLigler: List<LigKaydi>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Tanınmayan / TBF Dışı Ligler (${taninmayanLigler.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DudukHltvColors.TextPureWhite,
            )
            Box(
                modifier = Modifier
                    .clip(DudukShape.Chip)
                    .background(DudukHltvColors.SurfaceLevel2)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "Özel / Okul",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
        Text(
            text = "Dinamik olarak atamalarda görülen ancak TBF resmî puan durumu kaynağı bulunmayan özel/okul ligleri:",
            fontSize = 12.sp,
            color = DudukHltvColors.TextSecondary,
        )
        HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
        taninmayanLigler.forEach { l ->
            Text(
                text = "• [${l.matchType}] ${l.league}" + (l.grup?.let { " (Grup $it)" } ?: ""),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = DudukHltvColors.TextPrimary,
            )
        }
    }
}

/**
 * HLTV Players / Ranking karşılığı: Hakemler ve masa görevlileri ekranı.
 * - Üst cam panel: rol süzgeci (veride varsa: Tümü · Başhakem · Yardımcı · Masa),
 *   Türkçe karakter katlamalı arama kutusu (`AdKarsilastirma.katla`),
 *   sıralama seçici (Maç Sayısı · Ad · Son Maç), lig süzgeç çipleri ve Türkçe A–Z harf şeridi.
 * - Satırlar: sıra no, dairesel baş harf avatarı, ad (+ kullanıcıysa `"SİZ"` rozeti),
 *   rol/partner/lig özeti, sağda toplam maç sayısı ve son maç tarihi.
 */
private data class HakemlerMeta(
    val hakemOzetHaritasi: Map<String, HakemOzeti> = emptyMap(),
    val mevcutRoller: List<HakemRolFiltresi> = listOf(HakemRolFiltresi.TUMU),
    val mevcutLigler: List<String> = emptyList(),
    val mevcutHarfler: Set<String> = emptySet(),
    val genelSiraHaritasi: Map<String, Int> = emptyMap(),
)

@Composable
fun HakemlerScreen(
    hakemler: List<HakemOzeti>,
    kullaniciAdi: String,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    maclar: Collection<ArsivMaci> = emptyList(),
    hakemListeOgeleri: List<HakemListeOgesi>? = null,
    hakemSecildiginde: ((HakemOzeti) -> Unit)? = null,
    profilSecildiginde: ((String) -> Unit)? = null,
) {
    var arama by rememberSaveable { mutableStateOf("") }
    var rolFiltresi by rememberSaveable { mutableStateOf(HakemRolFiltresi.TUMU) }
    var seciliLig by rememberSaveable { mutableStateOf<String?>(null) }
    var seciliHarf by rememberSaveable { mutableStateOf<String?>(null) }
    var siralama by rememberSaveable { mutableStateOf(HakemSiralama.MAC_SAYISI) }
    var acikHakemAdi by remember { mutableStateOf<String?>(null) }

    val yedekOgeler by produceState(
        initialValue = emptyList(),
        hakemListeOgeleri,
        maclar,
        hakemler,
    ) {
        if (hakemListeOgeleri == null) {
            value = withContext(Dispatchers.Default) {
                HakemProfiliHesaplayici.listeOlustur(maclar = maclar, yedekOzetler = hakemler)
            }
        }
    }
    val tumOgeler = hakemListeOgeleri ?: yedekOgeler

    val meta by produceState(
        initialValue = HakemlerMeta(),
        tumOgeler,
        hakemler,
    ) {
        value = withContext(Dispatchers.Default) {
            HakemlerMeta(
                hakemOzetHaritasi = hakemler.associateBy { AdKarsilastirma.anahtar(it.ad) },
                mevcutRoller = HakemProfiliHesaplayici.mevcutRoller(tumOgeler),
                mevcutLigler = HakemProfiliHesaplayici.mevcutLigler(tumOgeler),
                mevcutHarfler = HakemProfiliHesaplayici.mevcutBasHarfler(tumOgeler),
                genelSiraHaritasi = tumOgeler.mapIndexed { idx, h -> h.aramaAnahtari to (idx + 1) }.toMap(),
            )
        }
    }
    val hakemOzetHaritasi = meta.hakemOzetHaritasi
    val mevcutRoller = meta.mevcutRoller
    val mevcutLigler = meta.mevcutLigler
    val mevcutHarfler = meta.mevcutHarfler

    val etkinRol = if (rolFiltresi in mevcutRoller) rolFiltresi else HakemRolFiltresi.TUMU
    val etkinLig = seciliLig?.takeIf { it in mevcutLigler }
    val etkinHarf = seciliHarf?.takeIf { it in mevcutHarfler }

    val genelSiraHaritasi = meta.genelSiraHaritasi

    val suzulmus by produceState(
        initialValue = emptyList(),
        tumOgeler,
        arama,
        etkinRol,
        etkinLig,
        etkinHarf,
        siralama,
    ) {
        value = withContext(Dispatchers.Default) {
            HakemProfiliHesaplayici.listeFiltreleVeSirala(
                ogeler = tumOgeler,
                arama = arama,
                rolFiltresi = etkinRol,
                ligFiltresi = etkinLig,
                harfFiltresi = etkinHarf,
                siralama = siralama,
            )
        }
    }

    val aktifFiltreVar = arama.isNotBlank() ||
        etkinRol != HakemRolFiltresi.TUMU ||
        etkinLig != null ||
        etkinHarf != null

    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    LazyColumn(
        state = listeDurumu,
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
        contentPadding = icerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
    ) {
        // 1. Üst Cam Kontrol Paneli: Rol Sekmeleri/Çipleri, Arama, Sıralama, Lig ve Harf Şeridi
        item(key = "hakemler_ust_panel") {
            DudukCamYuzey(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "hakemler_ust_panel", indeks = 0),
                sekil = DudukShape.Small,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (mevcutRoller.size > 1) {
                        HltvRankingSekmeCubugu(
                            sekmeler = mevcutRoller.map { rol ->
                                val adet = when (rol) {
                                    HakemRolFiltresi.TUMU -> tumOgeler.size
                                    HakemRolFiltresi.BASHAKEM -> tumOgeler.count { it.basHakemMi }
                                    HakemRolFiltresi.YARDIMCI -> tumOgeler.count { it.yardimciMi }
                                    HakemRolFiltresi.MASA -> tumOgeler.count { it.masaGorevlisiMi }
                                }
                                "${rol.etiket} ($adet)"
                            },
                            seciliIndeks = mevcutRoller.indexOf(etkinRol).coerceAtLeast(0),
                            sekmeSecildiginde = { idx ->
                                rolFiltresi = mevcutRoller.getOrElse(idx) { HakemRolFiltresi.TUMU }
                            },
                        )
                        HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                    }

                    // Türkçe karakter katlamalı arama kutusu
                    OutlinedTextField(
                        value = arama,
                        onValueChange = { arama = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.md),
                        shape = DudukShape.Chip,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = DudukHltvColors.TextSecondary,
                            )
                        },
                        trailingIcon = if (arama.isNotEmpty()) {
                            {
                                IconButton(onClick = { arama = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = "Aramayı temizle",
                                        tint = DudukHltvColors.TextSecondary,
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        placeholder = {
                            Text(
                                text = "Hakem veya görevli ara (${tumOgeler.size})…",
                                color = DudukHltvColors.TextSecondary,
                                style = DudukHltvType.BodyMedium13,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DudukHltvColors.TextPureWhite,
                            unfocusedTextColor = DudukHltvColors.TextPrimary,
                            focusedContainerColor = DudukHltvColors.BgPrimary,
                            unfocusedContainerColor = DudukHltvColors.BgPrimary,
                            focusedBorderColor = DudukHltvColors.BrandBlue,
                            unfocusedBorderColor = DudukHltvColors.BorderLevel2,
                            cursorColor = DudukHltvColors.BrandBlue,
                        ),
                        singleLine = true,
                    )

                    // Sıralama seçici + Lig filtre çipleri + Türkçe Harf Şeridi
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = DudukSpacing.base, end = DudukSpacing.base, bottom = DudukSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                    ) {
                        // Sıralama seçici
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                        ) {
                            Text(
                                text = "SIRALA",
                                style = DudukHltvType.BadgeMicro,
                                color = DudukHltvColors.TextSecondary,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                                items(HakemSiralama.entries, key = { it.name }) { secenek ->
                                    HltvSecimCipi(
                                        etiket = secenek.etiket,
                                        secili = siralama == secenek,
                                        tiklandiginda = { siralama = secenek },
                                    )
                                }
                            }
                        }

                        // Lig süzgeci çipleri (veride varsa)
                        if (mevcutLigler.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                                item(key = "hakem_lig_tumu") {
                                    HltvSecimCipi(
                                        etiket = "Tüm Ligler",
                                        secili = etkinLig == null,
                                        tiklandiginda = { seciliLig = null },
                                    )
                                }
                                items(mevcutLigler, key = { it }) { lig ->
                                    HltvSecimCipi(
                                        etiket = lig,
                                        secili = etkinLig == lig,
                                        tiklandiginda = {
                                            seciliLig = if (etkinLig == lig) null else lig
                                        },
                                    )
                                }
                            }
                        }

                        // Türkçe Harf Şeridi (HLTV Players All A B C… karşılığı)
                        if (mevcutHarfler.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
                                item(key = "harf_tumu") {
                                    HakemHarfCipi(
                                        harf = "Tümü",
                                        secili = etkinHarf == null,
                                        etkin = true,
                                        tiklandiginda = { seciliHarf = null },
                                    )
                                }
                                items(HakemProfiliHesaplayici.TURKCE_HARFLER, key = { it }) { harf ->
                                    val varMi = harf in mevcutHarfler
                                    HakemHarfCipi(
                                        harf = harf,
                                        secili = etkinHarf == harf,
                                        etkin = varMi,
                                        tiklandiginda = {
                                            seciliHarf = if (etkinHarf == harf) null else harf
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Bölüm Başlığı + Görevli Sayısı Çipi + Filtre Temizle
        item(key = "hakemler_bolum_basligi") {
            Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
                HltvBolumBasligiVeTarihCipi(
                    baslik = when (etkinRol) {
                        HakemRolFiltresi.TUMU -> "Ankara Görevli Listesi"
                        HakemRolFiltresi.BASHAKEM -> "Başhakem (1. Hakem) Sıralaması"
                        HakemRolFiltresi.YARDIMCI -> "Yardımcı Hakem (2H/3H)"
                        HakemRolFiltresi.MASA -> "Masa Görevlileri"
                    },
                    cipMetni = "${suzulmus.size} Görevli",
                )
                if (aktifFiltreVar) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = "Filtreleri temizle",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.LinkCyan,
                            modifier = Modifier
                                .clip(DudukShape.ExtraSmall)
                                .dudukTiklanabilir {
                                    arama = ""
                                    rolFiltresi = HakemRolFiltresi.TUMU
                                    seciliLig = null
                                    seciliHarf = null
                                }
                                .padding(horizontal = DudukSpacing.xs, vertical = DudukSpacing.xxs),
                        )
                    }
                }
            }
        }

        // 3. Görevli Satırları
        if (suzulmus.isEmpty()) {
            item(key = "hakemler_bos") {
                BosDurumKarti(
                    baslik = if (aktifFiltreVar) "Süzgece uygun görevli bulunamadı" else "Henüz hakem kaydı oluşmadı",
                    aciklama = if (aktifFiltreVar) {
                        "Arama veya seçili lig/rol/harf filtresiyle eşleşen hakem yok. Filtreleri temizleyerek tüm listeyi görebilirsiniz."
                    } else {
                        "Aşağı çekerek assignr atamalarını yenilediğinizde tüm hakemlerin maç sayıları burada sıralanır."
                    },
                )
            }
        } else {
            itemsIndexed(suzulmus, key = { _, o -> o.aramaAnahtari }) { indeks, oge ->
                val benMiyim = AdKarsilastirma.ayniKisi(kullaniciAdi, oge.ad)
                val siraNo = if (!aktifFiltreVar && siralama == HakemSiralama.MAC_SAYISI) {
                    genelSiraHaritasi[oge.aramaAnahtari] ?: (indeks + 1)
                } else {
                    indeks + 1
                }
                val acik = profilSecildiginde == null && acikHakemAdi == oge.ad

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(
                            anahtar = "hakem_satir_${oge.aramaAnahtari}",
                            indeks = indeks,
                        ),
                ) {
                    HltvHakemSiralamaSatiri(
                        hakem = oge,
                        siraNo = siraNo,
                        benMiyim = benMiyim,
                        detayAcik = acik,
                        profilOkGoster = profilSecildiginde != null,
                        tiklandiginda = {
                            if (profilSecildiginde != null) {
                                profilSecildiginde(oge.ad)
                            } else {
                                acikHakemAdi = if (acik) null else oge.ad
                            }
                            hakemOzetHaritasi[AdKarsilastirma.anahtar(oge.ad)]?.let { ozet ->
                                hakemSecildiginde?.invoke(ozet)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HakemHarfCipi(
    harf: String,
    secili: Boolean,
    etkin: Boolean,
    tiklandiginda: () -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val zemin by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.RowOdd,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "harfCipiZemin",
    )
    val kenarlik = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderSubtle
    val metinRengi = when {
        secili -> DudukHltvColors.LinkCyan
        etkin -> DudukHltvColors.TextPrimary
        else -> DudukHltvColors.TextSecondary
    }

    Box(
        modifier = Modifier
            .alpha(if (etkin || secili) 1f else 0.35f)
            .clip(DudukShape.Chip)
            .background(zemin)
            .border(DudukDimens.cardBorderWidth, kenarlik, DudukShape.Chip)
            .then(if (etkin) Modifier.dudukTiklanabilir(tiklandi = tiklandiginda) else Modifier)
            .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = harf,
            style = DudukHltvType.Numeric13,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.SemiBold,
            color = metinRengi,
            maxLines = 1,
        )
    }
}

/**
 * HLTV Players / Ranking Satırı Düzeninde Tekil Hakem Satırı:
 * - Sıra No (`#1`, `#2`, `#3` madalya renkleri; kullanıcıysa mavi vurgu)
 * - `36.dp` dairesel baş harf avatarı
 * - Orta sütun: Hakem adı (+ kullanıcıysa `"SİZ"` rozeti), altında rol dağılımı, en sık partner ve ligler
 * - Sağ sütun: Toplam maç sayısı + son maç tarihi.
 */
@Composable
private fun HltvHakemSiralamaSatiri(
    hakem: HakemListeOgesi,
    siraNo: Int,
    benMiyim: Boolean,
    detayAcik: Boolean,
    profilOkGoster: Boolean,
    tiklandiginda: () -> Unit,
) {
    val siraRengi = hltvSiraRengi(siraNo, vurgulananKullanici = benMiyim)
    val basHarfler = remember(hakem.ad) { HakemProfiliHesaplayici.basHarflerRozeti(hakem.ad) }
    val rolOzeti = remember(hakem) {
        buildList {
            if (hakem.birinciHakemSayisi > 0) add("1H (${hakem.birinciHakemSayisi})")
            if (hakem.ikinciHakemSayisi > 0) add("2H (${hakem.ikinciHakemSayisi})")
            if (hakem.ucuncuHakemSayisi > 0) add("3H (${hakem.ucuncuHakemSayisi})")
            if (hakem.masaSayisi > 0) add("Masa (${hakem.masaSayisi})")
        }.joinToString(" · ").ifEmpty { "Görevli" }
    }
    val sonTarihMetni = remember(hakem.sonMacTarihi) {
        hakem.sonMacTarihi?.let { HakemProfiliHesaplayici.tarihGosterim(it) }
    }

    DudukCamYuzey(
        modifier = Modifier
            .fillMaxWidth()
            .dudukTiklanabilir(tiklandi = tiklandiginda),
        sekil = DudukShape.Small,
        secili = benMiyim || detayAcik,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            if (benMiyim) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(DudukHltvColors.BrandBlue),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 1. Sıra No
                    Box(
                        modifier = Modifier.width(36.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = "#$siraNo",
                            style = DudukHltvType.Numeric13,
                            fontWeight = if (siraNo <= 3 || benMiyim) FontWeight.Bold else FontWeight.SemiBold,
                            color = siraRengi,
                        )
                    }

                    // 2. Dairesel Baş Harf Avatarı (`36.dp`)
                    Box(
                        modifier = Modifier
                            .size(DudukDimens.teamLogoRanking)
                            .clip(CircleShape)
                            .background(if (benMiyim) DudukHltvColors.BrandBlue else DudukHltvColors.SurfaceLevel2)
                            .border(
                                width = DudukDimens.cardBorderWidth,
                                color = if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.BorderLevel2,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = basHarfler,
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.TextPureWhite,
                        )
                    }

                    Spacer(Modifier.width(DudukSpacing.lg))

                    // 3. Orta Sütun: Ad + Pozisyon/Rol + En sık partner + Ligler
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                        ) {
                            Text(
                                text = hakem.ad,
                                style = DudukHltvType.BodyMediumBold13,
                                fontWeight = if (benMiyim) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (benMiyim) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (benMiyim) {
                                DudukRozet(metin = "SİZ", tur = DudukRozetTuru.VURGU)
                            }
                        }

                        Text(
                            text = rolOzeti,
                            style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        val partner = hakem.enSikPartner
                        if (partner != null) {
                            Text(
                                text = "Partner: ${partner.hakemAdi} (${partner.birlikteMacSayisi})",
                                style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp),
                                color = DudukHltvColors.LinkCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (hakem.ligler.isNotEmpty()) {
                            Text(
                                text = hakem.ligler.entries.joinToString(", ") { "${it.key} (${it.value})" },
                                style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                                color = DudukHltvColors.TextFadedLevel3,
                                maxLines = if (detayAcik) 4 else 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.width(DudukSpacing.md))

                    // 4. Sağ Sütun: Maç Sayısı + Son Maç Tarihi
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "${hakem.toplamMac} Maç",
                                style = DudukHltvType.Numeric13,
                                color = if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.TextPureWhite,
                            )
                            if (sonTarihMetni != null) {
                                Text(
                                    text = sonTarihMetni,
                                    style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                                    color = DudukHltvColors.TextSecondary,
                                )
                            }
                        }
                        if (profilOkGoster) {
                            Spacer(Modifier.width(DudukSpacing.xs))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Profili aç",
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier.size(DudukDimens.rowIcon),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = detayAcik && (hakem.tumPartnerler.isNotEmpty() || hakem.ligler.size > 1),
                    enter = expandVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeIn(tween(DudukHareket.SURE_HIZLI_MS)),
                    exit = shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeOut(tween(DudukHareket.SURE_HIZLI_MS)),
                ) {
                    Column {
                        Spacer(Modifier.height(DudukSpacing.md))
                        DudukAyirici()
                        Spacer(Modifier.height(DudukSpacing.md))
                        if (hakem.tumPartnerler.isNotEmpty()) {
                            Text(
                                text = "Partnerler: " + hakem.tumPartnerler.take(5).joinToString(" · ") {
                                    "${it.hakemAdi} (${it.birlikteMacSayisi})"
                                },
                                style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal),
                                color = DudukHltvColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * HLTV Ranking Bölüm Başlığı + Sağda Tarih/Hafta Çipi (`play-store-gorselleri.md:16`).
 */
@Composable
private fun HltvBolumBasligiVeTarihCipi(
    baslik: String,
    cipMetni: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(DudukHltvColors.BrandBlue),
            )
            Text(
                text = baslik,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .clip(DudukShape.Chip)
                .background(DudukHltvColors.SurfaceLevel2)
                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = cipMetni,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HltvRankingSekmeCubugu(
    sekmeler: List<String>,
    seciliIndeks: Int,
    sekmeSecildiginde: (Int) -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val guvenliIndeks = seciliIndeks.coerceIn(0, (sekmeler.size - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(DudukHltvColors.SurfaceLevel1),
    ) {
        val sekmeSayisi = sekmeler.size.coerceAtLeast(1)
        val sekmeGenisligi = maxWidth / sekmeSayisi
        val gostergeOfsetState = animateDpAsState(
            targetValue = sekmeGenisligi * guvenliIndeks,
            animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
            label = "puanSekmeOfset",
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            sekmeler.forEachIndexed { indeks, baslik ->
                val secili = indeks == guvenliIndeks
                val metinRengi by animateColorAsState(
                    targetValue = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "puanSekmeRenk",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .dudukTiklanabilir { sekmeSecildiginde(indeks) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = baslik,
                        fontSize = 13.sp,
                        fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                        color = metinRengi,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.5.dp))
                }
            }
        }

        if (sekmeler.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(gostergeOfsetState.value.roundToPx(), 0) }
                    .width(sekmeGenisligi)
                    .height(2.5.dp)
                    .background(DudukHltvColors.BrandBlue),
            )
        }
    }
}

@Composable
private fun HltvSecimCipi(
    etiket: String,
    secili: Boolean,
    tiklandiginda: () -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val zemin by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.RowOdd,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "secimCipiZemin",
    )
    val kenarlik by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderSubtle,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "secimCipiKenar",
    )
    val metinRengi by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "secimCipiMetin",
    )

    Box(
        modifier = Modifier
            .clip(DudukShape.Chip)
            .background(zemin)
            .border(DudukDimens.cardBorderWidth, kenarlik, DudukShape.Chip)
            .dudukTiklanabilir(tiklandi = tiklandiginda)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = etiket,
            fontSize = 12.sp,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
            color = metinRengi,
            maxLines = 1,
        )
    }
}

@Composable
private fun HltvDetayMetrik(etiket: String, deger: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = deger,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = DudukHltvColors.TextPureWhite,
        )
        Text(
            text = etiket,
            fontSize = 9.sp,
            color = DudukHltvColors.TextSecondary,
        )
    }
}

private fun hltvSiraRengi(sira: Int, vurgulananKullanici: Boolean): Color = when {
    sira == 1 -> DudukHltvColors.RankGold
    sira == 2 -> DudukHltvColors.RankSilver
    sira == 3 -> DudukHltvColors.RankBronze
    vurgulananKullanici -> DudukHltvColors.LinkCyan
    else -> DudukHltvColors.TextSecondary
}
