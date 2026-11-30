package io.github.me7aben.knack.ui.live

import androidx.compose.runtime.Immutable

/** A procedure the teacher can start in the live class. */
@Immutable
data class ClassKit(
    val procedureId: String,
    val title: String,
)
