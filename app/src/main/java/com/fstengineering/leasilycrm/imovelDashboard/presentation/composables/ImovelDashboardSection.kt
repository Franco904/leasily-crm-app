package com.fstengineering.leasilycrm.imovelDashboard.presentation.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.constants.PERIODO_INDISPONIVEL_INDEX
import com.fstengineering.leasilycrm.core.presentation.composables.ColoredLabel
import com.fstengineering.leasilycrm.core.presentation.composables.PeriodosOcupadosCalendar
import com.fstengineering.leasilycrm.core.presentation.composables.cards.ImovelCard
import com.fstengineering.leasilycrm.core.presentation.composables.cards.ProprietarioCard
import com.fstengineering.leasilycrm.core.presentation.theme.customColors
import com.fstengineering.leasilycrm.imovelDashboard.presentation.models.ImovelUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlin.math.roundToInt

@Composable
fun ImovelDashboardSection(
    imovel: ImovelUiState.Loaded,
    onViewImovelDetails: () -> Unit,
    onViewProprietarioDetails: () -> Unit,
    onViewAllImovelEstadias: () -> Unit,
    onNewEstadia: () -> Unit,
    onViewEstadia: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val scrollState = rememberScrollState()

    val (currentYearMonth, periodosOcupados) = imovel.currentMonthPeriodosOcupados

    val estadiaColorToHospedesNames = remember(periodosOcupados) {
        if (periodosOcupados.isEmpty()) return@remember persistentListOf()

        periodosOcupados
            .groupBy { it.periodId }
            .filter { (_, dates) ->
                val isPeriodoIndisponivel =
                    dates.first().secondHalfPeriodIndex == PERIODO_INDISPONIVEL_INDEX
                !isPeriodoIndisponivel
            }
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
                    .chunked((estadiaColorToHospedesNames.size.toDouble() / 2).roundToInt())
                    .toImmutableList()
            }
        }

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        ImovelCard(
            imovel = imovel.toCardDetails(),
            onViewImovelDetails = onViewImovelDetails,
            hasMoreOptionsMenu = false,
            hasCharacteristicsChipsRow = false,
            hasViewDetailsButton = true,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.property_dashboard_property_owner_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (imovel.proprietario != null) {
            ProprietarioCard(
                proprietario = imovel.proprietario,
                onViewProprietarioDetails = onViewProprietarioDetails,
                hasMoreOptionsMenu = false,
            )
        } else {
            Text(
                text = stringResource(R.string.property_dashboard_property_owner_deleted_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.property_dashboard_current_month_estadias_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        PeriodosOcupadosCalendar(
            month = currentYearMonth.month,
            year = currentYearMonth.year,
            periodosOcupados = periodosOcupados.map { it.toCalendarState() }.toPersistentList(),
            onViewPeriod = onViewEstadia,
            actions = {
                if (periodosOcupados.isNotEmpty()) {
                    ViewAllImovelEstadiasTextButton(onViewAllImovelEstadias = onViewAllImovelEstadias)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                NewEstadiaPrimaryButton(onNewEstadia = onNewEstadia)
            },
        )
        Spacer(modifier = Modifier.height(24.dp))
        Column(
            modifier = Modifier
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
                                onClick = { onViewEstadia(estadiaId) },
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
                                    onClick = { onViewEstadia(estadiaId) },
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                    }
                }
            }

            if (periodosOcupados.any { it.isPeriodoIndisponivel }) {
                ColoredLabel(label = stringResource(R.string.estadia_type_periodo_indisponivel_title))
            }
        }
        Spacer(modifier = Modifier.height(120.dp))
    }
}
