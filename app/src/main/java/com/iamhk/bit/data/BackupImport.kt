package com.iamhk.bit.data

import org.json.JSONObject

/**
 * Reads a backup exported by a compatible budget app (.zip containing one UTF-16 .json, or the .json itself).
 * Expected top-level keys: accounts, categories, transactions, budgets, loans, loanRecords,
 * plannedPaymentRules, settings, sharedPrefs, tags, tagAssociations.
 */
object BackupImport {
    class Result(val data: BitData, val prefs: Map<String, String>, val summary: String)

    fun looksLikeExternal(root: JSONObject): Boolean =
        !Codec.isBit(root) && (root.has("transactions") || root.has("accounts"))

    private fun toMillis(v: Any?): Long? {
        return when (v) {
            null -> null
            JSONObject.NULL -> null
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: runCatching { java.time.Instant.parse(v).toEpochMilli() }.getOrNull()
                ?: runCatching {
                    java.time.LocalDateTime.parse(v).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                }.getOrNull()
            else -> null
        }
    }

    private fun mapIcon(id: String?, fallback: String): String {
        val s = id?.lowercase() ?: return fallback
        return when {
            "cash" in s || "money" in s -> "cash"
            "bank" in s -> "bank"
            "card" in s || "credit" in s -> "card"
            "wallet" in s -> "wallet"
            "saving" in s || "piggy" in s -> "savings"
            "food" in s || "drink" in s || "restaurant" in s || "meal" in s -> "food"
            "coffee" in s || "cafe" in s -> "cafe"
            "grocer" in s -> "grocery"
            "shop" in s || "cart" in s -> "shopping"
            "transport" in s || "bus" in s -> "transport"
            "car" in s || "vehicle" in s -> "car"
            "fuel" in s || "gas" in s -> "fuel"
            "flight" in s || "plane" in s || "travel" in s || "vacation" in s -> "flight"
            "home" in s || "house" in s || "rent" in s -> "home"
            "bill" in s || "fee" in s || "invoice" in s -> "bills"
            "phone" in s || "mobile" in s -> "phone"
            "game" in s -> "game"
            "movie" in s || "entertain" in s || "film" in s -> "movie"
            "music" in s -> "music"
            "book" in s -> "book"
            "educat" in s || "school" in s || "study" in s -> "school"
            "work" in s || "job" in s || "salary" in s || "business" in s -> "work"
            "health" in s || "medic" in s || "hospital" in s || "doctor" in s -> "health"
            "fit" in s || "gym" in s || "sport" in s -> "fitness"
            "pet" in s || "dog" in s || "cat" in s -> "pets"
            "gift" in s || "present" in s -> "gift"
            "heart" in s || "love" in s -> "heart"
            "cloth" in s || "fashion" in s -> "clothes"
            "star" in s -> "star"
            "trend" in s || "invest" in s || "stock" in s -> "trend"
            "tool" in s || "build" in s -> "build"
            else -> fallback
        }
    }

    fun parse(root: JSONObject): Result {
        var skipped = 0
        val accounts = ArrayList<Account>()
        root.optJSONArray("accounts").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            accounts.add(
                Account(
                    id = o.sOrNull("id") ?: return@forEachObj, name = o.sOrNull("name") ?: "Account",
                    color = o.iOr("color", Seed.palette[0]), icon = mapIcon(o.sOrNull("icon"), "wallet"),
                    includeInBalance = o.bOr("includeInBalance", true), order = o.dOr("orderNum", accounts.size.toDouble()),
                )
            )
        }
        val accIds = accounts.map { it.id }.toHashSet()

