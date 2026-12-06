package com.fstengineering.leasilycrm.core.infra.dataSources.database.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoListProjection
import kotlinx.coroutines.flow.Flow

@Dao
interface EstadiaDao {
    @Upsert
    suspend fun insertOrUpdate(estadia: EstadiaOrm): Long

    @Transaction
    @Query("SELECT * FROM stays WHERE id = :id AND is_deleted = 0")
    suspend fun getById(id: Long): EstadiaCompound

    @Transaction
    @Query("SELECT * FROM stays WHERE id = :id AND is_deleted = 0")
    fun watchById(id: Long): Flow<EstadiaCompound?>

    @Query(
        """
        SELECT * FROM stays
        WHERE property_id = :imovelId
        AND is_deleted = 0
        ORDER BY check_in_date_time
        """
    )
    fun watchAllByImovelId(imovelId: Long): Flow<List<EstadiaOrm>>

    @Query(
        """
        SELECT
            s.id,
            s.tenant_id,
            s.check_in_date_time,
            s.check_out_date_time,
            s.is_auto_check_in,
            s.is_auto_check_out,
            s.status,
            t.name AS tenant_name,
            p.property_type_id,
            p.neighborhood
        FROM stays s
        LEFT JOIN lead_tenants_read_view t ON s.tenant_id = t.id AND t.is_deleted = 0
        LEFT JOIN properties p ON s.property_id = p.id AND p.is_deleted = 0
        WHERE s.is_deleted = 0
    """
    )
    fun watchAllWithDetails(): Flow<List<PeriodoOcupadoListProjection>>
}
