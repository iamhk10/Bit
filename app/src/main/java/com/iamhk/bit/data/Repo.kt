package com.iamhk.bit.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

/** In-memory single source of truth, persisted as one JSON file in app-private storage. */
object Repo {
    private val _data = MutableStateFlow(BitData())
    val data: StateFlow<BitData> = _data.asStateFlow()

    private lateinit var dir: File
    private lateinit var file: File
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saveJob: Job? = null

    fun init(ctx: Context) {
        dir = ctx.filesDir
        file = File(dir, "bit_data.json")
        var d = BitData()
        if (file.exists()) {
            try {
                d = Codec.decode(file.readText()).data
            } catch (e: Exception) {
                runCatching { file.copyTo(File(dir, "bit_data.corrupt.json"), overwrite = true) }
            }
        }
        if (!Prefs.seeded && d.isEmpty()) {
            d = Seed.default()
            Prefs.seeded = true
            Prefs.save()
        }
        _data.value = d
        scheduleSave()
    }

    // ---------------------------------------------------------------- persistence
    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(350)
            writeNow()
        }
    }

    fun flush() {
        saveJob?.cancel()
        writeNow()
    }

    @Synchronized
    private fun writeNow() {
        try {
            val tmp = File(dir, "bit_data.json.tmp")
            tmp.writeText(Codec.encode(_data.value, false))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        } catch (e: Exception) {
            // best effort
        }
    }

    fun update(block: (BitData) -> BitData) {
        _data.update(block)
        scheduleSave()
    }

    // ---------------------------------------------------------------- auto backups
    fun autoBackupDir(): File = File(dir, "autobackups").also { it.mkdirs() }

    fun autoBackups(): List<File> =
        autoBackupDir().listFiles()?.filter { it.name.endsWith(".json") }?.sortedByDescending { it.name } ?: emptyList()

    fun autoBackupIfNeeded() {
        val today = LocalDate.now().toString()
        if (Prefs.lastAutoBackup == today || _data.value.isEmpty()) return
        Prefs.lastAutoBackup = today
        Prefs.save()
        val snapshot = _data.value
        scope.launch {
            try {
                File(autoBackupDir(), "bit-$today.json").writeText(Codec.encode(snapshot, true))
                autoBackups().drop(7).forEach { it.delete() }
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    // ---------------------------------------------------------------- transactions
    fun addTxn(t: Txn) = update { it.copy(txns = it.txns + t) }
    fun updateTxn(t: Txn) = update { d -> d.copy(txns = d.txns.map { if (it.id == t.id) t else it }) }
    fun deleteTxn(id: String) = update { d -> d.copy(txns = d.txns.filter { it.id != id }) }
    fun duplicateTxn(t: Txn) = addTxn(t.copy(id = newId(), date = System.currentTimeMillis()))

    // ---------------------------------------------------------------- accounts
    fun upsertAccount(a: Account) = update { d ->
        if (d.accounts.any { it.id == a.id }) d.copy(accounts = d.accounts.map { if (it.id == a.id) a else it })
        else d.copy(accounts = d.accounts + a.copy(order = (d.accounts.maxOfOrNull { it.order } ?: -1.0) + 1))
    }

    fun deleteAccount(id: String) = update { d ->
        d.copy(
            accounts = d.accounts.filter { it.id != id },
            txns = d.txns.filter { it.accountId != id && it.toAccountId != id },
            planned = d.planned.filter { it.accountId != id && it.toAccountId != id },
            loans = d.loans.map { if (it.accountId == id) it.copy(accountId = null) else it },
            loanRecords = d.loanRecords.map { if (it.accountId == id) it.copy(accountId = null) else it },
        )
    }

    // ---------------------------------------------------------------- categories
    fun upsertCategory(c: Category) = update { d ->
        if (d.categories.any { it.id == c.id }) d.copy(categories = d.categories.map { if (it.id == c.id) c else it })
        else d.copy(categories = d.categories + c.copy(order = (d.categories.maxOfOrNull { it.order } ?: -1.0) + 1))
    }

    fun deleteCategory(id: String) = update { d ->
        d.copy(
            categories = d.categories.filter { it.id != id },
            txns = d.txns.map { if (it.categoryId == id) it.copy(categoryId = null) else it },
            budgets = d.budgets.map { it.copy(categoryIds = it.categoryIds.filter { c -> c != id }) },
            planned = d.planned.map { if (it.categoryId == id) it.copy(categoryId = null) else it },
        )
    }

    // ---------------------------------------------------------------- budgets
    fun upsertBudget(b: Budget) = update { d ->
        if (d.budgets.any { it.id == b.id }) d.copy(budgets = d.budgets.map { if (it.id == b.id) b else it })
        else d.copy(budgets = d.budgets + b.copy(order = (d.budgets.maxOfOrNull { it.order } ?: -1.0) + 1))
    }

    fun deleteBudget(id: String) = update { d -> d.copy(budgets = d.budgets.filter { it.id != id }) }

    // ---------------------------------------------------------------- loans
    fun upsertLoan(l: Loan) = update { d ->
        if (d.loans.any { it.id == l.id }) d.copy(loans = d.loans.map { if (it.id == l.id) l else it })
        else d.copy(loans = d.loans + l.copy(order = (d.loans.maxOfOrNull { it.order } ?: -1.0) + 1))
    }

    fun deleteLoan(id: String) = update { d ->
        d.copy(loans = d.loans.filter { it.id != id }, loanRecords = d.loanRecords.filter { it.loanId != id })
    }

    fun addLoanRecord(r: LoanRecord) = update { it.copy(loanRecords = it.loanRecords + r) }
    fun deleteLoanRecord(id: String) = update { d -> d.copy(loanRecords = d.loanRecords.filter { it.id != id }) }

    // ---------------------------------------------------------------- planned payments
    fun upsertPlanned(p: Planned) = update { d ->
        if (d.planned.any { it.id == p.id }) d.copy(planned = d.planned.map { if (it.id == p.id) p else it })
        else d.copy(planned = d.planned + p)
    }

    fun deletePlanned(id: String) = update { d -> d.copy(planned = d.planned.filter { it.id != id }) }

    /** Turns one occurrence into a real transaction (or only skips it) and moves the schedule on. */
    fun payPlanned(id: String, skipOnly: Boolean = false) = update { d ->
        val p = d.planned.firstOrNull { it.id == id } ?: return@update d
        val txns = if (skipOnly) d.txns else d.txns + Txn(
            type = p.type, accountId = p.accountId, toAccountId = p.toAccountId, amount = p.amount,
            toAmount = if (p.type == TxType.TRANSFER) p.amount else null,
            title = p.title, description = p.description, categoryId = p.categoryId,
            date = System.currentTimeMillis(),
        )
        val planned = if (p.oneTime) d.planned.filter { it.id != id }
        else d.planned.map { if (it.id == id) it.copy(nextDue = p.advance(p.nextDue)) else it }
        d.copy(txns = txns, planned = planned)
    }

    // ---------------------------------------------------------------- goals
    fun upsertGoal(g: Goal) = update { d ->
        if (d.goals.any { it.id == g.id }) d.copy(goals = d.goals.map { if (it.id == g.id) g else it })
        else d.copy(goals = d.goals + g)
    }

    fun deleteGoal(id: String) = update { d -> d.copy(goals = d.goals.filter { it.id != id }) }

    /** [delta] > 0 adds money to the goal, < 0 takes money out. Optionally mirrors it in an account. */
    fun moveGoalMoney(goalId: String, delta: Double, accountId: String?) = update { d ->
        val g = d.goals.firstOrNull { it.id == goalId } ?: return@update d
        val newSaved = (g.saved + delta).coerceAtLeast(0.0)
        val txns = if (accountId != null && d.accountMap.containsKey(accountId)) {
            d.txns + Txn(
                type = if (delta > 0) TxType.EXPENSE else TxType.INCOME, accountId = accountId,
                amount = kotlin.math.abs(delta),
                title = (if (delta > 0) "Savings: " else "From savings: ") + g.name,
                date = System.currentTimeMillis(),
            )
        } else d.txns
        d.copy(goals = d.goals.map { if (it.id == goalId) it.copy(saved = newSaved) else it }, txns = txns)
    }

    // ---------------------------------------------------------------- import / reset
    fun replaceAll(d: BitData) {
        _data.value = d
        scheduleSave()
    }

    fun merge(n: BitData) = update { c ->
        // Accounts / categories that already exist (same name) are reused instead of duplicated.
        val accMap = HashMap<String, String>()
        val newAccounts = ArrayList<Account>()
        val accByName = c.accounts.associateBy { it.name.trim().lowercase() }.toMutableMap()
        for (a in n.accounts) {
            val hit = c.accounts.firstOrNull { it.id == a.id } ?: accByName[a.name.trim().lowercase()]
            if (hit != null) accMap[a.id] = hit.id else {
                newAccounts.add(a)
                accByName[a.name.trim().lowercase()] = a
            }
        }
        val catMap = HashMap<String, String>()
        val newCats = ArrayList<Category>()
        val catByName = c.categories.associateBy { it.name.trim().lowercase() }.toMutableMap()
        for (k in n.categories) {
            val hit = c.categories.firstOrNull { it.id == k.id } ?: catByName[k.name.trim().lowercase()]
            if (hit != null) catMap[k.id] = hit.id else {
                newCats.add(k)
                catByName[k.name.trim().lowercase()] = k
            }
        }
        fun a(id: String) = accMap[id] ?: id
        fun an(id: String?) = id?.let { accMap[it] ?: it }
        fun k(id: String?) = id?.let { catMap[it] ?: it }
        BitData(
            accounts = c.accounts + newAccounts,
            categories = c.categories + newCats,
            txns = union(c.txns, n.txns.map { it.copy(accountId = a(it.accountId), toAccountId = an(it.toAccountId), categoryId = k(it.categoryId)) }) { it.id },
            budgets = union(c.budgets, n.budgets.map { b -> b.copy(categoryIds = b.categoryIds.map { x -> catMap[x] ?: x }, accountIds = b.accountIds.map { x -> accMap[x] ?: x }) }) { it.id },
            loans = union(c.loans, n.loans.map { it.copy(accountId = an(it.accountId)) }) { it.id },
            loanRecords = union(c.loanRecords, n.loanRecords.map { it.copy(accountId = an(it.accountId)) }) { it.id },
            planned = union(c.planned, n.planned.map { it.copy(accountId = a(it.accountId), toAccountId = an(it.toAccountId), categoryId = k(it.categoryId)) }) { it.id },
            goals = union(c.goals, n.goals) { it.id },
        )
    }

    /** Remove categories that no transaction, budget or planned payment uses. Returns how many. */
    fun removeUnusedCategories(): Int {
        val d = _data.value
        val used = HashSet<String>()
        d.txns.forEach { t -> t.categoryId?.let { used.add(it) } }
        d.planned.forEach { p -> p.categoryId?.let { used.add(it) } }
        d.budgets.forEach { b -> used.addAll(b.categoryIds) }
        val keep = d.categories.filter { it.id in used }
        val removed = d.categories.size - keep.size
        if (removed > 0) update { it.copy(categories = keep) }
        return removed
    }

    private fun <T> union(a: List<T>, b: List<T>, id: (T) -> String): List<T> {
        val seen = a.map(id).toHashSet()
        return a + b.filter { seen.add(id(it)) }
    }

    fun wipe() {
        replaceAll(BitData())
    }
}
