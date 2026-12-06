package com.fstengineering.leasilycrm.core.di

import androidx.compose.runtime.staticCompositionLocalOf
import com.fstengineering.leasilycrm.core.domain.providers.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.providers.AppTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.SystemAppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider

/**
 * Relógio do app para composables, fornecido no composition root (`MainActivity`). Sem
 * fornecimento (ex.: preview), vale o relógio do aparelho.
 */
val LocalAppDateProvider = staticCompositionLocalOf<AppDateProvider> { AppDateProvider() }

val LocalAppDateTimeProvider = staticCompositionLocalOf<AppDateTimeProvider> {
    SystemAppDateTimeProvider()
}

val LocalAppTimeProvider = staticCompositionLocalOf<AppTimeProvider> { AppTimeProvider() }
