package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserDao {
    // History
    @Query("SELECT * FROM history ORDER BY timestamp DESC LIMIT 200")
    fun observeHistory(): Flow<List<HistoryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: HistoryEntry)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    // Downloads
    @Query("SELECT * FROM downloads ORDER BY timestamp DESC LIMIT 200")
    fun observeDownloads(): Flow<List<DownloadEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(entry: DownloadEntry)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownloadById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearDownloads()

    // Vault
    @Query("SELECT * FROM vault ORDER BY timestamp DESC")
    fun observeVault(): Flow<List<VaultEntry>>

    @Query("SELECT * FROM vault WHERE host = :host ORDER BY timestamp DESC LIMIT 1")
    suspend fun findVaultByHost(host: String): VaultEntry?

    @Query("DELETE FROM vault WHERE host = :host AND username = :username")
    suspend fun deleteVaultDuplicate(host: String, username: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVault(entry: VaultEntry)

    @Query("DELETE FROM vault WHERE id = :id")
    suspend fun deleteVaultById(id: Long)

    @Query("DELETE FROM vault")
    suspend fun clearVault()
}
