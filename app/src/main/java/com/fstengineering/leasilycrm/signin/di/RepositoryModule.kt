package com.fstengineering.leasilycrm.signin.di

import com.fstengineering.leasilycrm.core.di.qualifiers.encryptedPreferencesQualifier
import com.fstengineering.leasilycrm.signin.application.gateways.CorretorSessionGateway
import com.fstengineering.leasilycrm.signin.application.stores.CorretorSessionStore
import com.fstengineering.leasilycrm.signin.infra.gateways.CorretorSessionGatewayImpl
import com.fstengineering.leasilycrm.signin.infra.stores.CorretorSessionStoreImpl
import org.koin.dsl.module

val signinRepositoryModule = module {
    single<CorretorSessionGateway> {
        CorretorSessionGatewayImpl(remoteDataSource = get())
    }

    single<CorretorSessionStore> {
        CorretorSessionStoreImpl(encryptedLocalStorage = get(encryptedPreferencesQualifier))
    }
}
