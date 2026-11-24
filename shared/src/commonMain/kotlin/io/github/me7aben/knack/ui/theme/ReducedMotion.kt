package io.github.me7aben.knack.ui.theme

import androidx.compose.runtime.Composable

/** True when the person asked the system for less motion: panels then fade instead of sliding. */
@Composable
expect fun prefersReducedMotion(): Boolean
