package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history")
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val status: String = "Queued",
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "vault")
data class VaultEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val host: String,
    val username: String,
    val encryptedPassword: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class VaultDisplayEntry(
    val id: Long,
    val host: String,
    val username: String,
    val password: String,
    val timestamp: Long,
)
