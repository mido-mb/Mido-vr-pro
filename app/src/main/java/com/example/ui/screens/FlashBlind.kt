package com.example.ui.screens

/**
 * Flash-blind timing for the PvP flashbang.
 *
 * The opponent's screen is fully white at first, then recovers gradually.
 * The effect lasts exactly [FLASH_BLIND_DURATION_MS]: the overlay alpha is
 * still above zero just before that point and is zero at/after it. Alpha is
 * derived from elapsed wall-clock time (not a per-tick decrement), so the
 * duration does not drift with frame/tick rate.
 */
const val FLASH_BLIND_DURATION_MS = 3_000L

/** How long the screen stays fully white before recovery begins. */
const val FLASH_BLIND_FULL_WHITE_MS = 750L

/** White-overlay alpha (1f = full white-out, 0f = recovered) after [elapsedMs]. */
fun flashBlindAlpha(elapsedMs: Long): Float {
    if (elapsedMs <= FLASH_BLIND_FULL_WHITE_MS) return 1f
    if (elapsedMs >= FLASH_BLIND_DURATION_MS) return 0f
    val recoveryProgress =
        (elapsedMs - FLASH_BLIND_FULL_WHITE_MS).toFloat() /
            (FLASH_BLIND_DURATION_MS - FLASH_BLIND_FULL_WHITE_MS).toFloat()
    val remaining = 1f - recoveryProgress
    // Smoothstep-shaped recovery: gentle at first, then clearing to zero.
    return remaining * remaining * (3f - 2f * remaining)
}
