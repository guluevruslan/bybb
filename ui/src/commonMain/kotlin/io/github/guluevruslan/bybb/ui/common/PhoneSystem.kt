package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.staticCompositionLocalOf

/** The system of the phone, for the few places where the texts or the spacing differ. */
enum class PhoneSystem { ANDROID, IOS }

val LocalPhoneSystem = staticCompositionLocalOf { PhoneSystem.ANDROID }
