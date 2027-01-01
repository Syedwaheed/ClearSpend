package com.edu.feature.wallet.data.di

import com.edu.core.network.backend.BACKEND_HTTP_CLIENT
import com.edu.core.network.backend.backendNetworkModule
import com.edu.feature.wallet.data.fake.FakeWalletRepository
import com.edu.feature.wallet.data.mapper.WalletMapper
import com.edu.feature.wallet.data.remote.BackendWalletApi
import org.koin.dsl.module

/** Wallet plumbing. :app binds `WalletRepository` to the real or the fake implementation. */
val walletDataModule = module {
    includes(backendNetworkModule)

    single { BackendWalletApi(client = get(BACKEND_HTTP_CLIENT), config = get()) }
    single { WalletMapper() }
    single { FakeWalletRepository() }
}