        val cats = ArrayList<Category>()
        root.optJSONArray("categories").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            cats.add(
                Category(
                    id = o.sOrNull("id") ?: return@forEachObj, name = o.sOrNull("name") ?: "Category",
                    color = o.iOr("color", Seed.palette[11]), icon = mapIcon(o.sOrNull("icon"), "category"),
                    order = o.dOr("orderNum", cats.size.toDouble()),
                )
            )
        }
        val catIds = cats.map { it.id }.toHashSet()

        // tags
        val tagNames = HashMap<String, String>()
        root.optJSONArray("tags").forEachObj { o ->
            val id = o.sOrNull("id") ?: return@forEachObj
            tagNames[id] = o.sOrNull("name") ?: return@forEachObj
        }
        val tagsFor = HashMap<String, MutableList<String>>()
        root.optJSONArray("tagAssociations").forEachObj { o ->
            val tid = o.sOrNull("tagId") ?: return@forEachObj
            val target = o.sOrNull("associatedId") ?: return@forEachObj
            val name = tagNames[tid] ?: return@forEachObj
            tagsFor.getOrPut(target) { ArrayList() }.add(name)
        }

        // transactions (remember last paid occurrence of every planned rule)
        val txns = ArrayList<Txn>()
        val lastDueByRule = HashMap<String, Long>()
        root.optJSONArray("transactions").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            val date = toMillis(if (o.has("dateTime")) o.opt("dateTime") else null)
            val rule = o.sOrNull("recurringRuleId")
            if (date == null) {
                skipped++ // upcoming (unpaid) planned occurrence
                return@forEachObj
            }
            if (rule != null) {
                val due = toMillis(if (o.has("dueDate")) o.opt("dueDate") else null) ?: date
                val prev = lastDueByRule[rule]
                if (prev == null || due > prev) lastDueByRule[rule] = due
            }
            val acc = o.sOrNull("accountId")
            if (acc == null || acc !in accIds) {
                skipped++
                return@forEachObj
            }
            val type = when (o.sOrNull("type")?.uppercase()) {
                "INCOME" -> TxType.INCOME
                "TRANSFER" -> TxType.TRANSFER
                else -> TxType.EXPENSE
            }
            val id = o.sOrNull("id") ?: newId()
            val to = o.sOrNull("toAccountId")
            val cid = o.sOrNull("categoryId")
            txns.add(
                Txn(
                    id = id, type = type, accountId = acc,
                    toAccountId = if (type == TxType.TRANSFER && to != null && to in accIds) to else null,
                    amount = o.dOr("amount"),
                    toAmount = if (type == TxType.TRANSFER && o.has("toAmount") && !o.isNull("toAmount")) o.dOr("toAmount") else null,
                    title = o.sOrNull("title") ?: "", description = o.sOrNull("description") ?: "",
                    categoryId = if (cid != null && cid in catIds) cid else null, date = date,
                    tags = tagsFor[id] ?: emptyList(),
                )
            )
        }
        // a transfer without a valid destination can't be balanced -> treat as expense
        val fixedTxns = txns.map {
            if (it.type == TxType.TRANSFER && it.toAccountId == null) it.copy(type = TxType.EXPENSE, toAmount = null) else it
        }

        val budgets = ArrayList<Budget>()
        root.optJSONArray("budgets").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            val split = Regex("[,;|\\s]+")
            budgets.add(
                Budget(
                    id = o.sOrNull("id") ?: return@forEachObj, name = o.sOrNull("name") ?: "Budget",
                    amount = o.dOr("amount"),
                    categoryIds = (o.sOrNull("categoryIdsSerialized") ?: "").split(split).filter { it.isNotBlank() && it in catIds },
                    accountIds = (o.sOrNull("accountIdsSerialized") ?: "").split(split).filter { it.isNotBlank() && it in accIds },
                    order = o.dOr("orderId", budgets.size.toDouble()),
                )
            )
        }

        val loans = ArrayList<Loan>()
        root.optJSONArray("loans").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            val acc = o.sOrNull("accountId")
            loans.add(
                Loan(
                    id = o.sOrNull("id") ?: return@forEachObj, name = o.sOrNull("name") ?: "Loan",
                    type = if (o.sOrNull("type")?.uppercase() == "LEND") LoanType.LEND else LoanType.BORROW,
                    amount = o.dOr("amount"), color = o.iOr("color", Seed.palette[9]),
                    icon = mapIcon(o.sOrNull("icon"), "bank"), accountId = if (acc != null && acc in accIds) acc else null,
                    order = o.dOr("orderNum", loans.size.toDouble()),
                )
            )
        }
        val loanIds = loans.map { it.id }.toHashSet()
        val records = ArrayList<LoanRecord>()
        root.optJSONArray("loanRecords").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            val lid = o.sOrNull("loanId") ?: return@forEachObj
            if (lid !in loanIds) return@forEachObj
            val acc = o.sOrNull("accountId")
            val increase = o.sOrNull("loanRecordType")?.uppercase() == "INCREASE"
            records.add(
                LoanRecord(
                    id = o.sOrNull("id") ?: newId(), loanId = lid, amount = o.dOr("amount"),
                    note = o.sOrNull("note") ?: "",
                    date = toMillis(if (o.has("dateTime")) o.opt("dateTime") else null) ?: System.currentTimeMillis(),
                    interest = o.bOr("interest") || increase, accountId = if (acc != null && acc in accIds) acc else null,
                )
            )
        }

        val planned = ArrayList<Planned>()
        root.optJSONArray("plannedPaymentRules").forEachObj { o ->
            if (o.bOr("isDeleted")) return@forEachObj
            val id = o.sOrNull("id") ?: return@forEachObj
            val acc = o.sOrNull("accountId") ?: return@forEachObj
            if (acc !in accIds) return@forEachObj
            val cid = o.sOrNull("categoryId")
            val tp = if (o.sOrNull("type")?.uppercase() == "INCOME") TxType.INCOME else TxType.EXPENSE
            val interval = when (o.sOrNull("intervalType")?.uppercase()) {
                "DAY" -> Interval.DAY
                "WEEK" -> Interval.WEEK
                "YEAR" -> Interval.YEAR
                else -> Interval.MONTH
            }
            val start = toMillis(if (o.has("startDate")) o.opt("startDate") else null) ?: System.currentTimeMillis()
            val oneTime = o.bOr("oneTime")
            val proto = Planned(
                id = id, title = o.sOrNull("title") ?: "", description = o.sOrNull("description") ?: "",
                type = tp, accountId = acc, amount = o.dOr("amount"), categoryId = if (cid != null && cid in catIds) cid else null,
                oneTime = oneTime, intervalN = o.iOr("intervalN", 1).coerceAtLeast(1), interval = interval, nextDue = start,
            )
            val last = lastDueByRule[id]
            var next = start
            if (last != null) {
                if (oneTime) return@forEachObj // already paid
                var guard = 0
                while (next <= last && guard++ < 5000) next = proto.advance(next)
            }
            planned.add(proto.copy(nextDue = next))
        }

        val prefs = HashMap<String, String>()
        val st = root.optJSONArray("settings")?.optJSONObject(0)
        if (st != null) {
            st.sOrNull("currency")?.let { if (it.isNotBlank()) prefs["currency"] = it }
            st.sOrNull("name")?.let { if (it.isNotBlank()) prefs["name"] = it }
        }
        val sp = root.optJSONObject("sharedPrefs")
        if (sp != null) {
            sp.sOrNull("hide_current_balance")?.let { prefs["hideBalance"] = it }
            sp.sOrNull("transfers_as_inc_exp")?.let { prefs["transfersAsIncExp"] = it }
        }

        val data = BitData(
            accounts = accounts.sortedBy { it.order }, categories = cats.sortedBy { it.order }, txns = fixedTxns,
            budgets = budgets.sortedBy { it.order }, loans = loans.sortedBy { it.order }, loanRecords = records,
            planned = planned, goals = emptyList(),
        )
        val summary = "${accounts.size} accounts, ${cats.size} categories, ${fixedTxns.size} transactions, " +
            "${budgets.size} budgets, ${loans.size} loans, ${planned.size} planned payments" +
            (if (skipped > 0) " ($skipped unpaid/invalid items skipped)" else "")
        return Result(data, prefs, summary)
    }
}
