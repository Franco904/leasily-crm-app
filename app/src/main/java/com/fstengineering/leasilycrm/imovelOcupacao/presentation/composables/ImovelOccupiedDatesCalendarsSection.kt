package com.fstengineering.leasilycrm.imovelOcupacao.presentation.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.ColoredLabel
import com.fstengineering.leasilycrm.core.presentation.composables.PeriodosOcupadosCalendar
import com.fstengineering.leasilycrm.imovelOcupacao.presentation.models.ImovelPeriodosOcupadosUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

@Composable
fun OccupiedDatesCalendarsSection(
    periodosOcupados: ImovelPeriodosOcupadosUiState.Loaded,
    estadiaColorToHospedesNames: ImmutableList<Triple<Long, @Composable () -> Color, String>>,
    hasPeriodoIndisponivel: Boolean,
    onViewPeriod: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val estadiaColorToHospedesNamesChunked =
        when {
            estadiaColorToHospedesNames.isEmpty() -> {
                persistentListOf(persistentListOf(), persistentListOf())
            }

            estadiaColorToHospedesNames.size == 1 -> {
                val first = estadiaColorToHospedesNames.first()
                persistentListOf(persistentListOf(first), persistentListOf())
            }

            else -> {
                estadiaColorToHospedesNames
                    .chunked((estadiaColorToHospedesNames.size.toFloat() / 2).roundToInt())
                    .toImmutableList()
            }
        }

    Column(
        modifier = modifier
            .padding(horizontal = 8.dp)
    ) {
        Row {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (estadiaColorToHospedesNamesChunked[1].isNotEmpty()) Modifier.widthIn(max = 360.dp)
                        else Modifier
                    )
            ) {
                estadiaColorToHospedesNamesChunked[0]
                    .forEach { (estadiaId, estadiaHospedeColor, clienteName) ->
                        ColoredLabel(
                            color = estadiaHospedeColor(),
                            label = clienteName,
                            onClick = { onViewPeriod(estadiaId) },
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
            }
            if (estadiaColorToHospedesNamesChunked[1].isNotEmpty()) {
                Spacer(modifier = Modifier.width(16.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 360.dp)
                ) {
                    estadiaColorToHospedesNamesChunked[1]
                        .forEach { (estadiaId, estadiaHospedeColor, clienteName) ->
                            ColoredLabel(
                                color = estadiaHospedeColor(),
                                label = clienteName,
                                onClick = { onViewPeriod(estadiaId) },
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                }
            }
        }
        if (hasPeriodoIndisponivel) {
            ColoredLabel(label = stringResource(R.string.periodo_ocupado_type_periodo_indisponivel_title))
        }
    }
    Spacer(modifier = Modifier.height(24.dp))
    periodosOcupados.selected.forEach { (yearMonth, occupiedDates) ->
        val isNotFirst = yearMonth != periodosOcupados.selected.keys.first()
        if (isNotFirst) Spacer(modifier = Modifier.height(8.dp))

        val occupiedDatesStates = occupiedDates
            .map { it.toCalendarState() }
            .toImmutableList()

        PeriodosOcupadosCalendar(
            month = yearMonth.month,
            year = yearMonth.year,
            periodosOcupados = occupiedDatesStates,
            onViewPeriod = onViewPeriod,
        )
    }
}
