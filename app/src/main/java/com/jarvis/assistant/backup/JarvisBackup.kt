package com.jarvis.assistant.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.jarvis.assistant.memory.MemoryStore
import com.jarvis.assistant.service.JarvisService
import com.jarvis.assistant.routines.Routine
import com.jarvis.assistant.routines.RoutineStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Versioned app-owned backup. Provider credentials and runtime tokens are never exported.
 * Restore requires Master Jarvis to be off and validates the entire archive before applying it.
 */
class JarvisBackup(private val context: Context) {
    data class Report(val files: Int, val bytes: Long, val includedModels: Boolean)

    fun export(output: OutputStream, includeModels: Boolean): Report {
        require(!isMasterOn()) { "Turn Master Jarvis off before creating a backup." }
        val stage = File(context.cacheDir, "jarvis-backup-${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val entries = linkedMapOf<String, File>()
            entries["settings.json"] = File(stage, "settings.json").apply { writeText(settingsJson().toString()) }
            entries["routines.json"] = File(stage, "routines.json").apply { writeText(routinesJson().toString()) }

            val store = MemoryStore.get(context)
            store.writableDatabase.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { }
            store.close()
            val db = context.getDatabasePath(DB_NAME)
            if (db.isFile) entries["memory.db"] = db

            if (includeModels) MODEL_DIRS.forEach { name ->
                val root = File(context.filesDir, name)
                if (root.isDirectory) root.walkTopDown().filter { it.isFile && !it.name.endsWith(".part") }.forEach { file ->
                    val canonicalRoot = root.canonicalPath + File.separator
                    require(file.canonicalPath.startsWith(canonicalRoot)) { "Unexpected model file path." }
                    entries["$name/${file.relativeTo(root).invariantSeparatorsPath}"] = file
                }
            }

            val total = entries.values.sumOf { it.length() }
            require(total <= MAX_TOTAL_BYTES) { "Backup is too large (maximum 2 GB)." }
            val fileHashes = JSONObject()
            entries.forEach { (name, file) -> fileHashes.put(name, sha256(file)) }
            val manifest = JSONObject()
                .put("schemaVersion", SCHEMA_VERSION)
                .put("createdAt", System.currentTimeMillis())
                .put("appId", context.packageName)
                .put("includeModels", includeModels)
                .put("files", fileHashes)

            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                entries.forEach { (name, file) ->
                    zip.putNextEntry(ZipEntry(name))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            return Report(entries.size + 1, total, includeModels)
        } finally {
            stage.deleteRecursively()
        }
    }

    fun restore(input: InputStream): Report {
        require(!isMasterOn()) { "Turn Master Jarvis off before restoring a backup." }
        val stage = File(context.cacheDir, "jarvis-restore-${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val extracted = linkedSetOf<String>()
            var totalBytes = 0L
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name
                        require(isAllowedEntry(name)) { "The backup contains an unsupported file path." }
                        require(extracted.add(name)) { "The backup contains duplicate file entries." }
                        require(extracted.size <= MAX_ENTRIES) { "The backup contains too many files." }
                        val target = File(stage, name)
                        require(target.canonicalPath.startsWith(stage.canonicalPath + File.separator)) { "Unsafe backup path." }
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { out ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = zip.read(buffer)
                                if (n < 0) break
                                totalBytes += n
                                require(totalBytes <= MAX_TOTAL_BYTES) { "The backup exceeds the 2 GB size limit." }
                                out.write(buffer, 0, n)
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val manifestFile = File(stage, "manifest.json")
            require(manifestFile.isFile) { "This is not a Jarvis backup." }
            val manifest = JSONObject(manifestFile.readText())
            require(manifest.optInt("schemaVersion", -1) == SCHEMA_VERSION) { "This backup version is not supported." }
            require(manifest.optString("appId") == context.packageName) { "This backup belongs to a different app." }
            val expected = manifest.getJSONObject("files")
            val expectedNames = expected.keys().asSequence().toSet()
            require(expectedNames == extracted.filter { it != "manifest.json" }.toSet()) { "The backup file list is incomplete or inconsistent." }
            expectedNames.forEach { name ->
                val file = File(stage, name)
                require(file.isFile && sha256(file) == expected.getString(name)) { "Backup integrity check failed for $name." }
            }

            val settingsFile = File(stage, "settings.json")
            val routinesFile = File(stage, "routines.json")
            require(settingsFile.isFile && routinesFile.isFile) { "The backup is missing required app data." }
            val restoredSettings = JSONObject(settingsFile.readText())
            val restoredRoutines = validateRoutines(JSONArray(routinesFile.readText()))
            val memoryFile = File(stage, "memory.db")
            if (memoryFile.isFile) validateDatabase(memoryFile)

            // Models are copied only after every archive entry and checksum has been validated.
            MODEL_DIRS.forEach { name -> restoreModelDirectory(File(stage, name), name) }
            if (memoryFile.isFile) installDatabase(memoryFile)
            applySettings(restoredSettings)
            check(context.getSharedPreferences(ROUTINES_PREFS, Context.MODE_PRIVATE).edit()
                .putString("items", restoredRoutines.toString()).commit()) { "Could not restore routines." }
            return Report(extracted.size + 1, totalBytes, manifest.optBoolean("includeModels", false))
        } finally {
            stage.deleteRecursively()
        }
    }

    private fun settingsJson(): JSONObject {
        val out = JSONObject()
        context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE).all.forEach { (key, value) ->
            if (isSecretPreference(key)) return@forEach
            when (value) {
                is String -> out.put(key, if (key == "profiles") sanitizeProfiles(value) else value)
                is Boolean, is Int, is Long, is Float, is Double -> out.put(key, value)
                is Set<*> -> out.put(key, JSONObject().put("stringSet", JSONArray(value.map { it.toString() })))
            }
        }
        // Never resume microphones or background work automatically after a restore.
        out.put("switched_on", false)
        return out
    }

    private fun sanitizeProfiles(raw: String): String {
        val profiles = JSONArray(raw)
        for (i in 0 until profiles.length()) profiles.optJSONObject(i)?.put("key", "")
        return profiles.toString()
    }

    private fun applySettings(restored: JSONObject) {
        val prefs = context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val keys = restored.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (isSecretPreference(key)) continue
            val value = restored.opt(key)
            when (value) {
                is String -> editor.putString(key, if (key == "profiles") mergeProfileKeys(value, prefs.getString(key, null)) else value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Double -> editor.putFloat(key, value.toFloat())
                is JSONObject -> if (value.has("stringSet")) {
                    val array = value.optJSONArray("stringSet") ?: JSONArray()
                    editor.putStringSet(key, (0 until array.length()).map { array.optString(it) }.toSet())
                }
            }
        }
        editor.putBoolean("switched_on", false)
        check(editor.commit()) { "Could not restore Jarvis settings." }
    }

    /** Keep an existing credential only when the profile identity and credential origin still match. */
    private fun mergeProfileKeys(restored: String, current: String?): String {
        val old = runCatching { JSONArray(current ?: "[]") }.getOrDefault(JSONArray())
        val byId = (0 until old.length()).mapNotNull { old.optJSONObject(it) }.associateBy { it.optString("id") }
        val fresh = JSONArray(restored)
        for (i in 0 until fresh.length()) {
            val profile = fresh.optJSONObject(i) ?: continue
            val prior = byId[profile.optString("id")] ?: continue
            if (profile.optString("key").isBlank() &&
                prior.optString("provider") == profile.optString("provider") &&
                prior.optString("keyProvider") == profile.optString("keyProvider") &&
                prior.optString("keyOrigin") == profile.optString("keyOrigin")) {
                profile.put("key", prior.optString("key"))
            }
        }
        return fresh.toString()
    }

    private fun routinesJson(): JSONArray = JSONArray().also { array ->
        RoutineStore(context).all().forEach { array.put(it.json()) }
    }

    private fun validateRoutines(array: JSONArray): JSONArray {
        require(array.length() <= MAX_ROUTINES) { "The backup contains too many routines." }
        val names = mutableSetOf<String>()
        val ids = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val routine = Routine.read(array.getJSONObject(i))
            require(routine.id.isNotBlank() && routine.id.length <= 100)
            require(routine.name.isNotBlank() && routine.name.length <= Routine.MAX_NAME)
            require(routine.steps.isNotEmpty() && routine.steps.size <= Routine.MAX_STEPS)
            require(ids.add(routine.id)) { "Duplicate routine ID in backup." }
            require(names.add(Routine.key(routine.name))) { "Duplicate routine name in backup." }
        }
        return array
    }

