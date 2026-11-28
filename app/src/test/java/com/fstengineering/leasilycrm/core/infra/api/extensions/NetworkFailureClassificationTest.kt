package com.fstengineering.leasilycrm.core.infra.api.extensions

import com.fstengineering.leasilycrm.core.infra.adapters.ConnectivityAdapter
import com.fstengineering.leasilycrm.testUtils.faker
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.request.get
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeFalse
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.IOException

class NetworkFailureClassificationTest {
    private val connectivityAdapterMock: ConnectivityAdapter = mockk(relaxUnitFun = true)

    private val sut = HttpClient(MockEngine { throw IOException("Falha de rede") }) {
        classifyNetworkFailures(connectivityAdapter = connectivityAdapterMock)
    }

    @Nested
    @DisplayName("classifyNetworkFailures")
    inner class ClassifyNetworkFailuresTests {
        @Test
        fun `Deve lançar falha de sem internet quando a requisição falha por rede, dado que o aparelho está sem conexão`() =
            runTest {
                every { connectivityAdapterMock.isDeviceConnectedToInternet() } returns false

                val result = runCatching { sut.get(randomUrl()) }

                result.exceptionOrNull().shouldBeInstanceOf<NoInternetException>()
            }

        @Test
        fun `Deve manter a falha original quando a requisição falha por rede, dado que o aparelho está conectado`() =
            runTest {
                every { connectivityAdapterMock.isDeviceConnectedToInternet() } returns true

                val result = runCatching { sut.get(randomUrl()) }

                val failure = result.exceptionOrNull()
                failure.shouldBeInstanceOf<IOException>()
                (failure is NoInternetException).shouldBeFalse()
            }
    }

    private fun randomUrl() = "https://leasily.test/${faker.random.nextUUID()}"
}
