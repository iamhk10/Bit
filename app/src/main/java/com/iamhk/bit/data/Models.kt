package com.iamhk.bit.data

import java.time.Instant
import java.time.ZoneId
import java.util.UUID

enum class TxType { INCOME, EXPENSE, TRANSFER }
enum class LoanType { BORROW, LEND }
enum class Interval { DAY, WEEK, MONTH, YEAR }

fun newId(): String = UUID.randomUUID().toString()

data class Account(
    val id: String = newId(),
    val name: String,
    val color: Int,
    val icon: String,
    val includeInBalance: Boolean = true,
    val order: Double = 0.0,
)

data class Category(
    val id: String = newId(),
    val name: String,
    val color: Int,
    val icon: String,
    val order: Double = 0.0,
)

data class Txn(
    val id: String = newId(),
    val type: TxType,
    val accountId: String,
    val toAccountId: String? = null,
    val amount: Double,
    val toAmount: Double? = null,
    val title: String = "",
    val description: String = "",
    val categoryId: String? = null,
    val date: Long,
    val tags: List<String> = emptyList(),
)

data class Budget(
    val id: String = newId(),
    val name: String,
    val amount: Double,
    val categoryIds: List<String> = emptyList(),
    val accountIds: List<String> = emptyList(),
    val order: Double = 0.0,
)

data class Loan(
    val id: String = newId(),
    val name: String,
    val type: LoanType,
    val amount: Double,
    val color: Int,
    val icon: String = "bank",
    val accountId: String? = null,
    val order: Double = 0.0,
)

data class LoanRecord(
    val id: String = newId(),
    val loanId: String,
    val amount: Double,
    val note: String = "",
    val date: Long,
    val interest: Boolean = false,
    val accountId: String? = null,
)

data class Planned(
    val id: String = newId(),
    val title: String,
    val description: String = "",
    val type: TxType,
    val accountId: String,
    val toAccountId: String? = null,
    val amount: Double,
    val categoryId: String? = null,
    val oneTime: Boolean,
    val intervalN: Int = 1,
    val interval: Interval = Interval.MONTH,
    val nextDue: Long,
) {
    /** The occurrence after [from]. */
    fun advance(from: Long): Long {
        val z = ZoneId.systemDefault()
        val d = Instant.ofEpochMilli(from).atZone(z).toLocalDateTime()
        val n = intervalN.coerceAtLeast(1).toLong()
        val next = when (interval) {
            Interval.DAY -> d.plusDays(n)
            Interval.WEEK -> d.plusWeeks(n)
            Interval.MONTH -> d.plusMonths(n)
            Interval.YEAR -> d.plusYears(n)
        }
        return next.atZone(z).toInstant().toEpochMilli()
    }
}

data class Goal(
    val id: String = newId(),
    val name: String,
    val target: Double,
    val saved: Double = 0.0,
    val color: Int,
    val icon: String = "savings",
    val deadline: Long? = null,
    val created: Long = System.currentTimeMillis(),
)

data class BitData(
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val txns: List<Txn> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val loanRecords: List<LoanRecord> = emptyList(),
    val planned: List<Planned> = emptyList(),
    val goals: List<Goal> = emptyList(),
) {
    val accountMap: Map<String, Account> by lazy { accounts.associateBy { it.id } }
    val categoryMap: Map<String, Category> by lazy { categories.associateBy { it.id } }

    /** Balance of every account (all transactions up to now and future). */
    fun balances(): Map<String, Double> {
        val m = HashMap<String, Double>()
        for (a in accounts) m[a.id] = 0.0
        for (t in txns) {
            when (t.type) {
                TxType.INCOME -> m[t.accountId] = (m[t.accountId] ?: 0.0) + t.amount
                TxType.EXPENSE -> m[t.accountId] = (m[t.accountId] ?: 0.0) - t.amount
                TxType.TRANSFER -> {
                    m[t.accountId] = (m[t.accountId] ?: 0.0) - t.amount
                    val to = t.toAccountId
                    if (to != null) m[to] = (m[to] ?: 0.0) + (t.toAmount ?: t.amount)
                }
            }
        }
        return m
    }

    fun totalBalance(): Double {
        val b = balances()
        return accounts.filter { it.includeInBalance }.sumOf { b[it.id] ?: 0.0 }
    }

    fun isEmpty(): Boolean = accounts.isEmpty() && txns.isEmpty() && categories.isEmpty()
}
