package app.soundprofiles;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;

/**
 * Redraws the widget when the profile is changed elsewhere (volume keys, quick settings).
 * Android does not deliver RINGER_MODE_CHANGED to apps that aren't running, so this has
 * the system watch the underlying settings instead of keeping a service alive.
 */
public class RingerWatchJob extends JobService {

    private static final int JOB_ID = 1;

    static void schedule(Context context) {
        JobInfo job = new JobInfo.Builder(JOB_ID, new ComponentName(context, RingerWatchJob.class))
                .addTriggerContentUri(new JobInfo.TriggerContentUri(
                        Settings.Global.getUriFor(Settings.Global.MODE_RINGER), 0))
                .addTriggerContentUri(new JobInfo.TriggerContentUri(
                        Settings.Global.getUriFor("zen_mode"), 0)) // Do Not Disturb
                .setTriggerContentUpdateDelay(200)
                .setTriggerContentMaxDelay(1000)
                .build();
        context.getSystemService(JobScheduler.class).schedule(job);
    }

    static void cancel(Context context) {
        context.getSystemService(JobScheduler.class).cancel(JOB_ID);
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        ProfileWidget.updateAll(this);
        schedule(this); // content triggers fire once, so re-arm
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
