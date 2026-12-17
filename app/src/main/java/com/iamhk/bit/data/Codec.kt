package com.iamhk.bit.data

import org.json.JSONArray
import org.json.JSONObject

class Decoded(val data: BitData, val prefs: Map<String, String>)

// ---- tolerant JSON readers (missing / null keys are common in other apps' backups) ----
fun JSONObject.sOrNull(k: String): String? = if (!has(k) || isNull(k)) null else optString(k)
fun JSONObject.dOr(k: String, def: Double = 0.0): Double {
    if (!has(k) || isNull(k)) return def
    val v = optDouble(k, def)
    return if (v.isNaN() || v.isInfinite()) def else v
}
fun JSONObject.lOr(k: String, def: Long = 0L): Long = if (!has(k) || isNull(k)) def else optLong(k, def)
fun JSONObject.iOr(k: String, def: Int = 0): Int = if (!has(k) || isNull(k)) def else optInt(k, def)
fun JSONObject.bOr(k: String, def: Boolean = false): Boolean = if (!has(k) || isNull(k)) def else optBoolean(k, def)

inline fun JSONArray?.forEachObj(f: (JSONObject) -> Unit) {
    if (this == null) return
    for (i in 0 until length()) {
        val o = optJSONObject(i)
        if (o != null) f(o)
    }
}

fun JSONArray?.strings(): List<String> {
    if (this == null) return emptyList()
    val out = ArrayList<String>()
    for (i in 0 until length()) {
        val s = optString(i, "")
        if (s.isNotEmpty()) out.add(s)
    }
    return out
}

private fun strArr(list: List<String>): JSONArray {
    val a = JSONArray()
    list.forEach { a.put(it) }
    return a
}

private fun <T> arr(list: List<T>, f: (T) -> JSONObject): JSONArray {
    val a = JSONArray()
    list.forEach { a.put(f(it)) }
    return a
}

private inline fun <reified E : Enum<E>> enumOr(s: String?, def: E): E =
    try {
        if (s == null) def else enumValueOf<E>(s.uppercase())
    } catch (e: IllegalArgumentException) {
        def
    }

object Codec {
    fun encode(d: BitData, withPrefs: Boolean): String {
        val o = JSONObject()
        o.put("app", "Bit")
        o.put("format", 1)
        o.put("exported", System.currentTimeMillis())
        if (withPrefs) {
            val p = JSONObject()
            p.put("name", Prefs.name)
            p.put("currency", Prefs.currency)
            p.put("hideBalance", Prefs.hideBalance)
            p.put("hideIncExp", Prefs.hideIncExp)
            p.put("indianGrouping", Prefs.indianGrouping)
            p.put("transfersAsIncExp", Prefs.transfersAsIncExp)
            o.put("prefs", p)
        }
        o.put("accounts", arr(d.accounts) {
            JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("icon", it.icon)
                .put("includeInBalance", it.includeInBalance).put("order", it.order)
        })
        o.put("categories", arr(d.categories) {
            JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("icon", it.icon)
                .put("order", it.order)
        })
        o.put("transactions", arr(d.txns) {
            val j = JSONObject().put("id", it.id).put("type", it.type.name).put("accountId", it.accountId)
                .put("amount", it.amount).put("title", it.title).put("description", it.description)
                .put("date", it.date).put("tags", strArr(it.tags))
            if (it.toAccountId != null) j.put("toAccountId", it.toAccountId)
            if (it.toAmount != null) j.put("toAmount", it.toAmount)
            if (it.categoryId != null) j.put("categoryId", it.categoryId)
            j
        })
        o.put("budgets", arr(d.budgets) {
            JSONObject().put("id", it.id).put("name", it.name).put("amount", it.amount)
                .put("categoryIds", strArr(it.categoryIds)).put("accountIds", strArr(it.accountIds))
                .put("order", it.order)
        })
        o.put("loans", arr(d.loans) {
            val j = JSONObject().put("id", it.id).put("name", it.name).put("type", it.type.name)
                .put("amount", it.amount).put("color", it.color).put("icon", it.icon).put("order", it.order)
            if (it.accountId != null) j.put("accountId", it.accountId)
            j
        })
        o.put("loanRecords", arr(d.loanRecords) {
            val j = JSONObject().put("id", it.id).put("loanId", it.loanId).put("amount", it.amount)
                .put("note", it.note).put("date", it.date).put("interest", it.interest)
            if (it.accountId != null) j.put("accountId", it.accountId)
            j
        })
        o.put("planned", arr(d.planned) {
            val j = JSONObject().put("id", it.id).put("title", it.title).put("description", it.description)
                .put("type", it.type.name).put("accountId", it.accountId).put("amount", it.amount)
                .put("oneTime", it.oneTime).put("intervalN", it.intervalN).put("interval", it.interval.name)
                .put("nextDue", it.nextDue)
            if (it.toAccountId != null) j.put("toAccountId", it.toAccountId)
            if (it.categoryId != null) j.put("categoryId", it.categoryId)
            j
        })
        o.put("goals", arr(d.goals) {
            val j = JSONObject().put("id", it.id).put("name", it.name).put("target", it.target)
                .put("saved", it.saved).put("color", it.color).put("icon", it.icon).put("created", it.created)
            if (it.deadline != null) j.put("deadline", it.deadline)
            j
        })
        return o.toString()
    }

