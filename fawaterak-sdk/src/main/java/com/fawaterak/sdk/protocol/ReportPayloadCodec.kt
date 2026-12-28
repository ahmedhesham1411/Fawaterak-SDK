package com.fawaterak.sdk.protocol

import android.content.Context
import com.fawaterak.sdk.PaymentMethodInfo
import com.fawaterak.sdk.PaymentRail
import com.fawaterak.sdk.ReportMetric
import com.fawaterak.sdk.ReportTransactionItem
import com.fawaterak.sdk.ReportsResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Dependency-free `org.json` serialization helpers for structured SDK payloads and
 * `FileProvider`-backed detailed report transfers (avoiding Android's 1 MB Binder limit).
 */
object ReportPayloadCodec {
    const val MAX_INLINE_REPORT_BYTES: Int = 250 * 1024

    @JvmStatic
    fun estimateUtf8Size(json: String): Int = json.toByteArray(Charsets.UTF_8).size

    @JvmStatic
    fun encodePaymentMethods(methods: List<PaymentMethodInfo>): String {
        val array = JSONArray()
        for (method in methods) {
            array.put(
                JSONObject().apply {
                    put("code", method.code)
                    put("label", method.label)
                    put("category", method.category.name)
                }
            )
        }
        return array.toString()
    }

    @JvmStatic
    fun decodePaymentMethods(json: String?): List<PaymentMethodInfo> {
        if (json.isNullOrBlank()) return emptyList()
        val array = JSONArray(json)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    PaymentMethodInfo(
                        code = obj.optString("code", ""),
                        label = obj.optString("label", ""),
                        category = PaymentRail.fromWire(obj.optString("category", ""))
                    )
                )
            }
        }
    }

    @JvmStatic
    fun encodeMetricsMap(metrics: Map<String, ReportMetric>): String {
        val root = JSONObject()
        metrics.forEach { (key, value) ->
            root.put(
                key,
                JSONObject().apply {
                    put("count", value.count)
                    put("amountMinorUnits", value.amountMinorUnits)
                }
            )
        }
        return root.toString()
    }

    @JvmStatic
    fun decodeMetricsMap(json: String?): Map<String, ReportMetric> {
        if (json.isNullOrBlank()) return emptyMap()
        val root = JSONObject(json)
        val result = LinkedHashMap<String, ReportMetric>(root.length())
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val obj = root.optJSONObject(key) ?: continue
            result[key] = ReportMetric(
                count = obj.optInt("count", 0),
                amountMinorUnits = obj.optLong("amountMinorUnits", 0L)
            )
        }
        return result
    }

    @JvmStatic
    fun encodeReportItems(items: List<ReportTransactionItem>): String {
        val array = JSONArray()
        for (item in items) {
            array.put(
                JSONObject().apply {
                    put("transactionId", item.transactionId)
                    put("intentKey", item.intentKey ?: JSONObject.NULL)
                    put("ecrRef", item.ecrRef ?: JSONObject.NULL)
                    put("transType", item.transType)
                    put("paymentMethod", item.paymentMethod)
                    put("amountMinorUnits", item.amountMinorUnits)
                    put("currency", item.currency)
                    put("status", item.status)
                    put("statusLabel", item.statusLabel)
                    put("createdAt", item.createdAt ?: JSONObject.NULL)
                    put("refNo", item.refNo ?: JSONObject.NULL)
                }
            )
        }
        return array.toString()
    }

    @JvmStatic
    fun decodeReportItems(json: String?): List<ReportTransactionItem> {
        if (json.isNullOrBlank()) return emptyList()
        val array = JSONArray(json)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    ReportTransactionItem(
                        transactionId = obj.optLong("transactionId", 0L),
                        intentKey = obj.optNullableString("intentKey"),
                        ecrRef = obj.optNullableString("ecrRef"),
                        transType = obj.optString("transType", ""),
                        paymentMethod = obj.optString("paymentMethod", ""),
                        amountMinorUnits = obj.optLong("amountMinorUnits", 0L),
                        currency = obj.optString("currency", "EGP"),
                        status = obj.optInt("status", 0),
                        statusLabel = obj.optString("statusLabel", ""),
                        createdAt = obj.optNullableString("createdAt"),
                        refNo = obj.optNullableString("refNo")
                    )
                )
            }
        }
    }

    /**
     * Reads detailed transaction items from [ReportsResult.items] or streams JSON from
     * [ReportsResult.itemsUri] via [Context.getContentResolver].
     */
    @JvmStatic
    fun readReportItems(context: Context, result: ReportsResult): List<ReportTransactionItem> {
        if (result.items.isNotEmpty()) return result.items
        val uri = result.itemsUri ?: return emptyList()
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        }
        return decodeReportItems(raw)
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotEmpty() }
    }
}
