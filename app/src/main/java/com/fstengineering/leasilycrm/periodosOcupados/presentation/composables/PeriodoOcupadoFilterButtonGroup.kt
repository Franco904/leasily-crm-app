package com.fstengineering.leasilycrm.periodosOcupados.presentation.composables

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.core.presentation.composables.NumberRedBadge
import com.fstengineering.leasilycrm.core.presentation.composables.buttons.FilterConnectedButton
import com.fstengineering.leasilycrm.core.presentation.models.FilterConnectedButtonPosition
import com.fstengineering.leasilycrm.core.presentation.models.PeriodoOcupadoFilterType
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.mutate

@Composable
fun PeriodoOcupadoFilterButtonGroup(
    selectedFilterType: PeriodoOcupadoFilterType,
    onFilterTypeSelect: (PeriodoOcupadoFilterType) -> Unit,
    buttonsCoords: PersistentMap<PeriodoOcupadoFilterType, LayoutCoordinates?>,
    onButtonGroupCoords: (PersistentMap<PeriodoOcupadoFilterType, LayoutCoordinates?>) -> Unit,
    estadiasAbleToCheckInCount: Int,
    estadiasAbleToCheckOutCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Spacer(modifier = Modifier.width(16.dp))
        FilterConnectedButton(
            label = stringResource(PeriodoOcupadoFilterType.UpcomingCheckIn.label),
            isSelected = selectedFilterType == PeriodoOcupadoFilterType.UpcomingCheckIn,
            position = FilterConnectedButtonPosition.Start,
            onFilterTypeSelect = { onFilterTypeSelect(PeriodoOcupadoFilterType.UpcomingCheckIn) },
            suffix = if (estadiasAbleToCheckInCount == 0) null else {
                {
                    NumberRedBadge(number = estadiasAbleToCheckInCount)
                }
            },
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    onButtonGroupCoords(
                        buttonsCoords.mutate {
                            it[PeriodoOcupadoFilterType.UpcomingCheckIn] = coords
                        },
                    )
                }
        )
        Spacer(modifier = Modifier.width(2.dp))
        FilterConnectedButton(
            label = stringResource(PeriodoOcupadoFilterType.UpcomingCheckOut.label),
            isSelected = selectedFilterType == PeriodoOcupadoFilterType.UpcomingCheckOut,
            position = FilterConnectedButtonPosition.Center,
            onFilterTypeSelect = { onFilterTypeSelect(PeriodoOcupadoFilterType.UpcomingCheckOut) },
            suffix = if (estadiasAbleToCheckOutCount == 0) null else {
                {
                    NumberRedBadge(number = estadiasAbleToCheckOutCount)
                }
            },
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    onButtonGroupCoords(
                        buttonsCoords.mutate {
                            it[PeriodoOcupadoFilterType.UpcomingCheckOut] = coords
                        },
                    )
                }
        )
        Spacer(modifier = Modifier.width(2.dp))
        FilterConnectedButton(
            label = stringResource(PeriodoOcupadoFilterType.Finished.label),
            isSelected = selectedFilterType == PeriodoOcupadoFilterType.Finished,
            position = FilterConnectedButtonPosition.Center,
            onFilterTypeSelect = { onFilterTypeSelect(PeriodoOcupadoFilterType.Finished) },
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    onButtonGroupCoords(
                        buttonsCoords.mutate { it[PeriodoOcupadoFilterType.Finished] = coords },
                    )
                }
        )
        Spacer(modifier = Modifier.width(2.dp))
        FilterConnectedButton(
            label = stringResource(PeriodoOcupadoFilterType.PeriodoIndisponivel.label),
            isSelected = selectedFilterType == PeriodoOcupadoFilterType.PeriodoIndisponivel,
            position = FilterConnectedButtonPosition.Center,
            onFilterTypeSelect = { onFilterTypeSelect(PeriodoOcupadoFilterType.PeriodoIndisponivel) },
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    onButtonGroupCoords(
                        buttonsCoords.mutate {
                            it[PeriodoOcupadoFilterType.PeriodoIndisponivel] = coords
                        },
                    )
                }
        )
        Spacer(modifier = Modifier.width(2.dp))
        FilterConnectedButton(
            label = stringResource(PeriodoOcupadoFilterType.All.label),
            isSelected = selectedFilterType == PeriodoOcupadoFilterType.All,
            position = FilterConnectedButtonPosition.End,
            onFilterTypeSelect = { onFilterTypeSelect(PeriodoOcupadoFilterType.All) },
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    onButtonGroupCoords(
                        buttonsCoords.mutate { it[PeriodoOcupadoFilterType.All] = coords },
                    )
                }
        )
        Spacer(modifier = Modifier.width(16.dp))
    }
}
