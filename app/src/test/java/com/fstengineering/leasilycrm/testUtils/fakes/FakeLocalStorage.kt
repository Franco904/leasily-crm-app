package com.fstengineering.leasilycrm.testUtils.fakes

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Armazenamento chave-valor em memória: guarda o último valor e o devolve como `Flow`. */
class FakeLocalStorage<T>(initial: T) : LocalStorage<T> {
    private val preferences = MutableStateFlow(initial)

    val current: T get() = preferences.value

    override suspend fun savePreferences(
        onPreferencesFile: (T) -> T,
    ): AppResult<Unit> {
        preferences.value = onPreferencesFile(preferences.value)

        return AppResult.Success(data = Unit)
    }

    override suspend fun readPreferences(): AppResult<Flow<T>> =
        AppResult.Success(data = preferences)
}
