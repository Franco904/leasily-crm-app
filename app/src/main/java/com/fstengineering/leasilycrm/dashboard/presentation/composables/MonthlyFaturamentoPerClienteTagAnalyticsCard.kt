package com.fstengineering.leasilycrm.dashboard.presentation.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.presentation.composables.AppCard
import com.fstengineering.leasilycrm.core.presentation.composables.charts.AppRowChart
import com.fstengineering.leasilycrm.core.presentation.composables.charts.labels.AppRowChartChunkedColoredLabels
import com.fstengineering.leasilycrm.core.presentation.theme.customColorsV2
import com.fstengineering.leasilycrm.core.presentation.utils.capitalizeFirst
import com.fstengineering.leasilycrm.core.presentation.utils.getMonthLabelAbbreviationByNumber
import ir.ehsannarmani.compose_charts.models.Bars
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.toPersistentSet
import kotlin.math.roundToInt

@Composable
fun MonthlyFaturamentoPerClienteTagAnalyticsCard(
    faturamentoPerClienteTagPerMonth: ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val rowColors = customColorsV2

    val clienteTags = remember(faturamentoPerClienteTagPerMonth) {
        faturamentoPerClienteTagPerMonth.entries
            .flatMap { it.value.entries.map { clienteTagToInvoice -> clienteTagToInvoice.key } }
            .toPersistentSet()
    }

    val clienteTagsToColors = clienteTags
        .associateWith { clienteTag ->
            val i = clienteTags.indexOf(clienteTag)
            rowColors[i % rowColors.size]
        }
        .toPersistentMap()

    val rows = remember(faturamentoPerClienteTagPerMonth) {
        val rows = faturamentoPerClienteTagPerMonth.entries
            .map { (monthYear, clienteTagToFaturamento) ->
                Bars(
                    label = context
                        .getMonthLabelAbbreviationByNumber(monthNumber = monthYear.month)
                        .lowercase()
                        .capitalizeFirst(),
                    values = clienteTagToFaturamento.entries
                        .mapIndexed { i, (clienteTagName, faturamento) ->
                            val rowColor = clienteTagsToColors.entries
                                .find { it.key == clienteTagName }
                                ?.value
                                ?: rowColors[i % rowColors.size]

                            Bars.Data(
                                label = clienteTagName,
                                value = faturamento.doubleValue,
                                color = Brush.linearGradient(
                                    0.0f to rowColor,
                                    1.0f to rowColor,
                                ),
                            )
                        }
                        .toPersistentList()
                )
            }
            .toPersistentList()

        rows
    }

    val clienteTagsToColorsChunked = remember(clienteTagsToColors) {
        when {
            clienteTagsToColors.entries.isEmpty() -> {
                persistentListOf(persistentListOf(), persistentListOf())
            }

            clienteTagsToColors.entries.size == 1 -> {
                val first = clienteTagsToColors.entries.first()
                persistentListOf(persistentListOf(first), persistentListOf())
            }

            else -> {
                clienteTagsToColors
                    .entries
                    .chunked((clienteTagsToColors.entries.size.toDouble() / 2).roundToInt())
                    .map { it.toImmutableList() }
                    .toImmutableList()
            }
        }
    }

    AppCard(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.dashboard_monthly_commission_invoice_per_tenant_tag_metric_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dashboard_monthly_commission_invoice_per_tenant_tag_metric_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(24.dp))
            if (rows.isEmpty()) {
                DashboardChartEmptySection(
                    icon = Icons.Outlined.BarChart,
                    labelId = R.string.dashboard_crm_metric_chart_last_12_months_empty_text,
                    modifier = Modifier
                        .padding(vertical = 64.dp)
                )
            } else {
                AppRowChart(
                    rows = rows,
                    rowThickness = (16.0 / (clienteTagsToColors.size.toDouble() / 2.5))
                        .coerceIn(16.0..28.0).dp,
                    height = (520.0 + (12.0 * rows.size.toDouble() * clienteTagsToColors.size.toDouble()))
                        .coerceAtLeast(520.0).dp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                )
            }
            if (clienteTagsToColorsChunked.isNotEmpty()) {
                Spacer(modifier = Modifier.height(32.dp))
                AppRowChartChunkedColoredLabels(rowsChunked = clienteTagsToColorsChunked)
            }
        }
    }
}
