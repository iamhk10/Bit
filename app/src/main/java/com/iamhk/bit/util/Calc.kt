package com.iamhk.bit.util

/** Tiny arithmetic evaluator for the amount calculator: + - × ÷ ( ) and decimals. */
object Calc {
    fun eval(src: String): Double? {
        val s = src.replace(" ", "").replace('×', '*').replace('÷', '/').replace('−', '-')
        if (s.isEmpty()) return null
        return try {
            val p = Parser(s)
            val v = p.parseExpr()
            if (p.pos != s.length || v.isNaN() || v.isInfinite()) null else v
        } catch (e: Exception) {
            null
        }
    }

    private class Parser(val s: String) {
        var pos = 0

        fun parseExpr(): Double {
            var v = parseTerm()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = parseTerm()
                v = if (op == '+') v + r else v - r
            }
            return v
        }

        fun parseTerm(): Double {
            var v = parseFactor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
                val op = s[pos++]
                val r = parseFactor()
                v = if (op == '*') v * r else v / r
            }
            return v
        }

        fun parseFactor(): Double {
            if (pos >= s.length) throw IllegalArgumentException("end")
            val c = s[pos]
            if (c == '-') {
                pos++
                return -parseFactor()
            }
            if (c == '+') {
                pos++
                return parseFactor()
            }
            if (c == '(') {
                pos++
                val v = parseExpr()
                if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("paren")
                pos++
                return v
            }
            val st = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (st == pos) throw IllegalArgumentException("num")
            return s.substring(st, pos).toDouble()
        }
    }
}
