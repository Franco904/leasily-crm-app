package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.room.Dao
import androidx.room.Query
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.utils.escapeLike
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.ImovelProjection

/** Leitura dos Imóveis selecionáveis no cadastro de Estadia e de Período indisponível. */
@Dao
abstract class ImovelReadDataSource {
    /** Busca o Imóvel não excluído com a foto principal; falha quando o Imóvel não existe. */
    suspend fun getImovel(imovelId: Long): AppResult<ImovelReadModel> =
        onDatabase { selectImovel(imovelId).toReadModel() }

    /**
     * Lista os Imóveis não excluídos cujo bairro ou endereço contém [matching], sem diferenciar
     * maiúsculas de minúsculas, em ordem alfabética de bairro. Sem [matching], lista todos.
     */
    suspend fun getImoveis(matching: String? = null): AppResult<List<ImovelReadModel>> =
        onDatabase { selectImoveis(matching?.escapeLike()).map { it.toReadModel() } }

    @Query(
        """
        SELECT
            id,
            property_type_id AS typeId,
            neighborhood,
            street_address AS streetAddress,
            number,
            (
                SELECT property_file_uri
                FROM property_files
                WHERE property_id = properties.id AND is_main_picture = 1
                LIMIT 1
            ) AS mainPictureUriString
        FROM properties
        WHERE id = :imovelId AND is_deleted = 0
        """
    )
    protected abstract suspend fun selectImovel(imovelId: Long): ImovelProjection

    @Query(
        """
        SELECT
            id,
            property_type_id AS typeId,
            neighborhood,
            street_address AS streetAddress,
            number,
            (
                SELECT property_file_uri
                FROM property_files
                WHERE property_id = properties.id AND is_main_picture = 1
                LIMIT 1
            ) AS mainPictureUriString
        FROM properties
        WHERE is_deleted = 0
        AND (
            :matching IS NULL OR
            neighborhood LIKE '%' || :matching || '%' ESCAPE '\' COLLATE NOCASE OR
            street_address LIKE '%' || :matching || '%' ESCAPE '\' COLLATE NOCASE
        )
        ORDER BY neighborhood
        """
    )
    protected abstract suspend fun selectImoveis(matching: String?): List<ImovelProjection>
}
