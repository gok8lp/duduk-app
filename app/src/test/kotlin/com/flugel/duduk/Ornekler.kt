package com.flugel.duduk

import java.io.File

/** docs/samples altındaki örnek yanıtlar (build.gradle.kts → systemProperty "duduk.samples"). */
object Ornekler {
    val kok: File by lazy {
        val yol = System.getProperty("duduk.samples") ?: "../docs/samples"
        File(yol).also { require(it.isDirectory) { "Örnek klasörü yok: ${it.absolutePath}" } }
    }

    fun oku(yol: String): String = File(kok, yol).readText(Charsets.UTF_8)
}
