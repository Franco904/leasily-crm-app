package com.fstengineering.leasilycrm.imovelDetails.presentation.composables.items

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.details.BathroomsDetailsItem
import com.fstengineering.leasilycrm.core.presentation.composables.details.BedroomsEnSuitesDetailsItem
import com.fstengineering.leasilycrm.core.presentation.composables.details.DoubleSingleBedsDetailsItem
import com.fstengineering.leasilycrm.core.presentation.composables.details.IconValueDetailsItem
import com.fstengineering.leasilycrm.core.presentation.composables.details.ParkingSpotsDetailsItem
import com.fstengineering.leasilycrm.imovelDetails.presentation.models.ImovelQuantityCharacteristicsUiState

@Composable
fun ImovelQuantityCharacteristicsDetailsItems(
    qtCharacteristics: ImovelQuantityCharacteristicsUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.property_details_basic_characteristics_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        BedroomsEnSuitesDetailsItem(
            qtBedrooms = qtCharacteristics.bedroomsCount,
            qtEnSuites = qtCharacteristics.enSuitesCount,
        )
        Spacer(modifier = Modifier.height(16.dp))
        DoubleSingleBedsDetailsItem(
            qtDoubleBeds = qtCharacteristics.doubleBedsCount,
            qtSingleBeds = qtCharacteristics.singleBedsCount,
        )
        Spacer(modifier = Modifier.height(16.dp))
        BathroomsDetailsItem(qtBathrooms = qtCharacteristics.bathroomsCount)

        Spacer(modifier = Modifier.height(16.dp))
        ParkingSpotsDetailsItem(qtParkingSpots = qtCharacteristics.parkingSpotsCount)

        Spacer(modifier = Modifier.height(16.dp))
        AirConditionersDetailsItem(qtAirConditioners = qtCharacteristics.airConditionersCount)

        Spacer(modifier = Modifier.height(16.dp))
        MaxHospedesDetailsItem(qtMaxHospedes = qtCharacteristics.maxHospedesCount)
    }
}

@Composable
fun AirConditionersDetailsItem(
    qtAirConditioners: Int,
    modifier: Modifier = Modifier,
) {
    IconValueDetailsItem(
        iconDrawable = R.drawable.airwave,
        value = when {
            qtAirConditioners == 0 -> {
                stringResource(R.string.property_details_no_air_conditioners)
            }

            else -> {
                pluralStringResource(
                    R.plurals.property_details_qt_air_conditioners,
                    qtAirConditioners,
                    qtAirConditioners,
                )
            }
        },
        modifier = modifier
    )
}

@Composable
fun MaxHospedesDetailsItem(
    qtMaxHospedes: Int,
    modifier: Modifier = Modifier,
) {
    IconValueDetailsItem(
        icon = Icons.Outlined.FamilyRestroom,
        value = when {
            qtMaxHospedes == 0 -> {
                stringResource(R.string.property_details_no_max_guests)
            }

            else -> {
                pluralStringResource(
                    R.plurals.property_details_qt_max_guests,
                    qtMaxHospedes,
                    qtMaxHospedes,
                )
            }
        },
        modifier = modifier
    )
}
