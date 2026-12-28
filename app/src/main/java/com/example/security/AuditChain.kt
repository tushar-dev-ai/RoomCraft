package com.example.security

import com.example.data.AuditLogEntry
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Computes and verifies a SHA-256 hash chain across append-only audit log entries
 * so any missing, reordered, or altered entry is detected immediately.
 */
object AuditChain {
    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun computeEntryHash(
        prevHash: String,
        userId: String,
        eventType: String,
        summary: String,
        seq: Long,
    ): String {
        val canonical = "$prevHash|$userId|$eventType|$summary|$seq"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyChain(entries: List<AuditLogEntry>): Boolean {
        if (entries.isEmpty()) return true
        val ordered = entries.sortedBy { it.seq }
        var expectedPrev: String? = if (ordered.first().seq == 1L) GENESIS_HASH else null
        var expectedSeq: Long? = if (ordered.first().seq == 1L) 1L else null
        for (entry in ordered) {
            if (expectedPrev != null && entry.prevHash != expectedPrev) return false
            if (expectedSeq != null && entry.seq != expectedSeq) return false
            val recomputed = computeEntryHash(
                prevHash = entry.prevHash,
                userId = entry.userId,
                eventType = entry.eventType,
                summary = entry.summary,
                seq = entry.seq,
            )
            if (!MessageDigest.isEqual(
                    recomputed.toByteArray(StandardCharsets.UTF_8),
                    entry.entryHash.toByteArray(StandardCharsets.UTF_8),
                )
            ) {
                return false
            }
            expectedPrev = entry.entryHash
            expectedSeq = entry.seq + 1L
        }
        return true
    }
}
