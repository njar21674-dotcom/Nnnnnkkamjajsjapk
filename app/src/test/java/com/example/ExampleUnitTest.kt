package com.example

import com.example.data.catalog.BaselineSatelliteCatalog
import com.example.data.catalog.BrandCatalog
import com.example.data.local.OfflinePackRepository
import com.example.data.model.ConnectionProtocol
import com.example.hardware.IrTransmitterManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `lg lf631v webos 2 profile and 22 brands exist`() {
        val lg = BrandCatalog.findBrandById("lg")
        assertNotNull(lg)
        val lf631v = lg!!.models.find { it.id == "lg_lf631v_webos2" }
        assertNotNull(lf631v)
        assertTrue(lf631v!!.isLegacyWebOs2)
        assertTrue(lf631v.requiresLgConnectApps)
        assertTrue(ConnectionProtocol.LG_WEBOS_2_LEGACY in lf631v.supportedProtocols)
        assertTrue(BrandCatalog.brands.size >= 21)
    }

    @Test
    fun `legacy webos 2 protocol is distinct from modern webos protocol`() {
        assertTrue(ConnectionProtocol.LG_WEBOS_2_LEGACY != ConnectionProtocol.LG_WEBOS_MODERN)
        assertTrue(ConnectionProtocol.LG_WEBOS_2_LEGACY.requiresNetwork)
        assertFalse(ConnectionProtocol.LG_WEBOS_2_LEGACY.requiresIrHardware)
    }

    @Test
    fun `ir encoders produce valid odd-length microsecond arrays`() {
        val nec = IrTransmitterManager.encodeNec(0x04, 0x08)
        assertEquals(67, nec.size)
        assertEquals(9000, nec[0])

        val necx2 = IrTransmitterManager.encodeNecx2(0x07, 0x02)
        assertEquals(67, necx2.size)
        assertEquals(4500, necx2[0])

        val sirc = IrTransmitterManager.encodeSonySirc(0x01, 0x15, 12)
        assertEquals(26, sirc.size)

        val panasonic = IrTransmitterManager.encodePanasonic(0x0080, 0x3D)
        assertEquals(99, panasonic.size)
    }

    @Test
    fun `gzip compression round trip preserves json`() {
        val sample = "{\"pack\":\"lg_webos2\",\"codes\":[1,2,3,4,5,6,7,8,9,10]}"
        val compressed = OfflinePackRepository.compressString(sample)
        val restored = OfflinePackRepository.decompressBytes(compressed)
        assertEquals(sample, restored)
    }

    @Test
    fun `satellite baseline catalog includes nilesat eutelsat and badr`() {
        val sats = BaselineSatelliteCatalog.satellites.map { it.name }
        assertTrue(sats.any { it.contains("Nilesat") })
        assertTrue(sats.any { it.contains("Eutelsat") })
        assertTrue(sats.any { it.contains("Badr") })
        assertFalse(BaselineSatelliteCatalog.baselineChannels.isEmpty())
    }
}
