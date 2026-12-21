package com.asmrhelper.data.music.kugou

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.asmrhelper.data.music.MusicSourceManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*

@AndroidEntryPoint
class KugouDailyJob : JobService() {
    @Inject lateinit var sources: MusicSourceManager
    private var task: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        task = CoroutineScope(Dispatchers.IO).launch {
            try {
                (sources.sourceForId("kugou") as? KugouMusicSource)?.account?.claimToday()
            } finally {
                if (isActive) jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        task?.cancel()
        return false
    }

    companion object {
        private const val ID = 291001
        fun schedule(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (!enabled) scheduler.cancel(ID) else {
                val job = JobInfo.Builder(ID, ComponentName(context, KugouDailyJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(6 * 60 * 60 * 1000L)
                    .setPersisted(true)
                    .build()
                scheduler.schedule(job)
            }
        }
    }
}
