/*
 * MiniM OS: installs the bundled apps (YouTube, Photos, Gboard, Chrome, Gemini)
 * once, as normal user apps, so they keep Google's signatures and can be
 * updated from the Play Store.
 *
 * The APK files live in /product/etc/minim-apps/<package>/*.apkx
 * (renamed so the release signing tools leave them alone).
 */
package org.minim.setup;

import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

public class BootReceiver extends BroadcastReceiver {
    static final String TAG = "MiniMSetup";
    static final String DIR = "/product/etc/minim-apps";
    static final String PREFS = "minim_setup";

    static final int JOB_ID = 4201;

    @Override
    public void onReceive(Context context, Intent intent) {
        // Copying ~600 MB takes a while, so do it in a job instead of the receiver.
        JobScheduler js = context.getSystemService(JobScheduler.class);
        if (js == null) return;
        JobInfo job = new JobInfo.Builder(JOB_ID, new ComponentName(context, InstallJob.class))
                .setOverrideDeadline(0)
                .build();
        js.schedule(job);
    }

    static void installAll(Context context) {
        File root = new File(DIR);
        File[] pkgs = root.listFiles(File::isDirectory);
        if (pkgs == null) {
            Log.i(TAG, "no bundled apps in " + DIR);
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Arrays.sort(pkgs);
        for (File dir : pkgs) {
            String pkg = dir.getName();
            if (prefs.getBoolean("done_" + pkg, false)) continue;
            if (isInstalled(context, pkg)) {
                prefs.edit().putBoolean("done_" + pkg, true).apply();
                continue;
            }
            try {
                installOne(context, pkg, dir);
                // Marked done when the install succeeds (ResultReceiver) or here
                // after one attempt, so a broken file does not loop forever.
                prefs.edit().putBoolean("done_" + pkg, true).apply();
            } catch (Exception e) {
                Log.e(TAG, "could not install " + pkg, e);
            }
        }
    }

    static boolean isInstalled(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static void installOne(Context context, String pkg, File dir) throws Exception {
        File[] apks = dir.listFiles((d, name) -> name.endsWith(".apkx"));
        if (apks == null || apks.length == 0) return;
        Arrays.sort(apks);

        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(pkg);
        long total = 0;
        for (File f : apks) total += f.length();
        params.setSize(total);

        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            byte[] buf = new byte[1 << 16];
            for (File f : apks) {
                String name = f.getName().replace(".apkx", ".apk");
                try (InputStream in = new FileInputStream(f);
                     OutputStream out = session.openWrite(name, 0, f.length())) {
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    session.fsync(out);
                }
            }
            Intent result = new Intent(context, ResultReceiver.class);
            result.putExtra("pkg", pkg);
            PendingIntent pi = PendingIntent.getBroadcast(context, id, result,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            session.commit(pi.getIntentSender());
            Log.i(TAG, "committed " + pkg + " (" + apks.length + " files)");
        }
    }
}
