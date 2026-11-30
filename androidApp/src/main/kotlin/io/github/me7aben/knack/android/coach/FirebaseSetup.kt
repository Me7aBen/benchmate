package io.github.me7aben.knack.android.coach

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import io.github.me7aben.knack.android.BuildConfig

/**
 * Starts Firebase from the build settings (environment or the untracked local.properties), with no
 * google-services.json. Returns false when the build has no Firebase settings: the app then runs
 * without a coach, exactly as before.
 */
object FirebaseSetup {
    fun start(context: Context): Boolean {
        if (BuildConfig.FIREBASE_APP_ID.isBlank()) return false
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options =
                FirebaseOptions
                    .Builder()
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .build()
            FirebaseApp.initializeApp(context, options)
        }
        installAppCheck()
        return true
    }
}
