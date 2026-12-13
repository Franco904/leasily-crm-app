package com.fstengineering.leasilycrm.periodosOcupados.presentation.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.infra.utils.formatToTwoDigitsDateTime
import com.fstengineering.leasilycrm.core.presentation.composables.AppCard
import com.fstengineering.leasilycrm.core.presentation.composables.AppMoreOptionsIconDropdownMenu
import com.fstengineering.leasilycrm.core.presentation.composables.CheckInCheckOutChipLabel
import com.fstengineering.leasilycrm.core.presentation.models.MoreOptionsMenuOptionUiState
import com.fstengineering.leasilycrm.core.presentation.utils.rememberNow
import com.fstengineering.leasilycrm.periodosOcupados.presentation.models.PeriodoOcupadoListItemUiState
import kotlinx.collections.immutable.toPersistentList

@Composable
fun PeriodoOcupadoCard(
    periodoOcupado: PeriodoOcupadoListItemUiState,
    onCardClick: () -> Unit,
    onEditPeriod: () -> Unit,
    onDeletePeriod: () -> Unit,
    onRegisterEstadiaCheckIn: () -> Unit,
    onRegisterEstadiaCheckOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    val now by rememberNow()

    val checkInDateTimeStartOfDay = periodoOcupado.checkInDateTime.toStartOfDay()
    val checkOutDateTimeStartOfDay = periodoOcupado.checkOutDateTime.toStartOfDay()

    val canRegisterCheckIn = !periodoOcupado.isCheckInDone
        && now.isAfter(checkInDateTimeStartOfDay)
        && !periodoOcupado.isPeriodoIndisponivel

    val canRegisterCheckOut = !periodoOcupado.isCheckOutDone
        && now.isAfter(checkOutDateTimeStartOfDay)
        && !periodoOcupado.isPeriodoIndisponivel

    var checkInChipWidthDp by remember(periodoOcupado.isPeriodoIndisponivel) {
        mutableStateOf(Dp.Unspecified)
    }
    var checkOutChipWidthDp by remember(periodoOcupado.isPeriodoIndisponivel) {
        mutableStateOf(Dp.Unspecified)
    }

    AppCard(
        onClick = onCardClick,
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                ) {
                    if (periodoOcupado.isPeriodoIndisponivel) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.periodo_ocupado_type_periodo_indisponivel_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = periodoOcupado.clienteName ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (canRegisterCheckIn || canRegisterCheckOut) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                    }
                }
                AppMoreOptionsIconDropdownMenu(
                    options = buildList {
                        add(
                            MoreOptionsMenuOptionUiState(
                                icon = Icons.Outlined.EditCalendar,
                                text = stringResource(R.string.edit_action_button_text),
                                onClick = onEditPeriod,
                            )
                        )
                        if (!periodoOcupado.isCheckOutDone) {
                            add(
                                MoreOptionsMenuOptionUiState(
                                    iconDrawable = R.drawable.event_busy,
                                    text = stringResource(R.string.delete_action_button_text),
                                    onClick = onDeletePeriod,
                                )
                            )
                        }
                    }.toPersistentList(),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    id = R.string.estadia_card_subtitle_text,
                    periodoOcupado.imovelType?.name ?: "",
                    periodoOcupado.imovelNeighborhood ?: "",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckInCheckOutChipLabel(
                    isCheckIn = true,
                    isPeriodoIndisponivel = periodoOcupado.isPeriodoIndisponivel,
                    isActive = when {
                        periodoOcupado.isPeriodoIndisponivel -> now.isBefore(checkInDateTimeStartOfDay)
                        else -> !periodoOcupado.isCheckInDone
                    },
                    modifier = Modifier
                        .width(if (periodoOcupado.isPeriodoIndisponivel) checkInChipWidthDp else checkOutChipWidthDp)
                        .onSizeChanged { size ->
                            checkInChipWidthDp = with(density) { size.width.toDp() }
                        }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        R.string.estadia_check_in_check_out_date_time_text,
                        periodoOcupado.checkInDateTime.dayOfMonth.formatToTwoDigitsDateTime(),
                        periodoOcupado.checkInDateTime.month.formatToTwoDigitsDateTime(),
                        periodoOcupado.checkInDateTime.year.toString(),
                        periodoOcupado.checkInHourMinute.first.formatToTwoDigitsDateTime(),
                        periodoOcupado.checkInHourMinute.second.formatToTwoDigitsDateTime(),
                        if (periodoOcupado.isAutoCheckIn) stringResource(R.string.estadia_auto_check_in_suffix_text) else "",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(8.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckInCheckOutChipLabel(
                    isCheckIn = false,
                    isPeriodoIndisponivel = periodoOcupado.isPeriodoIndisponivel,
                    isActive = when {
                        periodoOcupado.isPeriodoIndisponivel -> {
                            now.isAfter(checkInDateTimeStartOfDay)
                                && now.isBefore(checkOutDateTimeStartOfDay)
                        }

                        else -> periodoOcupado.isCheckInDone && !periodoOcupado.isCheckOutDone
                    },
                    modifier = Modifier
                        .width(if (periodoOcupado.isPeriodoIndisponivel) checkInChipWidthDp else checkOutChipWidthDp)
                        .onSizeChanged { size ->
                            checkOutChipWidthDp = with(density) { size.width.toDp() }
                        }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        R.string.estadia_check_in_check_out_date_time_text,
                        periodoOcupado.checkOutDateTime.dayOfMonth.formatToTwoDigitsDateTime(),
                        periodoOcupado.checkOutDateTime.month.formatToTwoDigitsDateTime(),
                        periodoOcupado.checkOutDateTime.year.toString(),
                        periodoOcupado.checkOutHourMinute.first.formatToTwoDigitsDateTime(),
                        periodoOcupado.checkOutHourMinute.second.formatToTwoDigitsDateTime(),
                        if (periodoOcupado.isAutoCheckOut) stringResource(R.string.estadia_auto_check_out_suffix_text) else "",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(8.dp)
                )
            }
            if (canRegisterCheckIn || canRegisterCheckOut) {
                val isCheckIn = canRegisterCheckIn && !canRegisterCheckOut

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))
                RegisterCheckInCheckOutEstadiaCardButton(
                    isCheckIn = isCheckIn,
                    onRegister = if (isCheckIn) onRegisterEstadiaCheckIn else onRegisterEstadiaCheckOut,
                    modifier = Modifier
                        .align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun RegisterCheckInCheckOutEstadiaCardButton(
    isCheckIn: Boolean,
    onRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedButton(
        colors = ButtonDefaults.elevatedButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
        ),
        onClick = onRegister,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(
                if (isCheckIn) R.string.register_check_in_button_text
                else R.string.register_check_out_button_text
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
