package com.edu.clearspend.settings.mapper

import com.edu.clearspend.settings.model.ProfileUi
import com.edu.clearspend.settings.model.ThresholdUi
import com.edu.core.domain.model.Profile
import com.edu.core.presentation.ui.mapper.UiMapper
import java.math.BigDecimal

interface ProfileUiMapper : UiMapper<Profile, ProfileUi>

interface ThresholdUiMapper : UiMapper<BigDecimal, ThresholdUi>
