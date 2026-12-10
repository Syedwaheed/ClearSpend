package com.edu.clearspend.settings.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ProfileUi(
    val initial: String,
    val name: String?,
    val email: String?,
    /** "Jan 2025". */
    val memberSince: String?,
    val connectedBankCount: Int?,
    val offlineSyncTime: String?,
) : Parcelable

@Parcelize
data class ThresholdUi(
    /** Plain decimal, sent back when picked. */
    val value: String,
    val label: String,
) : Parcelable
