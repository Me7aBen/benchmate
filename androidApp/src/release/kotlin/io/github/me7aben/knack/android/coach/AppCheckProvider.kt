package io.github.me7aben.knack.android.coach

/**
 * Release builds install no App Check provider yet, so Firebase refuses their cloud calls. The coach
 * still writes hints with Gemini Nano on supported phones, and every other phone keeps the
 * rule-based text.
 */
internal fun installAppCheck() = Unit
