package com.example

import com.example.data.PhoneNumberFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun normalizeToE164_handlesFormattedAndFakeNumbers() {
    assertEquals("+16505553434", PhoneNumberFormatter.normalizeToE164("+1 650-555-3434"))
    assertEquals("+16505550199", PhoneNumberFormatter.normalizeToE164("(650) 555-0199"))
    assertEquals("+16505550100", PhoneNumberFormatter.normalizeToE164("555-0100"))
    assertEquals("+447700900123", PhoneNumberFormatter.normalizeToE164("07700 900123"))
    assertEquals("+447700900123", PhoneNumberFormatter.normalizeToE164("0044 7700 900123"))
    assertNull(PhoneNumberFormatter.normalizeToE164("123"))
    assertNull(PhoneNumberFormatter.normalizeToE164(""))
  }

  @Test
  fun isLikelyFictionalNumber_identifiesTestRanges() {
    assertTrue(PhoneNumberFormatter.isLikelyFictionalNumber("+1 650-555-3434"))
    assertTrue(PhoneNumberFormatter.isLikelyFictionalNumber("+44 7700 900123"))
    assertTrue(PhoneNumberFormatter.isLikelyFictionalNumber("555-0199"))
    assertFalse(PhoneNumberFormatter.isLikelyFictionalNumber("+44 7911 123456".replace("123456", "849201")))
  }
}
