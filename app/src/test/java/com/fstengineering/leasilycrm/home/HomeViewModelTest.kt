package com.fstengineering.leasilycrm.home

import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.application.models.EstadiaCheckInCheckOutCountsReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedReadDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@ViewModelTest
class HomeViewModelTest {
    private val estadiaSharedReadDataSourceMock: EstadiaSharedReadDataSource =
        mockk(relaxUnitFun = true)
    private val corretorLocalStorageMock: CorretorLocalStorage = mockk(relaxUnitFun = true)

    private val sut = HomeViewModel(
        route = Destinations.Home(startedFromEstadiaNotificationPopUp = true),
        estadiaSharedReadDataSource = estadiaSharedReadDataSourceMock,
        corretorLocalStorage = corretorLocalStorageMock,
    )

    private val profilePictureUrl = faker.random.nextUUID()

    @BeforeEach
    fun setUp() {
        every { corretorLocalStorageMock.watchProfilePictureUrl() } returns
            flowOf(AppResult.Success(profilePictureUrl))
        every { estadiaSharedReadDataSourceMock.watchCheckInCheckOutPendentesCounts() } returns
            flowOf(
                AppResult.Success(
                    EstadiaCheckInCheckOutCountsReadModel(
                        estadiasAbleToCheckInCount = 2,
                        estadiasAbleToCheckOutCount = 3,
                    ),
                ),
            )
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir a foto do Corretor e a soma dos check-ins e check-outs do dia quando a tela é aberta`() =
            runTest {
                sut.init()

                sut.corretorProfilePictureUrl.value shouldBeEqualTo profilePictureUrl
                sut.todayCheckInsAndCheckoutsCount.value shouldBeEqualTo 5
            }

        @Test
        fun `Deve observar os dados uma só vez quando a tela é aberta de novo`() = runTest {
            sut.init()
            sut.init()

            verify(exactly = 1) { corretorLocalStorageMock.watchProfilePictureUrl() }
        }

        @Test
        fun `Deve guardar a origem da abertura da tela quando ela vem da notificação`() = runTest {
            sut.startedFromEstadiaCheckInCheckOutNotification shouldBeEqualTo true
        }
    }
}
