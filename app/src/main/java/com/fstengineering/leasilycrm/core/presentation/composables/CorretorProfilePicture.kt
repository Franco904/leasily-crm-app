package com.fstengineering.leasilycrm.core.presentation.composables

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage

/** Foto do Corretor; sem [profilePictureUrl] (sem login), mostra o ícone padrão de conta. */
@Composable
fun CorretorProfilePicture(
    profilePictureUrl: String?,
    modifier: Modifier = Modifier,
) {
    if (profilePictureUrl == null) {
        Icon(
            imageVector = Icons.Filled.AccountCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = profilePictureUrl,
            contentDescription = null,
            modifier = modifier
                .clip(CircleShape)
        )
    }
}
