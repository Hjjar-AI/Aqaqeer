package com.aqaqeer.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/** Installation-local presentation state, excluded from explicit catalog backups and shared files. */
internal object FetchedChanges {
    // Order launch/finish events and post-refresh commits without blocking activity creation.
    val sessionDispatcher: CoroutineDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val sessionScope = CoroutineScope(SupervisorJob() + sessionDispatcher)
    private val mutable = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val ids = mutable.asStateFlow()
    private val removedMutable = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    /** Pharmacy id to the readable names of medications deleted by a recent sync. */
    val removed = removedMutable.asStateFlow()
    private var active = false
    private var session = 0L
    private var preferences: android.content.SharedPreferences? = null
    private val retained = mutableMapOf<Pair<String, String>, Long>()
    private data class Removal(val name: String, val expiry: Long)
    // A deleted medication has no card to mark, so its name is kept for display until the marker would retire.
    private val removedRetained = mutableMapOf<Pair<String, String>, Removal>()

    fun scheduleSessionStart(context: Context) {
        val application = context.applicationContext
        sessionScope.launch { beginSession(application) }
    }

    fun scheduleTaskFinish() {
        sessionScope.launch { finishTask() }
    }

    @Synchronized fun beginSession(context: Context) {
        if (active) return
        load(context, newSession = true)
        active = true
        persist()
    }

    private fun load(context: Context, newSession: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences("fetched_changes", Context.MODE_PRIVATE)
        preferences = prefs
        session = prefs.getLong("session", 0L) + if (newSession) 1 else 0
        retained.clear()
        removedRetained.clear()
        prefs.getStringSet("markers", emptySet()).orEmpty().forEach { line ->
            val parts = line.split('|')
            if (parts.size == 3) parts[2].toLongOrNull()?.takeIf { it >= session }?.let {
                retained[parts[0] to parts[1]] = it
            }
        }
        // Absent on installations that predate this key; an empty set needs no migration.
        prefs.getStringSet("removed", emptySet()).orEmpty().forEach { line ->
            val parts = line.split('|')
            val expiry = parts.getOrNull(3)?.toLongOrNull()
            if (parts.size == 4 && expiry != null && expiry >= session)
                removedRetained[decode(parts[0]) to decode(parts[1])] = Removal(decode(parts[2]), expiry)
        }
        // Earlier app versions could retain a change marker after recording the same ID as removed.
        retained.keys.removeAll(removedRetained.keys)
    }
    private fun encode(value: String) = java.net.URLEncoder.encode(value, "UTF-8")
    private fun decode(value: String) = java.net.URLDecoder.decode(value, "UTF-8")
    @Synchronized fun finishTask() { active = false }

    /** [removed] maps the id of each medication deleted by this sync to the name readers should see. */
    @Synchronized fun record(context: Context, pharmacyId: String, medications: Set<String>,
        removed: Map<String, String> = emptyMap()) {
        if (medications.isEmpty() && removed.isEmpty()) return
        if (preferences == null) load(context, newSession = false)
        val expiry = session + if (active) 1 else 2
        medications.forEach { retained[pharmacyId to it] = expiry }
        // A medication that came back is shown as changed, not as removed.
        removedRetained.keys.removeAll { (pharmacy, id) -> pharmacy == pharmacyId && id in medications }
        removed.forEach { (id, name) ->
            val key = pharmacyId to id
            retained.remove(key)
            removedRetained[key] = Removal(name, expiry)
        }
        persist()
    }
    private fun persist() {
        // Small non-secret state is committed before advertising it to the browse projection.
        val stored = preferences?.edit()?.putLong("session", session)?.putStringSet("markers",
            retained.map { (key, expiry) -> "${key.first}|${key.second}|$expiry" }.toSet())
            ?.putStringSet("removed", removedRetained.map { (key, removal) ->
                "${encode(key.first)}|${encode(key.second)}|${encode(removal.name)}|${removal.expiry}"
            }.toSet())?.commit() == true
        if (stored) {
            mutable.value = retained.keys.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }
            removedMutable.value = removedRetained.entries.groupBy({ it.key.first }, { it.value.name })
                .mapValues { it.value.distinct().sorted() }
        }
    }
}

/** Medications in [before] that [after] no longer contains, keyed by id with the identity readers recognise. */
internal fun removedMedicationNames(before: CatalogSnapshot, after: CatalogSnapshot): Map<String, String> {
    val remaining = after.medications.mapTo(HashSet()) { it.id }
    return before.medications.filter { it.id !in remaining }.associate { medication ->
        medication.id to MedicationPresentation.identity(medication, before.formsById[medication.formId]?.nameAr)
    }
}
