package com.rule34swift.android.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.rule34swift.android.UpdateInstallReceiver
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object UpdateConfig {
    /** "owner/repository" on GitHub. After renaming the repository, update it here as well. */
    const val REPOSITORY = "Madritsu/Rule34Swift"
}

data class AppUpdate(
    val version: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String,
    val apkName: String,
    val size: Long,
    /** SHA-256 reported by GitHub for the asset (optional). */
    val sha256: String?
)

enum class UpdateFailure { Network, NoRelease, NoAsset, Checksum, Install }

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val update: AppUpdate) : UpdateState
    data class Downloading(val update: AppUpdate, val progress: Float) : UpdateState
    /** The APK is handed over to the system installer; the user confirms there. */
    data class Installing(val update: AppUpdate) : UpdateState
    data class Failed(val failure: UpdateFailure, val detail: String?) : UpdateState
}

private class UpdateException(val failure: UpdateFailure, val detail: String? = null) : Exception(detail)

@Serializable
private data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url") val url: String,
    val size: Long = 0,
    val digest: String? = null
)

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String,
    val assets: List<GitHubAsset> = emptyList()
)

/**
 * Checks GitHub Releases for a newer APK, downloads it and hands it to the system installer.
 * Android never allows a regular app to install silently: the user confirms one system dialog.
 */
object UpdateManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private var job: Job? = null
    private var lastAvailable: AppUpdate? = null

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _promptVisible = MutableStateFlow(false)
    val promptVisible: StateFlow<Boolean> = _promptVisible.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("update_prefs", Context.MODE_PRIVATE)

    fun autoCheckEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO, true)

    fun setAutoCheck(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO, enabled).apply()
    }

    val isBusy: Boolean
        get() = when (_state.value) {
            is UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> true
            else -> false
        }

    @Suppress("DEPRECATION")
    fun currentVersion(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "0"

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    // ───────────────────────── Checking ─────────────────────────

    /** Quiet check at launch, at most once per 12 hours. */
    fun checkOnLaunch(context: Context) {
        if (!autoCheckEnabled(context)) return
        val last = prefs(context).getLong(KEY_LAST_CHECK, 0L)
        if (System.currentTimeMillis() - last < 12 * 3600_000L) return
        check(context, manual = false)
    }

    fun check(context: Context, manual: Boolean) {
        val app = context.applicationContext
        if (isBusy) {
            if (manual) _promptVisible.value = true
            return
        }
        if (manual) _promptVisible.value = true
        _state.value = UpdateState.Checking
        job = scope.launch {
            try {
                val release = fetchLatestRelease()
                prefs(app).edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                if (!isNewer(release.tagName, currentVersion(app))) {
                    _state.value = UpdateState.UpToDate
                    return@launch
                }
                val asset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?: throw UpdateException(UpdateFailure.NoAsset)
                val version = release.tagName.trim().removePrefix("v").removePrefix("V")
                val update = AppUpdate(
                    version = version,
                    notes = release.body.orEmpty().trim(),
                    pageUrl = release.htmlUrl,
                    apkUrl = asset.url,
                    apkName = asset.name,
                    size = asset.size,
                    sha256 = asset.digest?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")
                )
                lastAvailable = update
                _state.value = UpdateState.Available(update)
                // Automatic checks do not nag about a version the user chose to skip.
                if (!manual && prefs(app).getString(KEY_SKIPPED, null) != version) _promptVisible.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateException) {
                fail(manual, e.failure, e.detail)
            } catch (e: Exception) {
                fail(manual, UpdateFailure.Network, e.localizedMessage)
            }
        }
    }

    private fun fail(manual: Boolean, failure: UpdateFailure, detail: String?) {
        // A failed automatic check stays silent.
        _state.value = if (manual) UpdateState.Failed(failure, detail) else UpdateState.Idle
    }

    private fun fetchLatestRelease(): GitHubRelease {
        val connection = URL("https://api.github.com/repos/${UpdateConfig.REPOSITORY}/releases/latest").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 20_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Alcyone-Updater")
            val code = connection.responseCode
            if (code == 404) throw UpdateException(UpdateFailure.NoRelease)
            if (code !in 200..299) throw UpdateException(UpdateFailure.Network, "HTTP $code")
            return json.decodeFromString(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    // ───────────────────────── Actions ─────────────────────────

    fun skip(context: Context, update: AppUpdate) {
        prefs(context).edit().putString(KEY_SKIPPED, update.version).apply()
        _promptVisible.value = false
    }

    fun dismiss() {
        _promptVisible.value = false
        if (!isBusy && _state.value !is UpdateState.Available) _state.value = UpdateState.Idle
    }

    /** Downloads the APK, verifies it and passes it to the system package installer. */
    fun downloadAndInstall(context: Context, update: AppUpdate) {
        val app = context.applicationContext
        if (job?.isActive == true) return
        _state.value = UpdateState.Downloading(update, 0f)
        job = scope.launch {
            try {
                val file = download(app, update)
                _state.value = UpdateState.Installing(update)
                install(app, file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateException) {
                _state.value = UpdateState.Failed(e.failure, e.detail)
            } catch (e: Exception) {
                _state.value = UpdateState.Failed(UpdateFailure.Network, e.localizedMessage)
            }
        }
    }

    private fun CoroutineScope.download(context: Context, update: AppUpdate): File {
        val folder = File(context.cacheDir, "updates").apply { deleteRecursively(); mkdirs() }
        val file = File(folder, update.apkName)
        val connection = URL(update.apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 20_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "Alcyone-Updater")
            val code = connection.responseCode
            if (code !in 200..299) throw UpdateException(UpdateFailure.Network, "HTTP $code")
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: update.size
            val digest = MessageDigest.getInstance("SHA-256")
            var done = 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        ensureActive()
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            val percent = (done * 100 / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                _state.value = UpdateState.Downloading(update, percent / 100f)
                            }
                        }
                    }
                }
            }
            update.sha256?.let { expected ->
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(expected, ignoreCase = true)) {
                    file.delete()
                    throw UpdateException(UpdateFailure.Checksum)
                }
            }
            return file
        } finally {
            connection.disconnect()
        }
    }

    private fun install(context: Context, file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            file.inputStream().use { input ->
                session.openWrite("alcyone-update.apk", 0, file.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val intent = Intent(context, UpdateInstallReceiver::class.java)
            // The system adds extras to this intent, so on Android 12+ it must be mutable.
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val pending = PendingIntent.getBroadcast(context, sessionId, intent, flags)
            session.commit(pending.intentSender)
        }
    }

    /** Result of the system installer, delivered by [UpdateInstallReceiver]. */
    fun onInstallResult(abortedByUser: Boolean, message: String?) {
        if (abortedByUser) {
            _state.value = lastAvailable?.let { UpdateState.Available(it) } ?: UpdateState.Idle
        } else {
            _state.value = UpdateState.Failed(UpdateFailure.Install, message)
        }
    }

    // ───────────────────────── Versions ─────────────────────────

    private fun components(raw: String): List<Int> {
        val text = raw.trim().removePrefix("v").removePrefix("V")
        val core = text.split('-', '+', ' ').firstOrNull().orEmpty()
        return core.split('.').map { it.toIntOrNull() ?: 0 }
    }

    internal fun isNewer(candidate: String, current: String): Boolean {
        val a = components(candidate)
        val b = components(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private const val KEY_AUTO = "auto_check"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_SKIPPED = "skipped_version"
}
