package com.doro.organizer.testing

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo

/** The app's launcher entries, as a launcher queries them: the activities of its MAIN/LAUNCHER intent (DEC-119 (3)). */
fun launcherEntries(context: Context): List<ActivityInfo> {
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
    // The (Intent, Int) overload, deprecated on API 33: its ResolveInfoFlags twin needs API 33, minSdk is 28 (DEC-01).
    return context.packageManager.queryIntentActivities(launcher, 0).map { it.activityInfo }
}
