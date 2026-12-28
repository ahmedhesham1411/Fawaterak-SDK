package com.fawaterak.sdk

import com.fawaterak.sdk.protocol.ReportPayloadCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportPayloadCodecTest {

    @Test
    fun `report items round-trip preserves nullable optional fields without stringifying null`() {
        val items = listOf(
            ReportTransactionItem(
                transactionId = 1L,
                intentKey = null,
                ecrRef = "ECR-1",
                transType = "SALE",
                paymentMethod = "Card",
                amountMinorUnits = 12500L,
                currency = "EGP",
                status = 1,
                statusLabel = "Paid",
                createdAt = "2026-12-09 10:00:00",
                refNo = null
            ),
            ReportTransactionItem(
                transactionId = 2L,
                intentKey = "intent_2",
                ecrRef = null,
                transType = "REFUND",
                paymentMethod = "InstaPay",
                amountMinorUnits = 5000L,
                currency = "EGP",
                status = 3,
                statusLabel = "Refunded",
                createdAt = null,
                refNo = "REF-2"
            )
        )

        val encoded = ReportPayloadCodec.encodeReportItems(items)
        val decoded = ReportPayloadCodec.decodeReportItems(encoded)
        assertEquals(2, decoded.size)
        assertNull(decoded[0].intentKey)
        assertNull(decoded[0].refNo)
        assertEquals("ECR-1", decoded[0].ecrRef)
        assertNull(decoded[1].ecrRef)
        assertNull(decoded[1].createdAt)
        assertEquals("REF-2", decoded[1].refNo)
    }

    @Test
    fun `large report payload crosses Binder inline threshold cleanly`() {
        val largeList = List(2000) { idx ->
            ReportTransactionItem(
                transactionId = idx.toLong(),
                intentKey = "intent_key_sample_$idx",
                ecrRef = "ECR-ORDER-2026-$idx",
                transType = "SALE",
                paymentMethod = "Card",
                amountMinorUnits = 15000L + idx,
                currency = "EGP",
                status = 1,
                statusLabel = "Paid",
                createdAt = "2026-12-09 12:00:00",
                refNo = "26120900$idx"
            )
        }
        val json = ReportPayloadCodec.encodeReportItems(largeList)
        assertTrue(ReportPayloadCodec.estimateUtf8Size(json) > ReportPayloadCodec.MAX_INLINE_REPORT_BYTES)

        val decoded = ReportPayloadCodec.decodeReportItems(json)
        assertEquals(2000, decoded.size)
        assertEquals("intent_key_sample_1999", decoded.last().intentKey)
    }
}
