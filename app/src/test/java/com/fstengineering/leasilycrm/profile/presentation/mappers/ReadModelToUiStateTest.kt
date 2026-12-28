package com.fstengineering.leasilycrm.profile.presentation.mappers

import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.profile.presentation.models.ProfileUiState
import com.fstengineering.leasilycrm.testUtils.faker
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ReadModelToUiStateTest {
    @Nested
    @DisplayName("toProfileUiState")
    inner class ToProfileUiStateTests {
        @Test
        fun `Deve exibir o perfil sem Creci nem foto quando o perfil é aberto, dado que o Corretor só informou o nome`() {
            val name = faker.random.nextUUID()

            val result = CorretorReadModel(name = name, creci = null, profilePictureUrl = null)
                .toProfileUiState()

            result shouldBeEqualTo ProfileUiState.Loaded(
                name = name,
                creciNumber = null,
                profilePictureUrl = null,
            )
        }
    }
}
