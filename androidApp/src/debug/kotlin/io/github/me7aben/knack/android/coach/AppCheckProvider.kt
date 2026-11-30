package io.github.me7aben.knack.android.coach

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds use the App Check debug provider: it prints a debug secret to Logcat, which has to be
 * added in the Firebase console (App Check > Manage debug tokens) before cloud calls are accepted.
 */
internal fun installAppCheck() {
    Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
