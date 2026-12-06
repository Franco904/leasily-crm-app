package com.fstengineering.leasilycrm.core.infra.dataSources.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.ImovelCompound
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase

/** Leitura de Imóvel usada por mais de um contexto delimitado. */
@Dao
abstract class ImovelSharedReadDataSource {
    /** Lista os Imóveis não excluídos cujo bairro ou endereço contém [matching]. */
    suspend fun getImoveis(matching: String? = null): AppResult<List<ImovelCompound>> =
        onDatabase { selectImoveis(matching) }

    @Transaction
    @Query(
        """
        SELECT * FROM properties
        WHERE is_deleted = 0
        AND (
            :matching IS NULL OR
            neighborhood   LIKE '%' || :matching || '%' ESCAPE '\' COLLATE NOCASE OR
            street_address LIKE '%' || :matching || '%' ESCAPE '\' COLLATE NOCASE
        )
        ORDER BY neighborhood
    """
    )
    protected abstract suspend fun selectImoveis(matching: String?): List<ImovelCompound>
}
