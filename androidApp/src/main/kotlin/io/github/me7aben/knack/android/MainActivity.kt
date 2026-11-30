package io.github.me7aben.knack.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import io.github.me7aben.knack.android.coach.FirebaseHintCoach
import io.github.me7aben.knack.android.coach.FirebaseProcedureAuthor
import io.github.me7aben.knack.android.coach.FirebaseSetup
import io.github.me7aben.knack.android.xr.SpatialApp
import io.github.me7aben.knack.authoring.LocalProcedureAuthor
import io.github.me7aben.knack.authoring.LocalShortWriter
import io.github.me7aben.knack.coach.HintCoach
import io.github.me7aben.knack.coach.LocalHintCoach
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val firebase = FirebaseSetup.start(this)
        val hybrid =
            if (firebase) {
                FirebaseHintCoach(BuildConfig.CLOUD_MODEL).also {
                    lifecycleScope.launch { it.prepare() }
                }
            } else {
                null
            }
        val coach: HintCoach = hybrid ?: HintCoach.None
        val author = if (firebase) FirebaseProcedureAuthor(BuildConfig.AUTHORING_MODEL) else null
        setContent {
            CompositionLocalProvider(
                LocalHintCoach provides coach,
                LocalProcedureAuthor provides author,
                LocalShortWriter provides hybrid,
            ) {
                SpatialApp(activity = this)
            }
        }
    }
}
