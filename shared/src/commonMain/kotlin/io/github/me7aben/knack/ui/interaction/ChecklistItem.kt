package io.github.me7aben.knack.ui.interaction

import androidx.compose.runtime.Immutable

/** One thing to verify in the real world before going on. */
@Immutable
data class ChecklistItem(
    val id: String,
    val label: String,
)
