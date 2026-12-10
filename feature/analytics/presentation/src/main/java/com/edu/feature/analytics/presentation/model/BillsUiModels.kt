package com.edu.feature.analytics.presentation.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

enum class BillsTabUi { DIRECT_DEBITS, STANDING_ORDERS }

enum class BillStatusUi { ACTIVE, INACTIVE, FAILURE_PENDING }

@Parcelize
data class BillRowUi(
    val id: String,
    val name: String,
    val initial: String,
    val colorArgb: Int,
    /** "Monthly · Next 10 Jun". */
    val schedule: String,
    /** A standing order's reference, when it has one. */
    val reference: String?,
    val formattedAmount: String,
    /** Direct debits only: standing orders carry no status. */
    val status: BillStatusUi?,
) : Parcelable

@Parcelize
data class BillsTabContentUi(
    val formattedMonthlyTotal: String,
    /** Set when some payments could not be counted in the total. */
    val totalNote: String?,
    val rows: List<BillRowUi>,
) : Parcelable

@Parcelize
data class BillsContentUi(
    /** Null = this list could not be loaded. */
    val directDebits: BillsTabContentUi?,
    val standingOrders: BillsTabContentUi?,
    val isIncomplete: Boolean,
    val offlineSyncTime: String?,
) : Parcelable
