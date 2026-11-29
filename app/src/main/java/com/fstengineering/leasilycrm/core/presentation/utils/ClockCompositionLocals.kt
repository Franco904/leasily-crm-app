package com.fstengineering.leasilycrm.core.presentation.utils

import androidx.compose.runtime.staticCompositionLocalOf
import com.fstengineering.leasilycrm.core.domain.providers.AppDateProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.AppDateTimeProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.AppTimeProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppTimeProvider

/**
 * Relógio do app para composables, fornecido no composition root (`MainActivity`). Sem
 * fornecimento (ex.: preview), vale o relógio do aparelho.
 */
val LocalAppDateProvider = staticCompositionLocalOf<AppDateProvider> { AppDateProviderImpl() }

val LocalAppDateTimeProvider = staticCompositionLocalOf<AppDateTimeProvider> {
    AppDateTimeProviderImpl()
}

val LocalAppTimeProvider = staticCompositionLocalOf<AppTimeProvider> { AppTimeProviderImpl() }
