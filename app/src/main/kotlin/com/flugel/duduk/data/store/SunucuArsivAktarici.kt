package com.flugel.duduk.data.store

import com.flugel.duduk.data.model.Arsiv

/** Sunucuda biriken eski kayıtları alır; yerel değişiklik/iptal ve bildirim geçmişi korunur. */
object SunucuArsivAktarici {
    fun birlestir(yerel: Arsiv, sunucu: Arsiv): Arsiv = yerel.copy(
        maclar = sunucu.maclar + yerel.maclar,
        haftalar = sunucu.haftalar + yerel.haftalar,
        ligler = sunucu.ligler + yerel.ligler,
        takimLogolari = sunucu.takimLogolari + yerel.takimLogolari,
    )
}
