package com.fstengineering.leasilycrm.profile.presentation.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.textFields.FormTextField
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Diálogo de nome e Creci do Corretor; o campo deixado em branco chega nulo em [onEdit]. */
@Composable
fun EditCorretorDialog(
    initialName: String?,
    initialCreciNumber: String?,
    nameError: Int?,
    creciNumberError: Int?,
    onNameChange: () -> Unit,
    onCreciNumberChange: () -> Unit,
    onCreciFocusLoss: (String?) -> Unit,
    onEdit: (name: String?, creciNumber: String?) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nameFieldFocusRequester = remember { FocusRequester() }
    val creciNumberFieldFocusRequester = remember { FocusRequester() }

    var nameInput by remember(initialName) { mutableStateOf(initialName ?: "") }
    var creciNumberInput by remember(initialCreciNumber) {
        mutableStateOf(initialCreciNumber ?: "")
    }

    val onConfirm = {
        onEdit(nameInput.takeIf { it.isNotBlank() }, creciNumberInput.takeIf { it.isNotBlank() })
    }

    LaunchedEffect(Unit) {
        delay(250.milliseconds)
        nameFieldFocusRequester.requestFocus()
    }

    AlertDialog(
        title = {
            Text(
                text = stringResource(R.string.profile_edit_corretor_dialog_headline),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column {
                FormTextField(
                    label = stringResource(R.string.profile_edit_corretor_dialog_name_field_placeholder),
                    value = nameInput,
                    onValueChange = { nameInput = it; onNameChange() },
                    isInvalid = nameError != null,
                    supportingText = nameError?.let { stringResource(nameError) },
                    maxLength = 100,
                    keyboardType = KeyboardType.Text,
                    onDone = { creciNumberFieldFocusRequester.requestFocus() },
                    fieldFocusRequester = nameFieldFocusRequester,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FormTextField(
                    label = stringResource(R.string.profile_edit_corretor_dialog_creci_field_placeholder),
                    value = creciNumberInput,
                    onValueChange = { creciNumberInput = it; onCreciNumberChange() },
                    isInvalid = creciNumberError != null,
                    supportingText = creciNumberError?.let { stringResource(creciNumberError) },
                    maxLength = 8,
                    keyboardType = KeyboardType.Number,
                    onDone = { onConfirm() },
                    fieldFocusRequester = creciNumberFieldFocusRequester,
                    onFocusLost = { onCreciFocusLoss(creciNumberInput) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm() }) {
                Text(
                    text = stringResource(R.string.edit_action_button_text),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { onCancel() }) {
                Text(
                    text = stringResource(R.string.cancel_action_button_text),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        onDismissRequest = {},
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier
            .width(450.dp)
    )
}
