package com.doro.organizer

import com.doro.organizer.model.AppTheme

/**
 * Whether the launch splash stays up (architecture.md § MainActivity startup order, DEC-117 (4)): until the window
 * policy is applied, the gate has left `Starting` and, once the [stored] theme is known, the last applied composition
 * used it ([composed]). So the first frame drawn after the splash is in the stored theme. Unread settings ([stored]
 * null) never hold it: E1 awaits them before the gate leaves `Starting`, and the splash must not wait on DataStore
 * otherwise (testing.md L-22).
 */
fun splashHeld(policyApplied: Boolean, starting: Boolean, stored: AppTheme?, composed: AppTheme?): Boolean =
    !policyApplied || starting || (stored != null && stored != composed)
