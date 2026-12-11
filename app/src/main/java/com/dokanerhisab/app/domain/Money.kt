package com.dokanerhisab.app.domain

/** Bengali digit helpers. ০-৯ <-> 0-9. */
object Bangla {
    private val BN = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBn(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(BN[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = BN.indexOf(ch)
            if (idx >= 0) sb.append(('0' + idx)) else sb.append(ch)
        }
        return sb.toString()
    }
}

/**
 * All money is integer paisa (1 taka = 100 paisa). Never use floating point for money.
 * Mirrors the web app's shared/money.ts parseAmount / formatPaisa rules.
 */
object Money {

    private const val AMOUNT_RE = """^-?(\d+(\.\d{0,2})?|\.\d{1,2})$"""

    /** Parse a user-typed taka string (Bengali digits, commas, spaces, ৳ allowed) to paisa. null = invalid. */
    fun parseTakaToPaisa(raw: String): Long? {
        var s = Bangla.normalizeDigits(raw).trim()
        s = s.replace(",", "").replace(" ", "").replace("৳", "")
        if (s.isEmpty()) return 0L
        if (!s.matches(Regex(AMOUNT_RE))) return null
        val neg = s.startsWith("-")
        if (neg) s = s.substring(1)
        val dot = s.indexOf('.')
        val wholeStr: String
        val fracStr: String
        if (dot >= 0) {
            wholeStr = s.substring(0, dot)
            fracStr = s.substring(dot + 1)
        } else {
            wholeStr = s
            fracStr = ""
        }
        val whole = wholeStr.toLongOrNull() ?: 0L
        val fracPaisa = if (fracStr.isEmpty()) 0L else fracStr.padEnd(2, '0').take(2).toLongOrNull() ?: 0L
        val v = whole * 100 + fracPaisa
        return if (neg) -v else v
    }

    /** Indian/lakh-crore grouping, e.g. 1234567 -> "12,34,567". */
    fun groupIndian(whole: String): String {
        if (whole.length <= 3) return whole
        val last3 = whole.takeLast(3)
        var rest = whole.dropLast(3)
        val pairs = ArrayList<String>(4)
        while (rest.length > 2) {
            pairs.add(rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) pairs.add(rest)
        return pairs.reversed().joinToString(",") + "," + last3
    }

    /** "৳ 1,234.56" style. bnDigits converts to Bengali digits. */
    fun format(paisa: Long, symbol: String = "৳", bnDigits: Boolean = false): String {
        val neg = paisa < 0
        val abs = if (neg) -paisa else paisa
        val whole = abs / 100
        val frac = abs % 100
        var s = groupIndian(whole.toString())
        if (frac != 0L) s += "." + frac.toString().padStart(2, '0')
        if (bnDigits) s = Bangla.toBn(s)
        val sign = if (neg) "-" else ""
        return sign + symbol + " " + s
    }

    /** Plain "-12.50" (no symbol, no grouping) for inputs/exports. */
    fun formatPlain(paisa: Long, bnDigits: Boolean = false): String {
        val neg = paisa < 0
        val abs = if (neg) -paisa else paisa
        val whole = abs / 100
        val frac = abs % 100
        val s = if (frac == 0L) whole.toString() else "$whole." + frac.toString().padStart(2, '0')
        val out = if (neg) "-$s" else s
        return if (bnDigits) Bangla.toBn(out) else out
    }
}