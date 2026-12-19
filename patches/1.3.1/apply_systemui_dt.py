#!/usr/bin/env python3
# MiniM 1.3.1: double-tap the status bar near the front camera -> open MiniM Bar
# (instead of "double-tap to sleep"). Elsewhere the status bar still sleeps as before.
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/frameworks/base/packages/SystemUI/src/com/android/systemui/shade/QQSGestureListener.kt"
s = open(p).read()
if "org.minim.bar.TOGGLE" in s:
    print("skip (done): QQSGestureListener.kt"); raise SystemExit
old = """    override fun onDoubleTapEvent(e: MotionEvent): Boolean {
"""
new = """    /** MiniM: is this tap around the front camera hole? */
    private fun minimNearCamera(e: MotionEvent): Boolean {
        val d = context.resources.displayMetrics.density
        val pad = 28 * d
        val r = try { context.display?.cutout?.boundingRects?.firstOrNull() } catch (t: Throwable) { null }
        val left = r?.left?.toFloat() ?: (context.resources.displayMetrics.widthPixels / 2f - 24 * d)
        val right = r?.right?.toFloat() ?: (context.resources.displayMetrics.widthPixels / 2f + 24 * d)
        return e.rawX in (left - pad)..(right + pad) && e.getY() < quickQsOffsetHeight
    }

    override fun onDoubleTapEvent(e: MotionEvent): Boolean {
        // MiniM: double-tap around the camera opens MiniM Bar (not on the lock screen)
        if (
            e.actionMasked == MotionEvent.ACTION_UP &&
                !statusBarStateController.isDozing &&
                statusBarStateController.getState() != StatusBarState.KEYGUARD &&
                minimNearCamera(e) &&
                !falsingManager.isFalseDoubleTap
        ) {
            try {
                context.sendBroadcast(android.content.Intent("org.minim.bar.TOGGLE")
                        .setPackage("org.minim.bar"))
            } catch (t: Throwable) {
            }
            return true
        }
"""
assert s.count(old) == 1, "onDoubleTapEvent not found"
s = s.replace(old, new)
open(p, "w").write(s)
print("patched: QQSGestureListener.kt")

# --- the collapsed status bar's own double-tap-to-sleep (NotificationPanelViewController) ---
p2 = f"{L}/frameworks/base/packages/SystemUI/src/com/android/systemui/shade/NotificationPanelViewController.java"
s = open(p2).read()
if "org.minim.bar.TOGGLE" in s:
    print("skip (done): NotificationPanelViewController.java")
else:
    old = """            public boolean onDoubleTap(MotionEvent e) {
                if (mPowerManager != null) {
                    mPowerManager.goToSleep(e.getEventTime());
                }
                return true;
            }"""
    new = """            public boolean onDoubleTap(MotionEvent e) {
                // MiniM: around the front camera -> MiniM Bar (never on the lock screen)
                if (mBarState != StatusBarState.KEYGUARD && minimNearCamera(e)) {
                    try {
                        mView.getContext().sendBroadcast(
                                new android.content.Intent("org.minim.bar.TOGGLE")
                                        .setPackage("org.minim.bar"));
                    } catch (Throwable t) {
                    }
                    return true;
                }
                if (mDoubleTapToSleepEnabled && mPowerManager != null) {
                    mPowerManager.goToSleep(e.getEventTime());
                }
                return true;
            }"""
    assert s.count(old) == 1, "NPVC onDoubleTap not found"
    s = s.replace(old, new)
    old2 = """            if (mDoubleTapToSleepEnabled && !mPulsing && !mDozing) {
                mDoubleTapGesture.onTouchEvent(event);
            }"""
    new2 = """            // MiniM: always listen (the camera double-tap works even if double-tap-to-sleep is off)
            if (!mPulsing && !mDozing) {
                mDoubleTapGesture.onTouchEvent(event);
            }"""
    assert s.count(old2) == 1, "NPVC gate not found"
    s = s.replace(old2, new2)
    anchor = "    private int mBarState;\n"
    assert s.count(anchor) == 1
    s = s.replace(anchor, anchor + """
    /** MiniM: is this tap in the status bar around the front camera hole? */
    private boolean minimNearCamera(MotionEvent e) {
        android.content.Context c = mView.getContext();
        float d = c.getResources().getDisplayMetrics().density;
        float pad = 28 * d;
        float left, right;
        android.view.DisplayCutout cut = null;
        try { cut = c.getDisplay().getCutout(); } catch (Throwable t) { }
        if (cut != null && !cut.getBoundingRects().isEmpty()) {
            left = cut.getBoundingRects().get(0).left;
            right = cut.getBoundingRects().get(0).right;
        } else {
            float cx = c.getResources().getDisplayMetrics().widthPixels / 2f;
            left = cx - 24 * d;
            right = cx + 24 * d;
        }
        return e.getRawX() >= left - pad && e.getRawX() <= right + pad
                && e.getRawY() <= SystemBarUtils.getStatusBarHeight(c) + 12 * d;
    }
""", 1)
    open(p2, "w").write(s)
    print("patched: NotificationPanelViewController.java")
