package com.flugel.duduk.data.repo

import com.flugel.duduk.data.model.Salon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SalonBulucuTest {

    @Test
    fun `yolTarifiUri koordinat varsa google navigation URI uretir`() {
        val salon = Salon(
            name = "MEB SPOR SALONU",
            aliases = listOf("MEB"),
            lat = 39.9334,
            lng = 32.8597,
        )

        assertEquals("google.navigation:q=39.9334,32.8597", SalonBulucu.yolTarifiUri(salon))
        assertEquals("google.navigation:q=39.9334,32.8597", SalonBulucu.yolTarifiUri("MEB", salon))
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=39.9334,32.8597",
            SalonBulucu.webYolTarifiUrl("MEB", salon),
        )
    }

    @Test
    fun `yolTarifiUri koordinat yoksa https maps dir URL uretir`() {
        val koordinatsizSalon = Salon(name = "BİLİNMEYEN SALON", lat = null, lng = null)

        val uriSalonlu = SalonBulucu.yolTarifiUri(koordinatsizSalon)
        assertTrue(uriSalonlu.startsWith("https://www.google.com/maps/dir/?api=1&destination="))
        assertTrue(uriSalonlu.contains("Ankara"))

        val uriSalonsuz = SalonBulucu.yolTarifiUri("ALTINDAĞ SPOR SALONU", null)
        assertTrue(uriSalonsuz.startsWith("https://www.google.com/maps/dir/?api=1&destination="))
        assertTrue(uriSalonsuz.contains("ALTINDA"))
    }
}
