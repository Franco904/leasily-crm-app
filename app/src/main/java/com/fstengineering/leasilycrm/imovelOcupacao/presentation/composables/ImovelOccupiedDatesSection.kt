package com.fstengineering.leasilycrm.imovelOcupacao.presentation.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.PeriodosOcupadosEmptySection
import com.fstengineering.leasilycrm.core.presentation.models.PeriodoOcupadoFilterType
import com.fstengineering.leasilycrm.core.presentation.theme.customColors
import com.fstengineering.leasilycrm.imovelOcupacao.presentation.models.ImovelPeriodosOcupadosUiState
import kotlinx.collections.immutable.toPersistentList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImovelOccupiedDatesSection(
    periodosOcupados: ImovelPeriodosOcupadosUiState.Loaded,
    selectedYear: Int,
    onYearChange: (Int) -> Unit,
    onViewPeriod: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val scrollState = rememberScrollState()

    val occupiedDates = remember(periodosOcupados.selected) {
        periodosOcupados.selected.values.flatten()
    }

    val estadiaColorToHospedesNames = remember(periodosOcupados.selected) {
        val idsGroup = occupiedDates.groupBy { it.periodId }

        idsGroup
            .filter { (_, dates) -> !dates.first().isPeriodoIndisponivel }
            .map { (periodId, dates) ->
                val firstDate = dates.first()

                val hospedeColor = firstDate.secondHalfPeriodIndex
                    ?.let { i -> @Composable { customColors[i] } }
                    ?: @Composable { Color.Transparent }

                val clienteName = firstDate.clienteName
                    ?: context.getString(R.string.unknown_text)

                Triple(periodId, hospedeColor, clienteName)
            }
            .toPersistentList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Column {
            Spacer(modifier = Modifier.height(16.dp))
            if (occupiedDates.isEmpty()) {
                PeriodosOcupadosEmptySection(periodoOcupadoFilterType = PeriodoOcupadoFilterType.All)
            } else {
                OccupiedDatesCalendarsSection(
                    periodosOcupados = periodosOcupados,
                    estadiaColorToHospedesNames = estadiaColorToHospedesNames,
                    hasPeriodoIndisponivel = occupiedDates.any { it.isPeriodoIndisponivel },
                    onViewPeriod = onViewPeriod,
                )
                Spacer(modifier = Modifier.height(120.dp))
            }
        }
    }
}
