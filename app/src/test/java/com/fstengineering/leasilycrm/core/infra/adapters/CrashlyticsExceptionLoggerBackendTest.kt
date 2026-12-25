package com.fstengineering.leasilycrm.core.infra.adapters

import com.fstengineering.leasilycrm.testUtils.faker
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CrashlyticsExceptionLoggerBackendTest {
    private val crashlyticsMock: FirebaseCrashlytics = mockk(relaxUnitFun = true)

    private val sut = CrashlyticsExceptionLoggerBackend(crashlytics = crashlyticsMock)

    @Nested
    @DisplayName("log")
    inner class LogTests {
        @Test
        fun `Deve enviar a falha ao Crashlytics, sem identificar o Corretor, quando o app registra uma falha`() {
            val failure = IllegalStateException(faker.random.nextUUID())

            sut.log(failure)

            verify(exactly = 1) { crashlyticsMock.recordException(failure) }
            verify(exactly = 0) { crashlyticsMock.setUserId(any()) }
        }
    }
}
