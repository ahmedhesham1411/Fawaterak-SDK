package com.fawaterak.sdk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SdkValidationTest {

    @Test
    fun `initApp requires non-blank terminalId and password and redacts password in toString`() {
        val valid = InitAppRequest(terminalId = "2233", password = "secret-pass-123")
        assertTrue(valid.isValid())
        assertNull(valid.validate())
        assertFalse(valid.toString().contains("secret-pass-123"))
        assertTrue(valid.toString().contains("***"))

        assertNotNull(InitAppRequest(terminalId = " ", password = "secret").validate())
        assertNotNull(InitAppRequest(terminalId = "2233", password = "").validate())
    }

    @Test
    fun `sale validates amount, discount bounds, currency, and ecrRefNo`() {
        val valid = SaleRequest(
            amountMinorUnits = 15000L,
            currency = "EGP",
            ecrRefNo = "ORDER-101",
            discountMinorUnits = 500L
        )
        assertNull(valid.validate())

        assertNotNull(SaleRequest(amountMinorUnits = 0L, ecrRefNo = "ORDER-1").validate())
        assertNotNull(SaleRequest(amountMinorUnits = 1000L, discountMinorUnits = -1L, ecrRefNo = "ORDER-1").validate())
        assertNotNull(SaleRequest(amountMinorUnits = 1000L, discountMinorUnits = 1000L, ecrRefNo = "ORDER-1").validate())
        assertNotNull(SaleRequest(amountMinorUnits = 1000L, currency = " ", ecrRefNo = "ORDER-1").validate())
        assertNotNull(SaleRequest(amountMinorUnits = 1000L, ecrRefNo = " ").validate())
    }

    @Test
    fun `reprint validates target identifiers`() {
        assertNull(ReprintRequest(target = ReprintTarget.LastTransaction).validate())
        assertNull(ReprintRequest(target = ReprintTarget.ByIntentKey("intent_1")).validate())
        assertNull(ReprintRequest(target = ReprintTarget.ByEcrRef("ECR-1")).validate())

        assertNotNull(ReprintRequest(target = ReprintTarget.ByIntentKey(" ")).validate())
        assertNotNull(ReprintRequest(target = ReprintTarget.ByEcrRef("")).validate())
    }

    @Test
    fun `void requires intentKey or ecrRef`() {
        assertNull(VoidRequest(intentKey = "intent_1").validate())
        assertNull(VoidRequest(ecrRef = "ECR-1").validate())
        assertNotNull(VoidRequest(intentKey = " ", ecrRef = null).validate())
    }

    @Test
    fun `refund enforces identifier and requires reason in HEADLESS mode`() {
        assertNull(RefundRequest(intentKey = "intent_1", reason = null, uiMode = UiMode.AUTO).validate())
        assertNull(RefundRequest(intentKey = "intent_1", reason = "Damaged", uiMode = UiMode.HEADLESS).validate())
        assertNotNull(RefundRequest(intentKey = "intent_1", reason = " ", uiMode = UiMode.HEADLESS).validate())
        assertNotNull(RefundRequest(intentKey = null, ecrRef = null, reason = "Damaged").validate())
    }

    @Test
    fun `inquiry requires at least one lookup identifier`() {
        assertNull(InquiryRequest(intentKey = "k1").validate())
        assertNull(InquiryRequest(transactionId = "76").validate())
        assertNull(InquiryRequest(ecrRef = "ECR-9").validate())
        assertNotNull(InquiryRequest().validate())
    }

    @Test
    fun `reports validates page and strict yyyy-MM-dd date range`() {
        assertNull(ReportsRequest().validate())
        assertNull(ReportsRequest(createdAtFrom = "2026-12-01", createdAtTo = "2026-12-09", page = 2).validate())

        assertNotNull(ReportsRequest(page = 0).validate())
        assertNotNull(ReportsRequest(createdAtFrom = "2026-13-01").validate())
        assertNotNull(ReportsRequest(createdAtTo = "09/12/2026").validate())
        assertEquals(
            "createdAtFrom must not be after createdAtTo",
            ReportsRequest(createdAtFrom = "2026-12-10", createdAtTo = "2026-12-01").validate()
        )
    }
}
