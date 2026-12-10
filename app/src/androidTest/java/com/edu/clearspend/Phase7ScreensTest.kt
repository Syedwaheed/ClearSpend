package com.edu.clearspend

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.edu.clearspend.notifications.NotificationsAction
import com.edu.clearspend.notifications.NotificationsContent
import com.edu.clearspend.notifications.NotificationsTestTags
import com.edu.clearspend.notifications.NotificationsUiState
import com.edu.clearspend.notifications.model.NotificationGroupUi
import com.edu.clearspend.notifications.model.NotificationTone
import com.edu.clearspend.notifications.model.NotificationUi
import com.edu.clearspend.settings.SettingsAction
import com.edu.clearspend.settings.SettingsContent
import com.edu.clearspend.settings.SettingsDialog
import com.edu.clearspend.settings.SettingsUiState
import com.edu.clearspend.settings.model.ProfileUi
import com.edu.core.domain.model.NotificationPeriod
import com.edu.core.presentation.designsystem.ClearSpendTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Phase7ScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val profile = ProfileUi("J", "Jane Doe", "jane@example.test", "Jan 2025", 2, null)

    private fun notifications(state: NotificationsUiState, onAction: (NotificationsAction) -> Unit = {}) =
        compose.setContent { ClearSpendTheme(darkTheme = false) { NotificationsContent(state, onAction) } }

    private fun settings(state: SettingsUiState, onAction: (SettingsAction) -> Unit = {}) =
        compose.setContent { ClearSpendTheme(darkTheme = false) { SettingsContent(state, onAction) } }

    @Test
    fun notificationsShowTheGroupAndMessage() {
        val item = NotificationUi("1", NotificationTone.CREDIT, "Money in", "Yesterday", true)
        notifications(NotificationsUiState(hasLoaded = true, groups = listOf(NotificationGroupUi(NotificationPeriod.YESTERDAY, listOf(item)))))

        compose.onNodeWithText("Money in", substring = true).assertIsDisplayed()
    }

    @Test
    fun notificationsShowTheEmptyState() {
        notifications(NotificationsUiState(hasLoaded = true))

        compose.onNodeWithText("No notifications yet").assertIsDisplayed()
    }

    @Test
    fun notificationsShowASkeletonWhileLoading() {
        notifications(NotificationsUiState())

        compose.onNodeWithTag(NotificationsTestTags.SKELETON).assertIsDisplayed()
    }

    @Test
    fun theBackButtonIsLabelledAndWorks() {
        val actions = mutableListOf<NotificationsAction>()
        notifications(NotificationsUiState(hasLoaded = true)) { actions += it }

        compose.onNodeWithContentDescription("Back", useUnmergedTree = true).performClick()

        assertEquals(listOf<NotificationsAction>(NotificationsAction.BackClicked), actions)
    }

    @Test
    fun settingsShowTheConnectedBankCount() {
        settings(SettingsUiState(profile = profile))

        compose.onNodeWithText("Connected Banks (2)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aToggleRowReadsItsStateWithItsLabel() {
        settings(SettingsUiState(profile = profile, billReminders = false))

        compose.onNodeWithText("Bill Reminders").performScrollTo().assertIsOff()
    }

    @Test
    fun signOutAsksForConfirmation() {
        val actions = mutableListOf<SettingsAction>()
        settings(SettingsUiState(profile = profile, dialog = SettingsDialog.SIGN_OUT)) { actions += it }

        compose.onNodeWithText("Cancel").performClick()

        assertEquals(listOf<SettingsAction>(SettingsAction.DialogDismissed), actions)
    }
}
