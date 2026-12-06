package com.fstengineering.leasilycrm.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedReadDataSource
import com.fstengineering.leasilycrm.home.application.repositories.CorretorQueryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    route: Destinations.Home,
    private val estadiaSharedReadDataSource: EstadiaSharedReadDataSource,
    private val corretorQueryRepository: CorretorQueryRepository,
) : ViewModel() {
    val startedFromEstadiaCheckInCheckOutNotification = route.startedFromEstadiaNotificationPopUp

    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _userProfilePictureUrl = MutableStateFlow<String?>(null)
    val corretorProfilePictureUrl = _userProfilePictureUrl.asStateFlow()

    private val _todayCheckInsAndCheckoutsCount = MutableStateFlow(0)
    val todayCheckInsAndCheckoutsCount = _todayCheckInsAndCheckoutsCount.asStateFlow()

    fun init() {
        if (isInitialized) return

        watchCorretorProfilePictureUrl()
        watchTodayCheckInsAndCheckouts()

        isInitialized = true
    }

    private fun watchCorretorProfilePictureUrl() {
        viewModelScope.launch {
            corretorQueryRepository.watchCorretorProfilePictureUrl().collectLatest { result ->
                result
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                    .onSuccess { picUrl -> _userProfilePictureUrl.update { picUrl } }
            }
        }
    }

    private fun watchTodayCheckInsAndCheckouts() {
        viewModelScope.launch {
            estadiaSharedReadDataSource.watchCheckInCheckOutPendentesCounts()
                .collectLatest { result ->
                    result
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                        .onSuccess { counts ->
                            val todayCheckInsAndCheckOutsCount =
                                counts.estadiasAbleToCheckInCount + counts.estadiasAbleToCheckOutCount

                            _todayCheckInsAndCheckoutsCount.update { todayCheckInsAndCheckOutsCount }
                        }
                }
        }
    }

    sealed interface UiEvent {
        data class ShowError(val error: BaseError) : UiEvent
    }
}
