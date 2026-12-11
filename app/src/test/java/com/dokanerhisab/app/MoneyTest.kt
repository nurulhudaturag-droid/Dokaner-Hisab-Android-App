package com.dokanerhisab.app

import com.dokanerhisab.app.domain.Bangla
import com.dokanerhisab.app.domain.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun parseTakaToPaisa_basic() {
        assertEquals(1250L, Money.parseTakaToPaisa("12.50"))
        assertEquals(1250L, Money.parseTakaToPaisa("12.5"))
        assertEquals(1200L, Money.parseTakaToPaisa("12"))
        assertEquals(0L, Money.parseTakaToPaisa(""))
        assertEquals(100L, Money.parseTakaToPaisa("৳ ১"))
    }

    @Test
    fun parseTakaToPaisa_bengaliDigitsAndSeparators() {
        assertEquals(123456L, Money.parseTakaToPaisa("১,২৩৪.৫৬"))
        assertEquals(12345600L, Money.parseTakaToPaisa("1,23,456"))
    }

    @Test
    fun parseTakaToPaisa_negative() {
        assertEquals(-1250L, Money.parseTakaToPaisa("-12.50"))
    }

    @Test
    fun parseTakaToPaisa_invalid() {
        assertNull(Money.parseTakaToPaisa("abc"))
        assertNull(Money.parseTakaToPaisa("1.234"))
        assertNull(Money.parseTakaToPaisa("12..5"))
    }

    @Test
    fun groupIndian_lakhCrore() {
        assertEquals("12,34,567", Money.groupIndian("1234567"))
        assertEquals("12,34,56,789", Money.groupIndian("123456789"))
        assertEquals("567", Money.groupIndian("567"))
        assertEquals("1,00,000", Money.groupIndian("100000"))
    }

    @Test
    fun format_withSymbolAndGrouping() {
        assertEquals("৳ 1,23,456.56", Money.format(12345656))
        assertEquals("৳ 12,34,567", Money.format(123456700))
        assertEquals("-৳ 12.50", Money.format(-1250))
    }

    @Test
    fun format_bengaliDigits() {
        assertEquals("৳ ১,২৩,৪৫৬.৫৬", Money.format(12345656, bnDigits = true))
    }

    @Test
    fun banglaRoundTrip() {
        assertEquals("০১২৩৪৫৬৭৮৯", Bangla.toBn("0123456789"))
        assertEquals("0123456789", Bangla.normalizeDigits("০১২৩৪৫৬৭৮৯"))
    }
}