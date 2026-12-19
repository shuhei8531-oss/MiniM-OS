#!/usr/bin/env python3
# MiniM OS 1.2: original app icons in Launcher3 (+ keep them out of themed-icon recoloring)
import sys, os, re
L = os.environ.get('MINIM_L') or os.path.expanduser('~/android/lineage')

def edit(path, pairs):
    s = open(path).read()
    if 'MINIM_ICON_MARK' in s:
        print('  (already patched) ' + path); return False
    for old, new in pairs:
        if s.count(old) != 1:
            sys.exit('!! anchor not found (%d) in %s:\n%s' % (s.count(old), path, old))
        s = s.replace(old, new)
    open(path, 'w').write(s)
    print('  patched ' + path)
    return True

# 1) Launcher3: load MiniM icons for known packages
p = L + '/packages/apps/Launcher3/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt'
done1 = edit(p, [
    ("import android.content.pm.PackageItemInfo\n",
     "import android.content.pm.PackageItemInfo\nimport android.content.res.Configuration\nimport android.graphics.drawable.ColorDrawable\n"),
    ("""        mSystemState.withAdditionalValues(
            (appInfo.sourceDir?.hashCode() ?: 0).toString(),
            appInfo.longVersionCode.toString(),
        )""",
     """        mSystemState.withAdditionalValues(
            (appInfo.sourceDir?.hashCode() ?: 0).toString(),
            appInfo.longVersionCode.toString(),
            minimIconTag(appInfo.packageName),
        )"""),
    ("""    ): Drawable? {
        fun Drawable.preprocess(resId: Int) =""",
     """    ): Drawable? {
        minimIcon(appInfo.packageName, density)?.let { return it }
        fun Drawable.preprocess(resId: Int) ="""),
    ("""    override fun onPluginLoaded(""",
     """    // MiniM OS: original icons. The empty monochrome layer with MINIM_ICON_MARK tells
    // BaseIconFactory not to recolor them with the themed-icon colors.
    private fun minimIcon(pkg: String?, density: Int): Drawable? {
        val name = MINIM_ICONS[pkg ?: return null] ?: return null
        return try {
            val res = mContext.resources
            val id = res.getIdentifier("minim_ic_$name", "drawable", mContext.packageName)
            if (id == 0) return null
            val d = res.getDrawableForDensity(id, density, null) as? AdaptiveIconDrawable
                ?: return null
            AdaptiveIconDrawable(d.background, d.foreground, ColorDrawable(MINIM_ICON_MARK))
        } catch (e: Exception) {
            Log.w(TAG, "MiniM icon failed for $pkg", e)
            null
        }
    }

    private fun minimIconTag(pkg: String?): String {
        if (pkg == null || !MINIM_ICONS.containsKey(pkg)) return ""
        val night = mContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return "minim1-$night"
    }

    override fun onPluginLoaded("""),
])
s = open(p).read()
if done1: s += '''
// MiniM OS: package -> icon name (res/drawable/minim_ic_<name>.xml)
private const val MINIM_ICON_MARK = 0x00C0FFEE
private val MINIM_ICONS = mapOf(
    "com.android.settings" to "settings",
    "com.android.messaging" to "messages",
    "com.google.android.apps.messaging" to "messages",
    "com.android.dialer" to "phone",
    "com.google.android.dialer" to "phone",
    "org.lineageos.aperture" to "camera",
    "com.android.camera2" to "camera",
    "com.android.deskclock" to "clock",
    "com.android.contacts" to "contacts",
    "com.google.android.contacts" to "contacts",
    "org.lineageos.glimpse" to "gallery",
    "com.android.gallery3d" to "gallery",
    "com.android.calculator2" to "calculator",
    "com.google.android.calculator" to "calculator",
    "com.android.documentsui" to "files",
    "com.google.android.documentsui" to "files",
    "org.lineageos.etar" to "calendar",
    "com.android.calendar" to "calendar",
    "org.lineageos.recorder" to "recorder",
)
'''
open(p, 'w').write(s)

# 2) iconloaderlib: skip themed (mono) bitmaps for MiniM icons
p = L + '/frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/BaseIconFactory.kt'
done2 = edit(p, [
    ("""                        if (tempIcon is AdaptiveIconDrawable)
                            themeController.createThemedBitmap(""",
     """                        if (tempIcon is AdaptiveIconDrawable && !isMiniMIcon(tempIcon))
                            themeController.createThemedBitmap("""),
])
s = open(p).read()
if done2: s += '''
// MiniM OS: icons marked with this monochrome color keep their own colors.
private const val MINIM_ICON_MARK = 0x00C0FFEE

private fun isMiniMIcon(d: AdaptiveIconDrawable): Boolean =
    (d.monochrome as? ColorDrawable)?.color == MINIM_ICON_MARK
'''
open(p, 'w').write(s)
print('OK')
