package com.edu.feature.auth.domain.usecase

import com.edu.core.domain.storage.UserDataCache
import com.edu.feature.auth.domain.repository.AuthRepository
import io.mockk.coEvery
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SignOutUseCaseTest {

    private val calls = mutableListOf<String>()
    private val authRepository: AuthRepository = io.mockk.mockk {
        coEvery { signOut() } answers { calls += "tokens" }
    }

    private fun cache(name: String) = UserDataCache { calls += name }

    @Test
    fun `Should delete the tokens before clearing every cache`() = runTest {
        SignOutUseCase(authRepository, listOf(cache("room"), cache("memory")))()

        assertEquals(listOf("tokens", "room", "memory"), calls)
    }

    @Test
    fun `Should keep clearing When one cache fails`() = runTest {
        SignOutUseCase(authRepository, listOf(UserDataCache { error("disk") }, cache("memory")))()

        assertEquals(listOf("tokens", "memory"), calls)
    }
}
