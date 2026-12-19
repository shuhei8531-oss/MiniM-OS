package org.minim.setup;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.util.Log;

public class InstallJob extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            try {
                BootReceiver.installAll(getApplicationContext());
            } catch (Throwable t) {
                Log.e(BootReceiver.TAG, "install failed", t);
            } finally {
                jobFinished(params, false);
            }
        }, "MiniMSetup").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true; // try again later if the system stops us
    }
}
