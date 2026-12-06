package com.fstengineering.leasilycrm.core.application.services

import app.cash.turbine.test
import com.fstengineering.leasilycrm.core.application.services.CorretorSessionService.CorretorSessionEvent
import com.fstengineering.leasilycrm.core.application.stores.CorretorSessionSharedStore
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CorretorSessionServiceTest {
    private val corretorSessionSharedStoreMock: CorretorSessionSharedStore =
        mockk(relaxUnitFun = true)
    private val corretorApiMock: CorretorApi = mockk(relaxUnitFun = true)

    private val sut = CorretorSessionService(
        corretorSessionSharedStore = corretorSessionSharedStoreMock,
        corretorApi = corretorApiMock,
    )

    @Nested
    @DisplayName("onSessionExpired")
    inner class OnSessionExpiredTests {
        @Test
        fun `Deve encerrar a sessão no dispositivo e levar o Usuário ao login quando a sessão expira`() =
            runTest {
                sut.corretorSessionEvents.test {
                    sut.onSessionExpired()

                    awaitItem() shouldBeEqualTo CorretorSessionEvent.SessionExpiredEvent
                }
                coVerify { corretorSessionSharedStoreMock.clearSessionState() }
            }

        @Test
        fun `Deve encerrar a sessão sem acionar o back-end quando a sessão expira`() = runTest {
            sut.onSessionExpired()

            coVerify(exactly = 0) { corretorApiMock.signOut() }
        }
    }

    @Nested
    @DisplayName("onCorretorInitiatedSignOut")
    inner class OnCorretorInitiatedSignOutTests {
        @Test
        fun `Deve encerrar a sessão no back-end e no dispositivo quando o Usuário sai do app`() =
            runTest {
                coEvery { corretorApiMock.signOut() } returns AppResult.Success(Unit)

                sut.corretorSessionEvents.test {
                    sut.onCorretorInitiatedSignOut()

                    awaitItem() shouldBeEqualTo CorretorSessionEvent.CorretorInitiatedSignOutEvent
                }
                coVerify { corretorApiMock.signOut() }
                coVerify { corretorSessionSharedStoreMock.clearSessionState() }
            }

        @Test
        fun `Deve encerrar a sessão no dispositivo quando o Usuário sai do app, dado que o back-end está inacessível`() =
            runTest {
                coEvery { corretorApiMock.signOut() } returns
                    AppResult.Error(ApplicationError.NoInternet)

                sut.corretorSessionEvents.test {
                    sut.onCorretorInitiatedSignOut()

                    awaitItem() shouldBeEqualTo CorretorSessionEvent.CorretorInitiatedSignOutEvent
                }
                coVerify { corretorSessionSharedStoreMock.clearSessionState() }
            }
    }
}