    fun isBit(root: JSONObject): Boolean = root.sOrNull("app") == "Bit"

    fun decode(text: String): Decoded {
        val root = JSONObject(text)
        val accounts = ArrayList<Account>()
        root.optJSONArray("accounts").forEachObj { o ->
            accounts.add(
                Account(
                    id = o.sOrNull("id") ?: newId(), name = o.sOrNull("name") ?: "Account",
                    color = o.iOr("color", -14680064), icon = o.sOrNull("icon") ?: "wallet",
                    includeInBalance = o.bOr("includeInBalance", true), order = o.dOr("order"),
                )
            )
        }
        val cats = ArrayList<Category>()
        root.optJSONArray("categories").forEachObj { o ->
            cats.add(
                Category(
                    id = o.sOrNull("id") ?: newId(), name = o.sOrNull("name") ?: "Category",
                    color = o.iOr("color", -14680064), icon = o.sOrNull("icon") ?: "category", order = o.dOr("order"),
                )
            )
        }
        val txns = ArrayList<Txn>()
        root.optJSONArray("transactions").forEachObj { o ->
            val acc = o.sOrNull("accountId") ?: return@forEachObj
            txns.add(
                Txn(
                    id = o.sOrNull("id") ?: newId(), type = enumOr(o.sOrNull("type"), TxType.EXPENSE),
                    accountId = acc, toAccountId = o.sOrNull("toAccountId"), amount = o.dOr("amount"),
                    toAmount = if (o.has("toAmount") && !o.isNull("toAmount")) o.dOr("toAmount") else null,
                    title = o.sOrNull("title") ?: "", description = o.sOrNull("description") ?: "",
                    categoryId = o.sOrNull("categoryId"), date = o.lOr("date", System.currentTimeMillis()),
                    tags = o.optJSONArray("tags").strings(),
                )
            )
        }
        val budgets = ArrayList<Budget>()
        root.optJSONArray("budgets").forEachObj { o ->
            budgets.add(
                Budget(
                    id = o.sOrNull("id") ?: newId(), name = o.sOrNull("name") ?: "Budget", amount = o.dOr("amount"),
                    categoryIds = o.optJSONArray("categoryIds").strings(),
                    accountIds = o.optJSONArray("accountIds").strings(), order = o.dOr("order"),
                )
            )
        }
        val loans = ArrayList<Loan>()
        root.optJSONArray("loans").forEachObj { o ->
            loans.add(
                Loan(
                    id = o.sOrNull("id") ?: newId(), name = o.sOrNull("name") ?: "Loan",
                    type = enumOr(o.sOrNull("type"), LoanType.BORROW), amount = o.dOr("amount"),
                    color = o.iOr("color", -14680064), icon = o.sOrNull("icon") ?: "bank",
                    accountId = o.sOrNull("accountId"), order = o.dOr("order"),
                )
            )
        }
        val records = ArrayList<LoanRecord>()
        root.optJSONArray("loanRecords").forEachObj { o ->
            val lid = o.sOrNull("loanId") ?: return@forEachObj
            records.add(
                LoanRecord(
                    id = o.sOrNull("id") ?: newId(), loanId = lid, amount = o.dOr("amount"),
                    note = o.sOrNull("note") ?: "", date = o.lOr("date", System.currentTimeMillis()),
                    interest = o.bOr("interest"), accountId = o.sOrNull("accountId"),
                )
            )
        }
        val planned = ArrayList<Planned>()
        root.optJSONArray("planned").forEachObj { o ->
            val acc = o.sOrNull("accountId") ?: return@forEachObj
            planned.add(
                Planned(
                    id = o.sOrNull("id") ?: newId(), title = o.sOrNull("title") ?: "",
                    description = o.sOrNull("description") ?: "", type = enumOr(o.sOrNull("type"), TxType.EXPENSE),
                    accountId = acc, toAccountId = o.sOrNull("toAccountId"), amount = o.dOr("amount"),
                    categoryId = o.sOrNull("categoryId"), oneTime = o.bOr("oneTime"),
                    intervalN = o.iOr("intervalN", 1), interval = enumOr(o.sOrNull("interval"), Interval.MONTH),
                    nextDue = o.lOr("nextDue", System.currentTimeMillis()),
                )
            )
        }
        val goals = ArrayList<Goal>()
        root.optJSONArray("goals").forEachObj { o ->
            goals.add(
                Goal(
                    id = o.sOrNull("id") ?: newId(), name = o.sOrNull("name") ?: "Goal", target = o.dOr("target"),
                    saved = o.dOr("saved"), color = o.iOr("color", -14680064), icon = o.sOrNull("icon") ?: "savings",
                    deadline = if (o.has("deadline") && !o.isNull("deadline")) o.lOr("deadline") else null,
                    created = o.lOr("created", System.currentTimeMillis()),
                )
            )
        }
        val prefs = HashMap<String, String>()
        val p = root.optJSONObject("prefs")
        if (p != null) {
            val keys = p.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                prefs[k] = p.optString(k, "")
            }
        }
        return Decoded(BitData(accounts, cats, txns, budgets, loans, records, planned, goals), prefs)
    }
}
