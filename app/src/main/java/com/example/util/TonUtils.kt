package com.example.util

import java.math.BigDecimal
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object TonUtils {

    fun isPlaceholderAddress(addr: String?): Boolean {
        if (addr.isNullOrBlank()) return true
        return addr == Constants.TON_NATIVE ||
            addr.startsWith("BTC_") ||
            addr.startsWith("BABYTTC_")
    }

    fun normalizeAddrKey(addr: String?): String = addr.orEmpty().trim().lowercase(Locale.ROOT)

    fun crc16Ccitt(bytes: ByteArray, length: Int = bytes.size): Int {
        var crc = 0
        for (i in 0 until length) {
            crc = crc xor ((bytes[i].toInt() and 0xFF) shl 8)
            for (b in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc
    }

    fun toBounceableEQ(addr: String?, isTestnet: Boolean = false): String {
        val s = addr.orEmpty().trim()
        if (s.isEmpty() || isPlaceholderAddress(s)) return s
        try {
            val rawRegex = Regex("""^(-?\d+):([0-9a-fA-F]{64})$""")
            val match = rawRegex.matchEntire(s)
            if (match != null) {
                val wc = match.groupValues[1].toInt()
                val hex = match.groupValues[2]
                val out = ByteArray(36)
                out[0] = (if (isTestnet) 0x91 else 0x11).toByte()
                out[1] = (wc and 0xFF).toByte()
                for (i in 0 until 32) {
                    out[2 + i] = hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                val crc = crc16Ccitt(out, 34)
                out[34] = ((crc shr 8) and 0xFF).toByte()
                out[35] = (crc and 0xFF).toByte()
                return Base64.getUrlEncoder().withoutPadding().encodeToString(out)
            }
            val normalizedB64 = s.replace('-', '+').replace('_', '/')
            val padded = when (normalizedB64.length % 4) {
                2 -> "$normalizedB64=="
                3 -> "$normalizedB64="
                else -> normalizedB64
            }
            val decoded = Base64.getDecoder().decode(padded)
            if (decoded.size == 36) {
                val out = decoded.copyOf()
                out[0] = (if (isTestnet) 0x91 else 0x11).toByte()
                val crc = crc16Ccitt(out, 34)
                out[34] = ((crc shr 8) and 0xFF).toByte()
                out[35] = (crc and 0xFF).toByte()
                return Base64.getUrlEncoder().withoutPadding().encodeToString(out)
            }
        } catch (_: Exception) {
        }
        return s
    }

    fun sameTonAddress(a: String?, b: String?, isTestnet: Boolean = false): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        return normalizeAddrKey(toBounceableEQ(a, isTestnet)) == normalizeAddrKey(toBounceableEQ(b, isTestnet)) ||
            normalizeAddrKey(a) == normalizeAddrKey(b)
    }

    fun shortAddress(addr: String?, head: Int = 6, tail: Int = 5): String {
        val s = addr.orEmpty().trim()
        return if (s.length <= head + tail + 3) s else "${s.take(head)}...${s.takeLast(tail)}"
    }

    fun normalizeSocialUrl(value: String?, isTelegram: Boolean): String {
        val v = value.orEmpty().trim()
        if (v.isEmpty()) return ""
        if (v.startsWith("https://", ignoreCase = true)) return v
        if (v.startsWith("http://", ignoreCase = true)) return "https://" + v.substring(7)
        if (v.startsWith("@")) {
            val handle = v.substring(1)
            return if (isTelegram) "https://t.me/$handle" else "https://x.com/$handle"
        }
        if (v.contains(".")) return "https://$v"
        return if (isTelegram) "https://t.me/$v" else "https://x.com/$v"
    }

    fun normalizeAnySocialUrl(value: String?): String {
        val v = value.orEmpty().trim()
        if (v.isEmpty()) return ""
        if (v.startsWith("https://", ignoreCase = true)) return v
        if (v.startsWith("http://", ignoreCase = true)) return "https://" + v.substring(7)
        if (v.startsWith("@")) return "https://t.me/${v.substring(1)}"
        if (v.contains(".")) return "https://$v"
        return ""
    }

    fun inferSocialLabel(url: String, customLabel: String = ""): String {
        val lbl = customLabel.trim()
        if (lbl.isNotEmpty()) return lbl.take(24)
        val low = url.lowercase(Locale.ROOT)
        return when {
            "t.me/" in low || "telegram." in low -> "Telegram"
            "x.com/" in low || "twitter.com/" in low -> "X"
            "discord." in low -> "Discord"
            "instagram.com" in low -> "Instagram"
            "youtube.com" in low || "youtu.be" in low -> "YouTube"
            "tiktok.com" in low -> "TikTok"
            "github.com" in low -> "GitHub"
            "medium.com" in low -> "Medium"
            else -> {
                val host = low.removePrefix("https://").removePrefix("http://")
                    .substringBefore("/").removePrefix("www.")
                host.substringBefore(".").replaceFirstChar { it.uppercase() }.ifBlank { "Link" }
            }
        }
    }

    fun isValidHttpsUrl(url: String?): Boolean {
        val s = url.orEmpty().trim()
        return s.matches(Regex("""^https://[^\s"'<>]+$""", RegexOption.IGNORE_CASE))
    }

    fun isSafeImageUrl(url: String?): Boolean {
        val s = url.orEmpty().trim()
        return s.matches(Regex("""^https?://[^\s"'<>]+$""", RegexOption.IGNORE_CASE)) ||
            s.startsWith("content://") ||
            s.startsWith("file://")
    }

    fun safeDbKey(key: String?): String =
        key.orEmpty().replace(Regex("""[.#$/\[\]]"""), "_")

    fun fmtCompact(n: Double): String {
        val v = if (n.isFinite()) n else 0.0
        return when {
            v >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", v / 1_000_000_000.0)
            v >= 1_000_000.0 -> String.format(Locale.US, "$%.2fM", v / 1_000_000.0)
            v >= 1_000.0 -> String.format(Locale.US, "$%.2fK", v / 1_000.0)
            else -> String.format(Locale.US, "$%.0f", v)
        }
    }

    fun fmtPrice(p: Double): String {
        val v = if (p.isFinite()) p else 0.0
        return when {
            v == 0.0 -> "$0"
            v < 0.0001 -> "$" + String.format(Locale.US, "%.2e", v)
            v < 1.0 -> String.format(Locale.US, "$%.5f", v)
            else -> String.format(Locale.US, "$%.2f", v)
        }
    }

    fun fmtUnits(n: Double): String {
        val v = if (n.isFinite()) n else 0.0
        return when {
            v >= 1_000_000_000.0 -> String.format(Locale.US, "%.2fB", v / 1_000_000_000.0)
            v >= 1_000_000.0 -> String.format(Locale.US, "%.2fM", v / 1_000_000.0)
            v >= 1_000.0 -> String.format(Locale.US, "%.2fK", v / 1_000.0)
            else -> String.format(Locale.US, "%.4f", v)
        }
    }

    fun fmtTonBal(n: Double): String {
        val v = if (n.isFinite()) n else 0.0
        return if (v > 0.0 && v < 0.01) {
            String.format(Locale.US, "%.4f TON", v)
        } else {
            String.format(Locale.US, "%.2f TON", v)
        }
    }

    fun fmtProfitUsd(v: Double): String {
        val n = if (v.isFinite()) v else 0.0
        if (abs(n) < 0.0001) return "+$0.00"
        val sign = if (n >= 0.0) "+" else "-"
        val a = abs(n)
        return if (a < 0.01) {
            String.format(Locale.US, "%s$%.4f", sign, a)
        } else {
            String.format(Locale.US, "%s$%.2f", sign, a)
        }
    }

    fun timeAgo(tsMillis: Long): String {
        val s = max(1L, (System.currentTimeMillis() - tsMillis) / 1000L)
        return when {
            s < 60L -> "${s}s"
            s < 3600L -> "${s / 60L}m"
            s < 86400L -> "${s / 3600L}h"
            else -> "${s / 86400L}d"
        }
    }

    fun parseIsoToMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return System.currentTimeMillis()
        iso.toLongOrNull()?.let { return it }
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (fmt in formats) {
            try {
                val sdf = SimpleDateFormat(fmt, Locale.US)
                sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    fun getTodayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun estimatePoolImpactPct(
        liqUsd: Double,
        priceUsd: Double,
        isBuy: Boolean,
        amt: Double,
        tonUsdVal: Double
    ): Double {
        if (liqUsd <= 0.0 || amt <= 0.0) return 0.0
        val tradeUsd = if (isBuy) amt * tonUsdVal else amt * priceUsd
        if (tradeUsd <= 0.0) return 0.0
        return min(99.0, (tradeUsd / (liqUsd * 0.5)) * 100.0)
    }

    fun humanToUnitsBigInt(humanAmt: Double, decimals: Int): BigInteger {
        val d = max(0, min(18, decimals))
        val bd = BigDecimal.valueOf(max(0.0, humanAmt))
        return bd.movePointRight(d).toBigInteger()
    }

    fun buildCoinBuySellLink(tokenAddress: String): String {
        val eq = toBounceableEQ(tokenAddress.trim())
        return "https://t.me/${Constants.BOT_USERNAME}?startapp=coin_$eq"
    }
}
