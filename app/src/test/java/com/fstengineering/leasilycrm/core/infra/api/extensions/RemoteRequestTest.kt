package com.fstengineering.leasilycrm.core.infra.api.extensions

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.testUtils.faker
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.IOException

class RemoteRequestTest {
    private val sut = HttpClient(MockEngine { throw IOException("Falha de rede") })

    @Nested
    @DisplayName("requestBackend")
    inner class RequestBackendTests {
        @Test
        fun `Deve retornar erro de sem internet quando a requisição falha por rede, dado que o aparelho está sem conexão`() =
            runTest {
                val sut = createHttpClientFailingWithoutInternet()

                val result = sut.requestBackend(url = randomUrl(), method = HttpMethod.Get)

                result.shouldBeInstanceOf<AppResult.Error>()
                (result as AppResult.Error).error shouldBeEqualTo ApplicationError.NoInternet
            }

        @Test
        fun `Deve retornar erro de timeout quando a requisição falha por rede, dado que o aparelho está conectado`() =
            runTest {
                val result = sut.requestBackend(url = randomUrl(), method = HttpMethod.Get)

                result.shouldBeInstanceOf<AppResult.Error>()
                (result as AppResult.Error).error shouldBeEqualTo ApplicationError.Timeout
            }

        @Test
        fun `Deve retornar erro de timeout quando o servidor informa que excedeu o tempo de resposta`() =
            runTest {
                val sut = createHttpClientRespondingWith(status = HttpStatusCode.GatewayTimeout)

                val result = sut.requestBackend(url = randomUrl(), method = HttpMethod.Get)

                result.shouldBeInstanceOf<AppResult.Error>()
                (result as AppResult.Error).error shouldBeEqualTo ApplicationError.Timeout
            }
    }

    private fun randomUrl() = "https://leasily.test/${faker.random.nextUUID()}"

    private fun createHttpClientFailingWithoutInternet() =
        HttpClient(MockEngine { throw NoInternetException(IOException("Falha de rede")) })

    private fun createHttpClientRespondingWith(status: HttpStatusCode) =
        HttpClient(MockEngine { respond(content = "", status = status) })
}
