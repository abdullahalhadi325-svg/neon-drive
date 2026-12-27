package com.hadi.usagetracker;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

import java.util.concurrent.TimeUnit;

/** Daily export of usage-tracker.json so Muse can read exact totals via Termux. */
public class ExportJobService extends JobService {

    private static final int JOB_ID = 1001;

    public static void schedule(Context ctx) {
        JobScheduler scheduler =
                (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (scheduler == null) return;
        JobInfo job = new JobInfo.Builder(
                JOB_ID, new ComponentName(ctx, ExportJobService.class))
                .setPeriodic(TimeUnit.DAYS.toMillis(1))
                .setPersisted(true)
                .build();
        scheduler.schedule(job);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            UsageData.exportJson(getApplicationContext());
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
