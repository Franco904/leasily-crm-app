package com.fstengineering.leasilycrm.profile.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.profile.domain.entities.Corretor

interface CorretorCommandRepository {
    suspend fun update(corretor: Corretor): AppResult<Unit>
}
