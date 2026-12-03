package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.BaselineSatelliteCatalog
import com.example.data.catalog.BrandCatalog
import com.example.data.local.OfflinePackRepository
import com.example.hardware.IrTransmitterManager
import com.example.network.protocols.LgWebOs2Controller
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Smart Remote Pro`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Smart Remote Pro", context.getString(R.string.app_name))
    }

    @Test
    fun `lg lf631v webos 2 profile and all brands exist`() {
        val lg = BrandCatalog.findBrandById("lg")
        assertNotNull(lg)
        val lf631v = lg!!.models.find { it.id == "lg_lf631v_webos2" }
        assertNotNull(lf631v)
        assertTrue(lf631v!!.isLegacyWebOs2)
        assertTrue(lf631v.requiresLgConnectApps)
        assertTrue(BrandCatalog.brands.size >= 21)
    }

    @Test
    fun `lg webos 2 register payload includes prompt and client key`() {
        val jsonStr = LgWebOs2Controller.buildWebOs2RegisterPayload("abc123key")
        val json = JSONObject(jsonStr)
        assertEquals("register", json.getString("type"))
        val payload = json.getJSONObject("payload")
        assertEquals("PROMPT", payload.getString("pairingType"))
        assertEquals("abc123key", payload.getString("client-key"))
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
    }

    @Test
    fun `gzip compression round trip preserves ir pack`() {
        val lgPack = BrandCatalog.findPackById("ir_lg_nec")!!
        val json = OfflinePackRepository.serializeIrPack(lgPack)
        val compressed = OfflinePackRepository.compressString(json)
        val restored = OfflinePackRepository.decompressBytes(compressed)
        assertEquals(json, restored)
        assertTrue(compressed.size < json.toByteArray().size)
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
