package com.edu.feature.payments.data.repository

import com.edu.feature.payments.domain.model.SimulatedOutcome
import com.edu.feature.payments.domain.repository.PaymentSimulator

/** Bound whenever the real payments API is in use: there is nothing to simulate. */
class NoPaymentSimulator : PaymentSimulator {
    override val isAvailable: Boolean = false
    override fun simulate(outcome: SimulatedOutcome?) = Unit
}
