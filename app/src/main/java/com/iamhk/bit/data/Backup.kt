package com.iamhk.bit.data

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.Locale
import java.util.zip.ZipInputStream

class ImportResult(
    val ok: Boolean,
    val source: String,
    val summary: String,
    val data: BitData?,
    val prefs: Map<String, String>,
)

object Backup {
    private fun decodeText(b: ByteArray): String {
        fun u(i: Int): Int = b[i].toInt() and 0xFF
        if (b.size >= 2 && ((u(0) == 0xFE && u(1) == 0xFF) || (u(0) == 0xFF && u(1) == 0xFE))) {
            return String(b, Charsets.UTF_16) // BOM decides the byte order
        }
        if (b.size >= 3 && u(0) == 0xEF && u(1) == 0xBB && u(2) == 0xBF) {
            return String(b, 3, b.size - 3, Charsets.UTF_8)
        }
        if (b.size >= 2 && u(0) == 0 && u(1) != 0) return String(b, Charsets.UTF_16BE)
        if (b.size >= 2 && u(1) == 0 && u(0) != 0) return String(b, Charsets.UTF_16LE)
        return String(b, Charsets.UTF_8)
    }

    /** Accepts a Bit backup (.json) or a compatible budget-app backup (.zip or .json). */
    fun parse(bytes: ByteArray): ImportResult {
        return try {
            var payload = bytes
            if (bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
                ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                    var e = zis.nextEntry
                    while (e != null) {
                        if (!e.isDirectory && e.name.endsWith(".json", ignoreCase = true)) {
                            payload = zis.readBytes()
                            break
                        }
                        e = zis.nextEntry
                    }
                }
            }
            val text = decodeText(payload).trim().removePrefix("﻿")
            val root = JSONObject(text)
            if (Codec.isBit(root)) {
                val dec = Codec.decode(text)
                ImportResult(
                    true, "Bit backup",
                    "${dec.data.accounts.size} accounts, ${dec.data.txns.size} transactions, ${dec.data.categories.size} categories",
                    dec.data, dec.prefs,
                )
            } else if (BackupImport.looksLikeExternal(root)) {
                val r = BackupImport.parse(root)
                ImportResult(true, "Other budget app", r.summary, r.data, r.prefs)
            } else {
                ImportResult(false, "", "This file is not a supported backup (Bit .json, or a compatible .zip / .json).", null, emptyMap())
            }
        } catch (e: Exception) {
            ImportResult(false, "", "Could not read this file (${e.javaClass.simpleName}).", null, emptyMap())
        }
    }

    fun readUri(ctx: Context, uri: Uri): ImportResult {
        val bytes = try {
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            null
        } ?: return ImportResult(false, "", "Could not open the selected file.", null, emptyMap())
        return parse(bytes)
    }

    fun applyPrefs(p: Map<String, String>) {
        p["currency"]?.let { if (it.length in 2..5) Prefs.currency = it.uppercase(Locale.ROOT) }
        p["name"]?.let { if (Prefs.name.isBlank() || it.isNotBlank()) Prefs.name = it }
        p["hideBalance"]?.let { Prefs.hideBalance = it == "true" }
        p["hideIncExp"]?.let { Prefs.hideIncExp = it == "true" }
        p["indianGrouping"]?.let { Prefs.indianGrouping = it == "true" }
        p["transfersAsIncExp"]?.let { Prefs.transfersAsIncExp = it == "true" }
        Prefs.save()
    }

    fun writeText(ctx: Context, uri: Uri, text: String): Boolean = try {
        ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        true
    } catch (e: Exception) {
        false
    }

    fun exportJson(ctx: Context, uri: Uri): Boolean = writeText(ctx, uri, Codec.encode(Repo.data.value, true))

    private fun csvCell(s: String): String {
        val needs = s.contains(',') || s.contains('"') || s.contains('\n')
        return if (needs) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    fun csv(d: BitData, txns: List<Txn>): String {
        val sb = StringBuilder("Date,Type,Account,To account,Category,Title,Description,Amount,To amount,Tags\n")
        val fmt = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        for (t in txns.sortedByDescending { it.date }) {
            sb.append(com.iamhk.bit.util.Tm.ldt(t.date).format(fmt)).append(',')
                .append(t.type.name).append(',')
                .append(csvCell(d.accountMap[t.accountId]?.name ?: "")).append(',')
                .append(csvCell(t.toAccountId?.let { d.accountMap[it]?.name } ?: "")).append(',')
                .append(csvCell(t.categoryId?.let { d.categoryMap[it]?.name } ?: "")).append(',')
                .append(csvCell(t.title)).append(',')
                .append(csvCell(t.description)).append(',')
                .append(t.amount).append(',')
                .append(t.toAmount?.toString() ?: "").append(',')
                .append(csvCell(t.tags.joinToString(" "))).append('\n')
        }
        return sb.toString()
    }
}
