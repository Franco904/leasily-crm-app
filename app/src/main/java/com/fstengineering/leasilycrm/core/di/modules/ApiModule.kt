package com.fstengineering.leasilycrm.core.di.modules

import android.content.Context
import android.net.ConnectivityManager
import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.core.application.services.CorretorSessionService
import com.fstengineering.leasilycrm.core.di.qualifiers.encryptedPreferencesQualifier
import com.fstengineering.leasilycrm.core.infra.adapters.ConnectivityAdapter
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.cookies.CorretorSessionCookieStorage
import com.fstengineering.leasilycrm.core.infra.api.extensions.classifyNetworkFailures
import com.fstengineering.leasilycrm.core.infra.api.extensions.validateSession
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.dsl.module

val apiModule = module {
    single {
        val connectivityManager =
            get<Context>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        ConnectivityAdapter(connectivityManager = connectivityManager)
    }

    single<HttpClient> {
        HttpClient(OkHttp) {
            defaultRequest {
                url(BuildConfig.REMOTE_API_URL)
                contentType(ContentType.Application.Json)
            }

            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                    }
                )
            }

            install(HttpCookies) {
                storage = CorretorSessionCookieStorage(
                    encryptedPreferencesStorage = get(encryptedPreferencesQualifier),
                )
            }

            classifyNetworkFailures(connectivityAdapter = get())

            // Resolvido sob demanda: CorretorSessionService depende do HttpClient (sign-out remoto).
            validateSession(onSessionExpired = { get<CorretorSessionService>().onSessionExpired() })

            if (BuildConfig.DEBUG) {
                install(Logging) {
                    logger = Logger.ANDROID
                    level = LogLevel.BODY
                }
            }
        }
    }

    single { CorretorApi(client = get()) }
}
