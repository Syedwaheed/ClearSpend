package com.edu.core.presentation.ui.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** The ClearSpend wallet, display-ready. */
@Parcelize
data class WalletUi(
    val walletId: String,
    val formattedAvailable: String,
    val formattedCurrent: String,
) : Parcelable