    private fun validateDatabase(file: File) {
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            db.rawQuery("PRAGMA integrity_check", null).use {
                require(it.moveToFirst() && it.getString(0) == "ok") { "The memory database is damaged." }
            }
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='fact'", null).use {
                require(it.moveToFirst()) { "The memory database schema is not recognized." }
            }
        } finally {
            db.close()
        }
    }

    private fun installDatabase(source: File) {
        val helper = MemoryStore.get(context)
        helper.close()
        val destination = context.getDatabasePath(DB_NAME)
        destination.parentFile?.mkdirs()
        val staged = File(destination.parentFile, "$DB_NAME.restore")
        val previous = File(destination.parentFile, "$DB_NAME.previous")
        File(destination.path + "-wal").delete()
        File(destination.path + "-shm").delete()
        source.copyTo(staged, overwrite = true)
        if (previous.exists()) previous.delete()
        if (destination.exists() && !destination.renameTo(previous)) {
            staged.delete()
            throw IllegalStateException("Could not preserve the current memory database.")
        }
        if (!staged.renameTo(destination)) {
            previous.takeIf { it.exists() }?.renameTo(destination)
            throw IllegalStateException("Could not install the restored memory database.")
        }
        previous.delete()
    }

    private fun restoreModelDirectory(source: File, name: String) {
        if (!source.isDirectory) return
        val root = File(context.filesDir, name)
        source.walkTopDown().filter { it.isFile }.forEach { file ->
            val relative = file.relativeTo(source).invariantSeparatorsPath
            val target = File(root, relative)
            require(target.canonicalPath.startsWith(root.canonicalPath + File.separator))
            target.parentFile?.mkdirs()
            val staged = File(target.parentFile, target.name + ".restore")
            file.copyTo(staged, overwrite = true)
            val previous = File(target.parentFile, target.name + ".previous")
            if (previous.exists()) previous.delete()
            if (target.exists() && !target.renameTo(previous)) {
                staged.delete()
                throw IllegalStateException("Could not preserve model file $relative.")
            }
            if (!staged.renameTo(target)) {
                previous.takeIf { it.exists() }?.renameTo(target)
                throw IllegalStateException("Could not install model file $relative.")
            }
            previous.delete()
        }
    }

    private fun isAllowedEntry(name: String): Boolean {
        if (name.isBlank() || name.startsWith("/") || name.contains('\\')) return false
        if (name.split('/').any { it.isBlank() || it == "." || it == ".." }) return false
        return name == "manifest.json" || name == "settings.json" || name == "routines.json" || name == "memory.db" ||
            MODEL_DIRS.any { name.startsWith("$it/") }
    }

    private fun isSecretPreference(key: String): Boolean =
        key == "runtime_key" || key == "key" || key.endsWith("_key") || key.contains(".key")

    private fun isMasterOn() = context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE).getBoolean("switched_on", false) || JarvisService.running

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val SCHEMA_VERSION = 1
        private const val DB_NAME = "jarvis_memory.db"
        private const val SETTINGS_PREFS = "jarvis"
        private const val ROUTINES_PREFS = "personal_routines"
        private const val MAX_ENTRIES = 2000
        private const val MAX_ROUTINES = 100
        private const val MAX_TOTAL_BYTES = 2L * 1024 * 1024 * 1024
        private val MODEL_DIRS = listOf("models", "kokoro", "kws", "asr")
    }
}
