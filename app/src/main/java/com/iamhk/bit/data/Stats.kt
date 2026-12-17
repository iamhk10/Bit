package com.iamhk.bit.data

import com.iamhk.bit.util.Tm
import java.time.YearMonth

data class Totals(val income: Double, val expense: Double) {
    val net: Double get() = income - expense
}

data class CatTotal(val categoryId: String?, val total: Double)
data class MonthBar(val ym: YearMonth, val income: Double, val expense: Double)

object Stats {
    private fun counts(d: BitData, t: Txn): Boolean = d.accountMap[t.accountId]?.includeInBalance != false

    fun totals(d: BitData, start: Long, end: Long): Totals {
        var inc = 0.0
        var exp = 0.0
        val asIe = Prefs.transfersAsIncExp
        for (t in d.txns) {
            if (t.date < start || t.date >= end) continue
            if (!counts(d, t)) continue
            when (t.type) {
                TxType.INCOME -> inc += t.amount
                TxType.EXPENSE -> exp += t.amount
                TxType.TRANSFER -> if (asIe) {
                    exp += t.amount
                    inc += (t.toAmount ?: t.amount)
                }
            }
        }
        return Totals(inc, exp)
    }

    fun byCategory(d: BitData, start: Long, end: Long, type: TxType): List<CatTotal> {
        val m = HashMap<String?, Double>()
        for (t in d.txns) {
            if (t.type != type || t.date < start || t.date >= end || !counts(d, t)) continue
            m[t.categoryId] = (m[t.categoryId] ?: 0.0) + t.amount
        }
        return m.map { CatTotal(it.key, it.value) }.sortedByDescending { it.total }
    }

    fun monthly(d: BitData, endMonth: YearMonth, n: Int): List<MonthBar> {
        val out = ArrayList<MonthBar>()
        for (i in n - 1 downTo 0) {
            val ym = endMonth.minusMonths(i.toLong())
            val t = totals(d, Tm.monthStart(ym), Tm.monthEnd(ym))
            out.add(MonthBar(ym, t.income, t.expense))
        }
        return out
    }

    /** Expense per day between [start, end). */
    fun dailyExpense(d: BitData, start: Long, end: Long): DoubleArray {
        val s = Tm.date(start)
        val days = java.time.temporal.ChronoUnit.DAYS.between(s, Tm.date(end - 1)).toInt() + 1
        val arr = DoubleArray(days.coerceAtLeast(1))
        for (t in d.txns) {
            if (t.type != TxType.EXPENSE || t.date < start || t.date >= end || !counts(d, t)) continue
            val idx = java.time.temporal.ChronoUnit.DAYS.between(s, Tm.date(t.date)).toInt()
            if (idx in arr.indices) arr[idx] += t.amount
        }
        return arr
    }

    fun budgetSpent(d: BitData, b: Budget, start: Long, end: Long): Double {
        var sum = 0.0
        for (t in d.txns) {
            if (t.type != TxType.EXPENSE || t.date < start || t.date >= end) continue
            if (b.categoryIds.isNotEmpty() && (t.categoryId == null || t.categoryId !in b.categoryIds)) continue
            if (b.accountIds.isNotEmpty() && t.accountId !in b.accountIds) continue
            sum += t.amount
        }
        return sum
    }

    // ---- loans: remaining = principal - repayments + added interest
    fun loanPaid(records: List<LoanRecord>): Double = records.filter { !it.interest }.sumOf { it.amount }
    fun loanInterest(records: List<LoanRecord>): Double = records.filter { it.interest }.sumOf { it.amount }
    fun loanRemaining(l: Loan, records: List<LoanRecord>): Double =
        l.amount + loanInterest(records) - loanPaid(records)
}
