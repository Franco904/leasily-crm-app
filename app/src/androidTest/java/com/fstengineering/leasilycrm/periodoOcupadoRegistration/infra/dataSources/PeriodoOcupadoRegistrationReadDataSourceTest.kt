package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.providers.SystemAppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.fakePeriodoOcupadoCheckIn
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakePeriodoOcupado
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelWithMainPicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PeriodoOcupadoRegistrationReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: PeriodoOcupadoRegistrationReadDataSource

    @Before
    fun setUp() {
        sut = db.periodoOcupadoRegistrationReadDataSource()
    }

    // region getEstadia

    @Test
    fun deveBuscarEstadiaComImovelFotoPrincipalHospedeEArquivosQuandoEstadiaEhEditada(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente(name = "Maria", city = "Palhoça")
            val (imovelId, mainPictureUri) = db.saveFakeImovelWithMainPicture()
            val estadiaId = db.saveFakeEstadia(
                imovelId = imovelId,
                clienteId = clienteId,
                fileNames = listOf("contrato", "recibo"),
                observations = "Chega tarde",
            )

            val result = sut.getEstadia(estadiaId)

            val estadia = result.shouldBeInstanceOf<AppResult.Success<EstadiaReadModel>>().data

            estadia.id shouldBeEqualTo estadiaId
            estadia.imovel?.id shouldBeEqualTo imovelId
            estadia.imovel?.mainPictureUriString shouldBeEqualTo mainPictureUri

            estadia.cliente?.name shouldBeEqualTo "Maria"
            estadia.cliente?.city shouldBeEqualTo "Palhoça"

            estadia.files?.map { it.name } shouldBeEqualTo listOf("contrato", "recibo")
            estadia.observations shouldBeEqualTo "Chega tarde"
        }

    @Test
    fun deveFalharAoBuscarEstadiaQuandoEstadiaFoiExcluida(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.saveFakeEstadia(db.saveFakeImovelId(), db.saveFakeCliente())
            db.estadiaSharedWriteDataSource().delete(estadiaId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            sut.getEstadia(estadiaId).shouldBeInstanceOf<AppResult.Error>()
        }

    @Test
    fun deveFalharAoBuscarEstadiaQuandoImovelDaEstadiaFoiExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val estadiaId = db.saveFakeEstadia(imovelId, db.saveFakeCliente())
            db.imovelSharedWriteDataSource().delete(imovelId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            sut.getEstadia(estadiaId).shouldBeInstanceOf<AppResult.Error>()
        }

    @Test
    fun deveFalharAoBuscarEstadiaQuandoHospedeDaEstadiaFoiExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val estadiaId = db.saveFakeEstadia(db.saveFakeImovelId(), clienteId)
            db.clienteWriteDataSource().delete(clienteId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            sut.getEstadia(estadiaId).shouldBeInstanceOf<AppResult.Error>()
        }

    // endregion

    // region getPeriodosOcupados

    @Test
    fun deveListarPeriodosOcupadosDoImovelEmOrdemDeCheckInSemExcluidosQuandoImovelTemEstadias(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()
            val now = SystemAppDateTimeProvider().now()

            val later = db.saveFakeEstadia(imovelId, clienteId, checkIn = now.plusDays(30))
            val earlier = db.saveFakeEstadia(imovelId, clienteId, checkIn = now.plusDays(10))
            val deleted = db.saveFakeEstadia(imovelId, clienteId, checkIn = now.plusDays(20))

            db.saveFakeEstadia(db.saveFakeImovelId(), clienteId, checkIn = now.plusDays(1))
            db.estadiaSharedWriteDataSource().delete(deleted)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            val result = sut.getPeriodosOcupados(imovelId)

            result.shouldBeInstanceOf<AppResult.Success<List<PeriodoOcupadoReadModel>>>()
                .data.map { it.estadiaId } shouldBeEqualTo listOf(earlier, later)
        }

    // endregion

    // region getPeriodoIndisponivel

    @Test
    fun deveBuscarPeriodoIndisponivelComImovelEFotoPrincipalQuandoPeriodoIndisponivelEhEditado(): Unit =
        runBlocking(Dispatchers.Default) {
            val (imovelId, mainPictureUri) = db.saveFakeImovelWithMainPicture()
            val periodoIndisponivelId = db.insertFakePeriodoOcupado(
                imovelId = imovelId,
                clienteId = null,
                observations = "Manutenção",
            )

            val result = sut.getPeriodoIndisponivel(periodoIndisponivelId)

            val periodoIndisponivel =
                result.shouldBeInstanceOf<AppResult.Success<PeriodoIndisponivelReadModel>>().data
            periodoIndisponivel.id shouldBeEqualTo periodoIndisponivelId
            periodoIndisponivel.imovel.id shouldBeEqualTo imovelId
            periodoIndisponivel.imovel.mainPictureUriString shouldBeEqualTo mainPictureUri

            periodoIndisponivel.checkInDateTime shouldBeEqualTo fakePeriodoOcupadoCheckIn
            periodoIndisponivel.observations shouldBeEqualTo "Manutenção"
        }

    @Test
    fun deveFalharAoBuscarPeriodoIndisponivelQuandoPeriodoIndisponivelFoiExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val periodoIndisponivelId =
                db.insertFakePeriodoOcupado(imovelId = db.saveFakeImovelId(), clienteId = null)
            db.estadiaSharedWriteDataSource().delete(periodoIndisponivelId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            sut.getPeriodoIndisponivel(periodoIndisponivelId).shouldBeInstanceOf<AppResult.Error>()
        }

    @Test
    fun deveFalharAoBuscarPeriodoIndisponivelQuandoIdEhDeEstadia(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.saveFakeEstadia(db.saveFakeImovelId(), db.saveFakeCliente())

            sut.getPeriodoIndisponivel(estadiaId).shouldBeInstanceOf<AppResult.Error>()
        }

    @Test
    fun deveFalharAoBuscarPeriodoIndisponivelQuandoImovelDoPeriodoIndisponivelFoiExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val periodoIndisponivelId =
                db.insertFakePeriodoOcupado(imovelId = imovelId, clienteId = null)
            db.imovelSharedWriteDataSource().delete(imovelId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            sut.getPeriodoIndisponivel(periodoIndisponivelId).shouldBeInstanceOf<AppResult.Error>()
        }

    // endregion
}
