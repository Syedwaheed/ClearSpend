package com.edu.clearspend

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edu.clearspend.deeplink.PendingAuthRedirect
import com.edu.feature.auth.domain.usecase.ShouldRelockUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LockState { UNLOCKED, CHECKING, LOCK_REQUIRED }

/**
 * Holds an OAuth redirect between MainActivity receiving the deep link and the
 * Connecting screen taking it. Backed by SavedStateHandle so it survives
 * process death (CLAUDE.md §4 Rule 2). Not a screen, so not MVI.
 *
 * It also decides when the app must be locked again after a spell in the
 * background (biometric login).
 */
class MainViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val shouldRelock: ShouldRelockUseCase,
) : ViewModel() {

    private val _lockState = MutableStateFlow(LockState.UNLOCKED)
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    val pendingRedirect: StateFlow<PendingAuthRedirect?> =
        savedStateHandle.getStateFlow(KEY_PENDING_REDIRECT, null)

    fun onRedirectReceived(redirect: PendingAuthRedirect) {
        savedStateHandle[KEY_PENDING_REDIRECT] = redirect
    }

    fun onRedirectConsumed() {
        savedStateHandle[KEY_PENDING_REDIRECT] = null
    }

    fun onBackgrounded(elapsedMillis: Long) {
        savedStateHandle[KEY_BACKGROUNDED_AT] = elapsedMillis
    }

    fun onForegrounded(elapsedMillis: Long) {
        val backgroundedAt = savedStateHandle.remove<Long>(KEY_BACKGROUNDED_AT) ?: return
        if (!shouldRelock.isTimedOut(backgroundedAt, elapsedMillis)) return
        // Content stays covered until we know whether biometric login is on.
        _lockState.value = LockState.CHECKING
        viewModelScope.launch {
            _lockState.value =
                if (shouldRelock(backgroundedAt, elapsedMillis)) LockState.LOCK_REQUIRED else LockState.UNLOCKED
        }
    }

    /** The lock screen is on top (or there was nothing to lock). */
    fun onLockHandled() {
        _lockState.value = LockState.UNLOCKED
    }

    private companion object {
        const val KEY_BACKGROUNDED_AT = "backgrounded_at"
        const val KEY_PENDING_REDIRECT = "pending_auth_redirect"
    }
}
