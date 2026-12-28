package com.fstengineering.leasilycrm.core.infra.adapters

import com.fstengineering.leasilycrm.core.infra.adapters.interfaces.ExceptionLoggerBackend
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Envia ao Crashlytics a falha registrada pelo [ExceptionLogger]. O relatório não identifica o
 * Corretor: vai só com o id de instalação que o Firebase gera.
 */
class CrashlyticsExceptionLoggerBackend(
    private val crashlytics: FirebaseCrashlytics = FirebaseCrashlytics.getInstance(),
) : ExceptionLoggerBackend {
    override fun log(throwable: Throwable) {
        crashlytics.recordException(throwable)
    }
}
