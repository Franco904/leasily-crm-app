package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.infra.utils.formatToTwoDigitsDateTime
import com.fstengineering.leasilycrm.core.presentation.composables.CheckInCheckOutChipLabel
import com.fstengineering.leasilycrm.core.presentation.utils.rememberNow

@Composable
fun EstadiaCheckInCheckOutDetailsItem(
    checkInDateTime: AppDateTime?,
    checkOutDateTime: AppDateTime?,
    checkInHourMinute: Pair<Int?, Int?>,
    checkOutHourMinute: Pair<Int?, Int?>,
    isAutoCheckIn: Boolean,
    isAutoCheckOut: Boolean,
    isCheckInDone: Boolean,
    isCheckOutDone: Boolean,
    isPeriodoIndisponivel: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    val now by rememberNow()

    val checkInDateTimeStartOfDay = checkInDateTime?.toStartOfDay()
    val checkOutDateTimeStartOfDay = checkOutDateTime?.toStartOfDay()

    var checkInChipWidthDp by remember { mutableStateOf(Dp.Unspecified) }
    var checkOutChipWidthDp by remember { mutableStateOf(Dp.Unspecified) }

    Column(
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.estadia_details_check_in_check_out_times_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckInCheckOutChipLabel(
                isCheckIn = true,
                isPeriodoIndisponivel = isPeriodoIndisponivel,
                isActive = when {
                    isPeriodoIndisponivel -> now.isBefore(checkInDateTimeStartOfDay)
                    else -> !isCheckInDone
                },
                modifier = Modifier
                    .width(if (isPeriodoIndisponivel) checkInChipWidthDp else checkOutChipWidthDp)
                    .onSizeChanged { size ->
                        checkInChipWidthDp = with(density) { size.width.toDp() }
                    }
            )
            Spacer(modifier = Modifier.width(4.dp))
            val (checkInHour, checkInMinute) = checkInHourMinute

            if (checkInHour != null && checkInMinute != null) {
                Text(
                    text = stringResource(
                        R.string.estadia_details_check_in_check_out_time,
                        checkInHour.formatToTwoDigitsDateTime(),
                        checkInMinute.formatToTwoDigitsDateTime(),
                        if (isAutoCheckIn) stringResource(R.string.estadia_auto_check_in_suffix_text) else "",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(8.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckInCheckOutChipLabel(
                isCheckIn = false,
                isPeriodoIndisponivel = isPeriodoIndisponivel,
                isActive = when {
                    isPeriodoIndisponivel -> {
                        now.isAfter(checkInDateTimeStartOfDay)
                            && now.isBefore(checkOutDateTimeStartOfDay)
                    }

                    else -> isCheckInDone && !isCheckOutDone
                },
                modifier = Modifier
                    .width(if (isPeriodoIndisponivel) checkInChipWidthDp else checkOutChipWidthDp)
                    .onSizeChanged { size ->
                        checkOutChipWidthDp = with(density) { size.width.toDp() }
                    }
            )
            Spacer(modifier = Modifier.width(4.dp))
            val (checkOutHour, checkOutMinute) = checkOutHourMinute

            if (checkOutHour != null && checkOutMinute != null) {
                Text(
                    text = stringResource(
                        R.string.estadia_details_check_in_check_out_time,
                        checkOutHour.formatToTwoDigitsDateTime(),
                        checkOutMinute.formatToTwoDigitsDateTime(),
                        if (isAutoCheckOut) stringResource(R.string.estadia_auto_check_out_suffix_text) else "",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(8.dp)
                )
            }
        }
    }
}
