package com.dokanerhisab.app

import com.dokanerhisab.app.domain.EntryType
import com.dokanerhisab.app.domain.Wallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ModelsTest {

    @Test
    fun walletChoices_activeOnlyByDefault() {
        val keys = Wallet.choices("telecom_main").map { it.key }
        assertEquals(listOf("telecom_main", "telecom_drive", "bkash", "teletalk"), keys)
        assertFalse(keys.contains("telecom"))
    }

    @Test
    fun walletChoices_includeLegacyWhenEditingLegacy() {
        val keys = Wallet.choices("telecom").map { it.key }
        assertEquals(listOf("telecom_main", "telecom_drive", "bkash", "teletalk", "telecom"), keys)
    }

    @Test
    fun walletLabelsAndTelecomLoadType() {
        assertEquals("টেলিকম মেইন", Wallet.label("telecom_main"))
        assertEquals("টেলিকম ড্রাইভ", Wallet.label("telecom_drive"))
        assertEquals("টেলিকম (পুরোনো)", Wallet.label("telecom"))
        assertEquals(EntryType.TelecomLoad, EntryType.fromKey("telecom_load"))
        assertEquals("TL", EntryType.TelecomLoad.numberPrefix)
    }
}
