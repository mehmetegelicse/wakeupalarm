package com.dailyapps.wakeupalarm

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for PureWake.
 *
 * IMPORTANT: Remember to update AndroidManifest.xml:
 * <application
 *     android:name=".AlarmApplication"
 *     ...
 * />
 */
@HiltAndroidApp
class AlarmApplication : Application()
