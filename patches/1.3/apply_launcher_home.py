#!/usr/bin/env python3
# MiniM 1.3: Launcher tells MiniM Bar when the home screen is showing,
# so the MiniM Bar edge swipe works only on the home screen.
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/packages/apps/Launcher3/src/com/android/launcher3/Launcher.java"
s = open(p).read()
if "org.minim.bar.HOME" in s:
    print("skip (done): Launcher.java"); raise SystemExit
def rep(old, new):
    global s
    assert s.count(old) == 1, "Launcher.java: not found: " + old[:60]
    s = s.replace(old, new)
rep("""        super.onResume();
        mLauncherUiState.setIsResumedActivity(true);""",
    """        super.onResume();
        mLauncherUiState.setIsResumedActivity(true);
        minimNotifyHome(true);""")
rep("""        super.onPause();
        mLauncherUiState.setIsResumedActivity(false);""",
    """        super.onPause();
        mLauncherUiState.setIsResumedActivity(false);
        minimNotifyHome(false);""")
rep("""    protected void onResume() {""",
    """    /** MiniM: tell MiniM Bar whether the home screen is showing. */
    private void minimNotifyHome(boolean visible) {
        try {
            sendBroadcast(new Intent("org.minim.bar.HOME")
                    .setPackage("org.minim.bar")
                    .putExtra("visible", visible));
        } catch (Exception e) {
            // MiniM Bar not installed
        }
    }

    @Override
    protected void onResume() {""")
# the original onResume already had @Override above it -> remove the duplicate
s = s.replace("    @Override\n    /** MiniM: tell MiniM Bar", "    /** MiniM: tell MiniM Bar", 1)
open(p, "w").write(s)
print("patched: Launcher.java")
