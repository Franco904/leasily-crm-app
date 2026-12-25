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
fun GuestsCountFormField(
    atendimentoForm: AtendimentoDraftFormUiState.Loaded,
    onAtendimentoFormChange: (
        change: (AtendimentoDraftFormUiState.Loaded) -> AtendimentoDraftFormUiState.Loaded,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    CountAnswersFormField(
        countAnswers = persistentListOf(
            CountAnswer(
                label = stringResource(R.string.atendimento_registration_adult_guests_title),
                count = atendimentoForm.adultsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(adultsCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.atendimento_registration_kid_guests_title),
                count = atendimentoForm.kidsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(kidsCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.atendimento_registration_baby_guests_title),
                count = atendimentoForm.babiesCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(babiesCount = count) }
                },
            ),
            CountAnswer(
                label = stringResource(R.string.atendimento_registration_animal_guests_title),
                count = atendimentoForm.animalsCount,
                onCountChange = { count ->
                    onAtendimentoFormChange { form -> form.copy(animalsCount = count) }
                },
            ),
        ),
        modifier = modifier
    )
}
