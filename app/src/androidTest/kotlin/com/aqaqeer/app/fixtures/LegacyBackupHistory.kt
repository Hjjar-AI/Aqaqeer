package com.aqaqeer.app.fixtures

import com.aqaqeer.app.backup.backupTables
import com.aqaqeer.app.data.DatabaseFactory
import com.aqaqeer.app.security.files.ProtectedSpool
import com.aqaqeer.app.security.files.V1BackupEnvelope
import java.io.File
import java.util.Base64

/** Add real donor History rows in the legacy v1 cell layout to a small synthetic backup. */
internal suspend fun legacyBackupWithHistory(
    factory: DatabaseFactory, source: File, target: File, password: CharArray,
) {
    val directory = requireNotNull(target.parentFile)
    val envelope = V1BackupEnvelope()
    val payload = envelope.read(source.inputStream(), directory, password).use { plain ->
        plain.input().bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    val emptyHistory = "\"history\":[]"
    val start = payload.indexOf(emptyHistory)
    check(start >= 0 && start == payload.lastIndexOf(emptyHistory))
    val columns = backupTables.getValue("history")
    val expressions = columns.joinToString(",") { "CAST(`$it` AS BLOB)" }
    ProtectedSpool(directory).use { plain ->
        plain.output().bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(payload.substring(0, start) + "\"history\":[")
            val database = factory.open()
            try {
                database.openHelper.readableDatabase.query("SELECT $expressions FROM history ORDER BY rowid").use { rows ->
                    var first = true
                    while (rows.moveToNext()) {
                        if (!first) writer.write(",")
                        first = false
                        writer.write("[")
                        columns.indices.forEach { column ->
                            if (column > 0) writer.write(",")
                            if (rows.isNull(column)) writer.write("null") else {
                                val bytes = rows.getBlob(column)
                                writer.write("[")
                                for (offset in bytes.indices step 8192) {
                                    if (offset > 0) writer.write(",")
                                    val chunk = bytes.copyOfRange(offset, minOf(offset + 8192, bytes.size))
                                    writer.write("\"${Base64.getEncoder().encodeToString(chunk)}\"")
                                }
                                writer.write("]")
                            }
                        }
                        writer.write("]")
                    }
                    check(!first)
                }
            } finally { database.close() }
            writer.write("]" + payload.substring(start + emptyHistory.length))
        }
        envelope.write(plain, target, password)
    }
}
