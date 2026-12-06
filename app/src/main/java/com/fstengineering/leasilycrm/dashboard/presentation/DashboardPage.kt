package com.fstengineering.leasilycrm.dashboard.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.cards.HomeNavCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyFaturamentoAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyFaturamentoPerClienteTagAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyFaturamentoPerTop3NeighborhoodsAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyLeadGenerationAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyLeadGenerationPerClienteTagAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyNewEstadiaBookingsAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyNewEstadiaBookingsPerClienteTagAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyNewEstadiaBookingsPerTop3NeighborhoodsAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.MonthlyTicketMedioAnalyticsCard
import com.fstengineering.leasilycrm.dashboard.presentation.composables.OrigemContatoDistributionPieChartCard

@Composable
fun DashboardPage(
    viewModel: DashboardViewModel,
    onImoveisSelect: () -> Unit,
    onProprietariosSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    // Leads CRM metrics
    val generatedLeadsPerMonth by viewModel.generatedLeadsPerMonth.collectAsStateWithLifecycle()
    val generatedLeadsPerClienteTagPerMonth by viewModel.generatedLeadsPerClienteTagPerMonth.collectAsStateWithLifecycle()
    val origemContatoDistribution by viewModel.origemContatoDistribution.collectAsStateWithLifecycle()

    // Estadia bookings CRM metrics
    val newEstadiaBookingsPerMonth by viewModel.newEstadiaBookingsPerMonth.collectAsStateWithLifecycle()
    val newEstadiaBookingsPerClienteTagPerMonth by viewModel.newEstadiaBookingsPerClienteTagPerMonth.collectAsStateWithLifecycle()
    val newEstadiaBookingsPerTop3NeighborhoodsPerMonth by viewModel.newEstadiaBookingsPerTop3NeighborhoodsPerMonth.collectAsStateWithLifecycle()

    // Commission invoice CRM metrics
    val faturamentoPerMonth by viewModel.faturamentoPerMonth.collectAsStateWithLifecycle()
    val faturamentoPerClienteTagPerMonth by viewModel.faturamentoPerClienteTagPerMonth.collectAsStateWithLifecycle()
    val faturamentoPerTop3NeighborhoodsPerMonth by viewModel.faturamentoPerTop3NeighborhoodsPerMonth.collectAsStateWithLifecycle()

    val ticketMedioPerMonth by viewModel.ticketMedioPerMonth.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.init()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) viewModel.onPause()
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LazyColumn(
        modifier = modifier
            .padding(horizontal = 16.dp)
    ) {
        // Navigation cards
        item {
            Row {
                HomeNavCard(
                    icon = Icons.Default.Apartment,
                    title = stringResource(R.string.home_properties_label),
                    onSelect = onImoveisSelect,
                    modifier = Modifier.weight(1f)
                )
                HomeNavCard(
                    icon = Icons.Outlined.Person,
                    title = stringResource(R.string.home_property_owners_label),
                    onSelect = onProprietariosSelect,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }

        // Metrics section header
        item {
            Text(
                text = stringResource(R.string.dashboard_my_metrics_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // === Leads section ===
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item {
            Text(
                text = stringResource(R.string.dashboard_leads_group_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { MonthlyLeadGenerationAnalyticsCard(generatedLeadsPerMonth) }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            MonthlyLeadGenerationPerClienteTagAnalyticsCard(
                generatedLeadsPerClienteTagPerMonth
            )
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item { OrigemContatoDistributionPieChartCard(origemContatoDistribution) }

        item { Spacer(modifier = Modifier.height(32.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(32.dp)) }

        // === Bookings section ===
        item {
            Text(
                text = stringResource(R.string.dashboard_stay_bookings_group_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { MonthlyNewEstadiaBookingsAnalyticsCard(newEstadiaBookingsPerMonth) }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            MonthlyNewEstadiaBookingsPerClienteTagAnalyticsCard(
                newEstadiaBookingsPerClienteTagPerMonth
            )
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        item {
            MonthlyNewEstadiaBookingsPerTop3NeighborhoodsAnalyticsCard(
                newEstadiaBookingsPerTop3NeighborhoodsPerMonth
            )
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(32.dp)) }

        // === Commission invoice section ===
        item {
            Text(
                text = stringResource(R.string.dashboard_commission_invoice_group_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { MonthlyFaturamentoAnalyticsCard(faturamentoPerMonth) }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item {
            MonthlyFaturamentoPerClienteTagAnalyticsCard(
                faturamentoPerClienteTagPerMonth
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item {
            MonthlyFaturamentoPerTop3NeighborhoodsAnalyticsCard(
                faturamentoPerTop3NeighborhoodsPerMonth
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { MonthlyTicketMedioAnalyticsCard(ticketMedioPerMonth) }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
