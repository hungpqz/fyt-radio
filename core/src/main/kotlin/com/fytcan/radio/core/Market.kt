package com.fytcan.radio.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import java.util.Locale

/**
 * Giá vàng SJC và tỷ giá USD cho màn tối.
 * - Vàng: dịch vụ giá của trang SJC (chỉ trả lời máy ở Việt Nam), dự phòng api.vnappmob.com.
 * - USD: bảng tỷ giá XML của Vietcombank.
 * Giá vàng tính theo lượng (VND).
 */
object Market {
    data class Gold(val buy: Long, val sell: Long, val label: String)

    const val SJC_URL = "https://sjc.com.vn/GoldPrice/Services/PriceService.ashx"
    const val SJC_BODY = "method=GetCurrentGoldPricesByBranch&BranchId=1"
    const val VNAPPMOB_KEY_URL = "https://api.vnappmob.com/api/request_api_key?scope=gold"
    const val VNAPPMOB_SJC_URL = "https://api.vnappmob.com/api/v2/gold/sjc"
    const val VCB_URL = "https://portal.vietcombank.com.vn/Usercontrols/TVPortal.TyGia/pXML.aspx"

    private val JSON = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Số trong chuỗi kiểu "135,300" / "135.300.000" / 135300.0 → Long. */
    fun number(v: String?): Long? {
        val t = v?.trim()?.replace("\u00a0", "")?.takeIf { it.isNotEmpty() } ?: return null
        t.toDoubleOrNull()?.let { d -> if (!t.contains('.') || t.substringAfterLast('.').length != 3) return d.toLong() }
        return t.replace(Regex("[.,]\\d{1,2}$"), "").replace(Regex("[^0-9]"), "").toLongOrNull()
    }

    /** Giá trị nghìn đồng → đồng. */
    private fun normalize(v: Long?): Long? = v?.let { if (it in 1..999_999) it * 1000 else it }

    /** Trả lời của SJC: {"success":true,"data":[{"TypeName":"Vàng SJC 1L, 10L, 1KG","BranchName":"Hồ Chí Minh","BuyValue":..}]} */
    fun parseSjc(body: String): Gold? = runCatching {
        val o = JSON.parseToJsonElement(body).jsonObject
        val data = o["data"] as? JsonArray ?: return null
        val rows = data.mapNotNull { it as? JsonObject }
        fun s(r: JsonObject, k: String) = (r[k] as? JsonPrimitive)?.contentOrNull
        val pick = rows.firstOrNull { Vn.fold(s(it, "TypeName").orEmpty()).contains("1l") && Vn.fold(s(it, "BranchName").orEmpty()).contains("ho chi minh") }
            ?: rows.firstOrNull { Vn.fold(s(it, "TypeName").orEmpty()).contains("1l") }
            ?: rows.firstOrNull()
            ?: return null
        val buy = normalize(number(s(pick, "BuyValue")) ?: number(s(pick, "Buy")))
        val sell = normalize(number(s(pick, "SellValue")) ?: number(s(pick, "Sell")))
        if (buy == null || sell == null) null else Gold(buy, sell, "SJC")
    }.getOrNull()

    /** Khóa tạm của vnappmob: {"results": "<token>"} */
    fun parseVnappmobKey(body: String): String? = runCatching {
        (JSON.parseToJsonElement(body).jsonObject["results"] as? JsonPrimitive)?.contentOrNull
    }.getOrNull()

    /** {"results":[{"buy_1l": 134300000.0, "sell_1l": 135300000.0, ...}]} */
    fun parseVnappmob(body: String): Gold? = runCatching {
        val r = JSON.parseToJsonElement(body).jsonObject["results"]
        val rec = (if (r is JsonArray) r.firstOrNull() else r) as? JsonObject ?: return null
        fun n(k: String) = (rec[k] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()?.toLong()
        val buy = n("buy_1l")?.let { normalize(it) }
        val sell = n("sell_1l")?.let { normalize(it) }
        if (buy == null || sell == null) null else Gold(buy, sell, "SJC")
    }.getOrNull()

    /** XML Vietcombank: <Exrate CurrencyCode="USD" ... Buy="25,950.00" Transfer="25,980.00" Sell="26,340.00"/> → giá bán. */
    fun parseVcbUsd(xml: String): Long? {
        val tag = Regex("<Exrate[^>]*CurrencyCode=\"USD\"[^>]*/?>").find(xml)?.value ?: return null
        val sell = Regex("Sell=\"([^\"]+)\"").find(tag)?.groupValues?.get(1) ?: return null
        return sell.substringBefore('.').replace(",", "").toLongOrNull()
    }

    /** 135300000 → "135,3 tr" */
    fun millions(v: Long): String = String.format(Locale.ROOT, "%.1f", v / 1_000_000.0).replace('.', ',').removeSuffix(",0") + " tr"

    /** 26340 → "26.340" */
    fun grouped(v: Long): String = String.format(Locale.ROOT, "%,d", v).replace(',', '.')
}
