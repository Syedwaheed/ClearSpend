package com.edu.core.domain.model

import java.time.Instant
import java.time.LocalDate

/** What the Profile header and the "Accounts" section of screen 23 show. */
data class Profile(
    val fullName: String?,
    val email: String?,
    /** Distinct `provider.display_name`; null when the accounts could not be loaded. */
    val connectedBanks: List<String>?,
    val memberSince: LocalDate?,
    val offlineSince: Instant?,
)
