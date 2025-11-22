package com.example.mobapp.data

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.PrintWriter

class BackupManager(private val context: Context) {

    fun getExternalBackupFile(fileName: String): File {
        return File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            fileName
        )
    }

    fun getInternalBackupFile(fileName: String): File {
        return File(context.filesDir, "backup_$fileName")
    }

    suspend fun createBackup(characters: List<com.example.mobapp.models.Character>, fileName: String) {
        val file = getExternalBackupFile(fileName)
        file.parentFile?.mkdirs()
        PrintWriter(file).use { out ->
            characters.forEach { char ->
                out.println("${char.id}|${char.name}|${char.status}|${char.species}|${char.location.name}|${char.image}")
            }
        }
    }

    fun fileExists(fileName: String): Boolean {
        return getExternalBackupFile(fileName).exists()
    }

    fun deleteExternalBackup(fileName: String): Boolean {
        return getExternalBackupFile(fileName).delete()
    }

    fun saveToInternal(fileName: String): Boolean {
        val external = getExternalBackupFile(fileName)
        val internal = getInternalBackupFile(fileName)
        return external.copyTo(internal, overwrite = true) != null
    }

    fun restoreFromInternal(fileName: String): Boolean {
        val internal = getInternalBackupFile(fileName)
        val external = getExternalBackupFile(fileName)
        return internal.copyTo(external, overwrite = true) != null
    }

    fun internalBackupExists(fileName: String): Boolean {
        return getInternalBackupFile(fileName).exists()
    }

    fun clearInternalStorage() {
        val internalDir = File(context.filesDir, "")
        if (internalDir.exists() && internalDir.isDirectory) {
            internalDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("backup_") && file.name.endsWith(".txt")) {
                    file.delete()
                }
            }
        }
    }
}