package com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.AtendimentoDraftFormUiState
import com.fstengineering.leasilycrm.core.presentation.composables.CountAnswer
import com.fstengineering.leasilycrm.core.presentation.composables.CountAnswersFormField
import kotlinx.collections.immutable.persistentListOf

@Composable
fun PreferredCharacteristicsCountFormField(
    atendimentoForm: AtendimentoDraftFormUiState.Loaded,
    onAtendimentoFormChange: (
        change: (AtendimentoDraftFormUiState.Loaded) -> AtendimentoDraftFormUiState.Loaded,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    CountAnswersFormField(
        countAnswers = persistentListOf(
            CountAnswer(
                label = stringResource(R.string.imovel_registration_bedrooms_body_text),
                count = atendimentoForm.bedroomsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(bedroomsCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.imovel_registration_en_suites_body_text),
                count = atendimentoForm.enSuitesCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(enSuitesCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.imovel_registration_double_beds_body_text),
                count = atendimentoForm.doubleBedsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(doubleBedsCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.imovel_registration_single_beds_body_text),
                count = atendimentoForm.singleBedsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(singleBedsCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.imovel_registration_bathrooms_body_text),
                count = atendimentoForm.bathroomsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(bathroomsCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.imovel_registration_parking_spots_body_text),
                count = atendimentoForm.parkingSpotsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(parkingSpotsCount = count) }
                },
            ),
        ),
        modifier = modifier
    )
}
