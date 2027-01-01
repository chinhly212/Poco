package com.contentautomation

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.contentautomation.data.db.AppDatabase
import com.contentautomation.data.db.entity.VideoStatus
import com.contentautomation.data.prefs.AppPreferences
import com.contentautomation.work.PipelineWorker
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ContentAutomationApp : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMaxSchedulerLimit(20)
            .setExecutor(Executors.newFixedThreadPool(6))
            .build()


    private val applicationScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val mediaEnginesReady = CompletableDeferred<Boolean>()

    val database: AppDatabase by lazy {
        AppDatabase.get(applicationContext)
    }

    val prefs: AppPreferences by lazy {
        AppPreferences(applicationContext)
    }

    companion object {
        @Volatile
        var isEngineInitialized: Boolean = false
            private set

        @Volatile
        var engineInitializationError: String? = null
            private set
    }

    override fun onCreate() {
        super.onCreate()

        // WorkManager's AndroidX Startup initializer is removed in AndroidManifest.
        // Initialize it explicitly before any recovery task calls WorkManager.getInstance().
        WorkManager.initialize(this, workManagerConfiguration)

        initializeAppComponents()
        reconcileInterruptedDouyinDownloads()
        reconcileInterruptedPipelineJobs()
        initMediaEngines()
    }

    suspend fun awaitMediaEngines(timeoutMillis: Long = 60_000L): Boolean {
        return withTimeoutOrNull(timeoutMillis) {
            mediaEnginesReady.await()
        } ?: false
    }

    private fun initializeAppComponents() {
        try {
            database
            prefs
            Log.d("MuChiApp", "App components initialized")
        } catch (e: Exception) {
            Log.e("MuChiApp", "App initialization error", e)
        }
    }

    /**
     * WorkManager persists work across ordinary process death. Reconcile only rows
     * still marked DOWNLOADING that no longer have an active persisted download
     * request, so a live queued/running worker is never reset underneath itself.
     */
    private fun reconcileInterruptedDouyinDownloads() {
        applicationScope.launch(Dispatchers.IO) {
            try {
                val workInfos: List<WorkInfo> = WorkManager.getInstance(applicationContext)
                    .getWorkInfosByTag("muchi-douyin-archive-download")
                    .get(10, TimeUnit.SECONDS)

                val activeExternalVideoIds = workInfos
                    .asSequence()
                    .filter { info: WorkInfo ->
                        info.state == WorkInfo.State.ENQUEUED ||
                            info.state == WorkInfo.State.BLOCKED ||
                            info.state == WorkInfo.State.RUNNING
                    }
                    .flatMap { info: WorkInfo -> info.tags.asSequence() }
                    .filter { tag: String -> tag.startsWith("muchi-douyin-video:") }
                    .map { tag: String -> tag.removePrefix("muchi-douyin-video:") }
                    .toSet()

                val interrupted = database.sourceVideoDao()
                    .findByStatuses(listOf(VideoStatus.DOWNLOADING.name))
                interrupted.forEach { video ->
                    if (video.externalVideoId !in activeExternalVideoIds) {
                        database.sourceVideoDao().updateStatus(
                            video.id,
                            VideoStatus.RETRY_PENDING.name
                        )
                        Log.w(
                            "MuChiRecovery",
                            "Reset interrupted Douyin download ${video.id} to RETRY_PENDING"
                        )
                    }
                }
            } catch (error: Exception) {
                // A failed WorkManager query must not cause database rows to be
                // reset blindly; the next app launch can safely retry reconciliation.
                Log.e("MuChiRecovery", "Could not reconcile interrupted downloads", error)
            }
        }
    }

    /**
     * Restore pending or interrupted pipeline jobs from the Room database.
     * PipelineWorker checks each unique WorkManager chain before re-enqueueing.
     */
    private fun reconcileInterruptedPipelineJobs() {
        applicationScope.launch(Dispatchers.IO) {
            try {
                PipelineWorker.reconcilePending(applicationContext)
            } catch (error: Exception) {
                Log.e("MuChiRecovery", "Could not reconcile pipeline jobs", error)
            }
        }
    }

    private fun initMediaEngines() {
        applicationScope.launch(Dispatchers.IO) {
            try {
                // Keep the cached executable so a downloaded yt-dlp update is not
                // overwritten by the older binary bundled inside the APK on next launch.
                YoutubeDL.getInstance().init(applicationContext)
                FFmpeg.getInstance().init(applicationContext)

                // Mark the local engines ready immediately after initialization.
                // A network update of yt-dlp must never hold the on-device download
                // queue in its waiting state; downloads use the bundled/cached binary.
                isEngineInitialized = true
                engineInitializationError = null
                mediaEnginesReady.complete(true)
                Log.d("MuChiEngine", "YoutubeDL and FFmpeg initialized; local downloads are ready")
            } catch (e: Exception) {
                isEngineInitialized = false
                engineInitializationError = e.message
                if (!mediaEnginesReady.isCompleted) {
                    mediaEnginesReady.complete(false)
                }
                Log.e("MuChiEngine", "Media engine initialization failed", e)
            }
        }
    }
}
