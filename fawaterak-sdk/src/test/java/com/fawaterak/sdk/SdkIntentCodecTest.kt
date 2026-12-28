package com.fawaterak.sdk

import com.fawaterak.sdk.protocol.MapKeyValueStore
import com.fawaterak.sdk.protocol.SdkIntentCodec
import com.fawaterak.sdk.protocol.SdkProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SdkIntentCodecTest {

    @Test
    fun `all 7 requests round-trip cleanly through intent key-value store`() {
        val requests = listOf(
            InitAppRequest(
                terminalId = "2233",
                password = "secret",
                initCardTerminal = true,
                appId = "demo-app",
                callerPackage = "com.fawaterak.demo",
                uiMode = UiMode.INTERACTIVE
            ),
            SaleRequest(
                amountMinorUnits = 25000L,
                currency = "EGP",
                ecrRefNo = "INV-900",
                paymentRailFilter = PaymentRail.CARD,
                discountMinorUnits = 1500L,
                needReceipt = true,
                showReceiptScreen = false,
                appId = "demo-app",
                callerPackage = "com.fawaterak.demo"
            ),
            ReprintRequest(
                target = ReprintTarget.ByIntentKey("intent_abc"),
                copyType = ReceiptCopyOption.MERCHANT,
                showUi = false,
                uiMode = UiMode.HEADLESS
            ),
            VoidRequest(
                intentKey = "intent_abc",
                ecrRef = "INV-900",
                reason = "Mistake",
                needReceipt = true,
                showConfirmUi = true
            ),
            RefundRequest(
                intentKey = "intent_abc",
                ecrRef = "INV-900",
                reason = "Customer returned item",
                needReceipt = false,
                uiMode = UiMode.HEADLESS
            ),
            InquiryRequest(
                intentKey = "intent_abc",
                transactionId = "76",
                ecrRef = "INV-900",
                showUi = true
            ),
            ReportsRequest(
                createdAtFrom = "2026-12-01",
                createdAtTo = "2026-12-09",
                scope = ReportScope.BOTH,
                paymentMethodId = 2,
                page = 3,
                printReport = true,
                showUi = false
            )
        )

        for (request in requests) {
            val store = MapKeyValueStore()
            SdkIntentCodec.encodeRequest(request, store)
            assertEquals(SdkProtocol.PROTOCOL_VERSION, store.getInt(SdkProtocol.KEY_PROTOCOL_VERSION, 0))
            val decoded = SdkIntentCodec.decodeRequest(store)
            assertEquals(request, decoded)
        }
    }

    @Test
    fun `all 7 results round-trip cleanly through result key-value store`() {
        val results = listOf(
            InitAppResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "Initialized",
                isReady = true,
                isLoggedIn = true,
                isCardModuleReady = true,
                merchantName = "Fawaterak Test",
                merchantId = "2222",
                terminalId = "4",
                fleetTerminalId = "2233",
                currency = "EGP",
                enabledPaymentMethods = listOf(
                    PaymentMethodInfo("nbe", "Card", PaymentRail.CARD),
                    PaymentMethodInfo("valu", "Valu", PaymentRail.INSTALLMENT)
                )
            ),
            SaleResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "Approved",
                intentKey = "intent_sale_1",
                transactionId = 10282L,
                ecrRef = "INV-900",
                amountMinorUnits = 23500L,
                currency = "EGP",
                paymentMethod = "nbe",
                refNo = "261209001122",
                authCode = "123456",
                stan = "45",
                voucherNo = 12L,
                batchNo = 2L,
                cardNoMasked = "***850******59**",
                transTime = "20261209225000",
                status = 1,
                statusLabel = "Paid"
            ),
            ReprintResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "Printed",
                intentKey = "intent_sale_1",
                printedCopyType = ReceiptCopyOption.CUSTOMER,
                printerStatusCode = 0
            ),
            VoidResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "Voided",
                intentKey = "intent_sale_1",
                transactionId = 10282L,
                ecrRef = "INV-900",
                refNo = "261209001199",
                authCode = "654321",
                cardNoMasked = "***850******59**",
                status = 9,
                statusLabel = "Void",
                amountMinorUnits = 23500L,
                currency = "EGP"
            ),
            RefundResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "Refunded",
                intentKey = "intent_sale_1",
                transactionId = 10282L,
                ecrRef = "INV-900",
                refNo = "261209002233",
                authCode = "998877",
                cardNoMasked = "***850******59**",
                refundedAmountMinorUnits = 23500L,
                currency = "EGP",
                reason = "Customer request",
                status = 3,
                statusLabel = "Refunded"
            ),
            InquiryResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "OK",
                intentKey = "intent_sale_1",
                transactionId = 76L,
                trId = 10282L,
                status = 1,
                statusLabel = "Paid",
                paid = true,
                amountMinorUnits = 23500L,
                currency = "EGP",
                paymentMethod = "nbe",
                paymentReference = "261209001122",
                ecrRef = "INV-900",
                refNo = "261209001122",
                authCode = "123456",
                stan = "45",
                cardNoMasked = "***850******59**",
                canVoid = true,
                canRefund = true,
                paidAt = "2026-12-09 22:50:10",
                createdAt = "2026-12-09 22:49:50"
            ),
            ReportsResult(
                rspCode = SdkResultCode.SUCC,
                rspMsg = "Loaded",
                currency = "EGP",
                periodFrom = "2026-12-01",
                periodTo = "2026-12-09",
                netSalesMinorUnits = 50000L,
                sales = ReportMetric(count = 2, amountMinorUnits = 60000L),
                refunds = ReportMetric(count = 1, amountMinorUnits = 10000L),
                voids = ReportMetric(count = 0, amountMinorUnits = 0L),
                byPaymentMethod = mapOf("card" to ReportMetric(2, 60000L)),
                items = listOf(
                    ReportTransactionItem(
                        transactionId = 10282L,
                        intentKey = "intent_sale_1",
                        ecrRef = "INV-900",
                        transType = "SALE",
                        paymentMethod = "Card",
                        amountMinorUnits = 23500L,
                        currency = "EGP",
                        status = 1,
                        statusLabel = "Paid",
                        createdAt = "2026-12-09 22:50:10",
                        refNo = "261209001122"
                    )
                )
            )
        )

        for (result in results) {
            val store = MapKeyValueStore()
            SdkIntentCodec.encodeResult(result, store)
            val decoded = SdkIntentCodec.decodeResult(store)
            assertEquals(result, decoded)
            assertTrue(decoded.isSuccess)
        }
    }

    @Test
    fun `errorFor creates typed error result for every operation`() {
        for (op in OperationType.entries) {
            val err = SdkErrorResultFactory.errorFor(
                operationType = op,
                rspCode = SdkResultCode.ERR_AUTH_REQUIRED,
                rspMsg = "Not logged in",
                backendErrorCode = 401
            )
            assertEquals(op, err.operationType)
            assertEquals(SdkResultCode.ERR_AUTH_REQUIRED, err.rspCode)
            assertEquals("Not logged in", err.rspMsg)
            assertEquals(401, err.backendErrorCode)
            assertFalse(err.isSuccess)

            val store = MapKeyValueStore()
            SdkIntentCodec.encodeResult(err, store)
            val decoded = SdkIntentCodec.decodeResult(store)
            assertNotNull(decoded)
            assertEquals(err, decoded)
        }
        assertNull(SdkIntentCodec.decodeRequest(MapKeyValueStore()))
    }
}
