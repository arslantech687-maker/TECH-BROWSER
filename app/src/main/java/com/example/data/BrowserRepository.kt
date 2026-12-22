package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BrowserRepository(
    private val dao: BrowserDao,
    private val preferences: BrowserPreferences,
) {
    val history: Flow<List<HistoryEntry>> = dao.observeHistory()
    val downloads: Flow<List<DownloadEntry>> = dao.observeDownloads()
    val settings: Flow<BrowserSettingsSnapshot> = preferences.settingsFlow

    val vault: Flow<List<VaultDisplayEntry>> = dao.observeVault().map { entries ->
        entries.map { entry ->
            VaultDisplayEntry(
                id = entry.id,
                host = entry.host,
                username = entry.username,
                password = CryptoVaultHelper.decrypt(entry.encryptedPassword),
                timestamp = entry.timestamp,
            )
        }
    }

    suspend fun recordHistory(url: String, title: String) = withContext(Dispatchers.IO) {
        if (url.isBlank() || url == "about:blank") return@withContext
        dao.insertHistory(
            HistoryEntry(
                url = url,
                title = title.ifBlank { url },
            ),
        )
    }

    suspend fun deleteHistory(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearHistory()
    }

    suspend fun recordDownload(
        fileName: String,
        url: String,
        mimeType: String = "",
        sizeBytes: Long = 0L,
        status: String = "Queued",
    ) = withContext(Dispatchers.IO) {
        dao.insertDownload(
            DownloadEntry(
                fileName = fileName.ifBlank { "download" },
                url = url,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                status = status,
            ),
        )
    }

    suspend fun deleteDownload(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteDownloadById(id)
    }

    suspend fun clearDownloads() = withContext(Dispatchers.IO) {
        dao.clearDownloads()
    }

    suspend fun saveCredential(host: String, username: String, password: String) =
        withContext(Dispatchers.IO) {
            if (host.isBlank() || password.isBlank()) return@withContext
            val cleanHost = host.trim().lowercase()
            val cleanUser = username.trim()
            dao.deleteVaultDuplicate(cleanHost, cleanUser)
            dao.insertVault(
                VaultEntry(
                    host = cleanHost,
                    username = cleanUser,
                    encryptedPassword = CryptoVaultHelper.encrypt(password),
                ),
            )
        }

    suspend fun findCredentialForHost(host: String): VaultDisplayEntry? =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim().lowercase()
            val entry = dao.findVaultByHost(cleanHost) ?: return@withContext null
            VaultDisplayEntry(
                id = entry.id,
                host = entry.host,
                username = entry.username,
                password = CryptoVaultHelper.decrypt(entry.encryptedPassword),
                timestamp = entry.timestamp,
            )
        }

    suspend fun deleteCredential(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteVaultById(id)
    }

    suspend fun clearVault() = withContext(Dispatchers.IO) {
        dao.clearVault()
    }

    suspend fun setToggle(id: String, enabled: Boolean) = preferences.setToggle(id, enabled)
    suspend fun setCustomUserAgent(ua: String) = preferences.setCustomUserAgent(ua)
    suspend fun setTextZoom(percent: Int) = preferences.setTextZoom(percent)
    suspend fun setLocationSpoof(enabled: Boolean, lat: Double, lng: Double) =
        preferences.setLocationSpoof(enabled, lat, lng)
    suspend fun setGoogleHintEmail(email: String) = preferences.setGoogleHintEmail(email)
    suspend fun setDarkUiMode(enabled: Boolean) = preferences.setDarkUiMode(enabled)
}
