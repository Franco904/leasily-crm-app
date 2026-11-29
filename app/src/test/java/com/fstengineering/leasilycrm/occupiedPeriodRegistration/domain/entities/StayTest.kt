package com.fstengineering.leasilycrm.occupiedPeriodRegistration.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class StayTest {
    @Nested
    @DisplayName("parse")
    inner class ParseTests {
        @Test
        fun `Deve rejeitar Estadia com todos os erros de uma vez quando cadastrada, dado que dois arquivos são inválidos e o Hóspede está ausente`() {
            val files = persistentListOf(
                StayFile.parse(uriString = "", name = "contrato"),
                StayFile.parse(uriString = "content://1", name = "recibo"),
                StayFile.parse(uriString = "content://2", name = ""),
            )

            val result = parse(tenantId = null, files = files)

            result.shouldBeInstanceOf<AppResult.Error>().error
                .shouldBeInstanceOf<ValidationErrors>().errors shouldBeEqualTo listOf(
                DomainError.StayFileUri.Required,
                DomainError.StayFileName.Required,
                DomainError.StayTenant.Required,
            )
        }

        @Test
        fun `Deve rejeitar Estadia quando cadastrada, dado que só um arquivo é inválido`() {
            val result = parse(
                files = persistentListOf(StayFile.parse(uriString = "", name = "contrato")),
            )

            result.shouldBeInstanceOf<AppResult.Error>().error
                .shouldBeInstanceOf<ValidationErrors>().errors shouldBeEqualTo listOf(
                DomainError.StayFileUri.Required,
            )
        }

        @Test
        fun `Deve guardar os arquivos quando cadastrada, dado que todos são válidos`() {
            val result = parse(
                files = persistentListOf(
                    StayFile.parse(uriString = "content://1", name = "recibo"),
                ),
            )

            val stay = result.shouldBeInstanceOf<AppResult.Success<Stay>>().data
            stay.files.map { it.name } shouldBeEqualTo listOf("recibo")
        }
    }

    private fun parse(
        tenantId: Long? = 2L,
        files: ImmutableList<AppResult<StayFile>>,
    ) = Stay.parse(
        id = null,
        createDateTime = null,
        imovelId = 1L,
        tenantId = tenantId,
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = 2,
        checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 0, 0)),
        checkInTime = 14 to 0,
        checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, 10, 0, 0)),
        checkOutTime = 11 to 0,
        isAutoCheckIn = false,
        isAutoCheckOut = false,
        totalPrice = null,
        commission = AppDecimal(BigDecimal("100")),
        files = files,
        observations = null,
    )
}
