package com.fstengineering.leasilycrm.imovelRegistration.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelCharacteristic
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.core.infra.dataSources.database.ImovelSharedReadDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.ImovelCompound
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.faker
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovel
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovelPicture
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovelPrice
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeProprietario
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldContainSame
import org.amshove.kluent.shouldHaveSize
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImovelWriteDataSourceTest : IntegrationTest() {
    private lateinit var sut: ImovelWriteDataSource

    private lateinit var imovelSharedReadDataSource: ImovelSharedReadDataSource

    @Before
    fun setUp() {
        sut = db.imovelWriteDataSource()
        imovelSharedReadDataSource = db.imovelSharedReadDataSource()
    }

    // region save

    @Test
    fun deveNaoSalvarImovelQuandoSalvamentoDeAlgumPrecoFalha(): Unit =
        runBlocking(Dispatchers.Default) {
            val proprietarioId = db.saveFakeProprietario()
            makePriceInsertionFail()
            val imovel = createFakeImovel(
                proprietarioId = proprietarioId,
                prices = persistentListOf(createFakeImovelPrice()),
            )

            val result = sut.save(imovel)

            result.shouldBeInstanceOf<AppResult.Error>()
            readImoveis().shouldBeEmpty()
        }

    @Test
    fun devePersistirCaracteristicasDoImovelQuandoDadosSaoValidos(): Unit =
        runBlocking(Dispatchers.Default) {
            val characteristics = ImovelCharacteristic.entries.shuffled().take(3)
            val imovel = createFakeImovel(
                proprietarioId = db.saveFakeProprietario(),
                characteristics = characteristics,
            )

            val result = sut.save(imovel)

            result.shouldBeInstanceOf<AppResult.Success<*>>()
            readImoveis().single().characteristics.map { it.imovelCharacteristicId }
                .shouldContainSame(characteristics.map { it.id })
        }

    @Test
    fun devePersistirArquivosDoImovelQuandoDadosSaoValidos(): Unit =
        runBlocking(Dispatchers.Default) {
            val files = listOf(
                createFakeImovelPicture(
                    id = null,
                    uriString = faker.random.nextUUID(),
                    isMainPicture = true
                ),
                createFakeImovelPicture(
                    id = null,
                    uriString = faker.random.nextUUID(),
                    isMainPicture = false
                ),
            )
            val imovel = createFakeImovel(proprietarioId = db.saveFakeProprietario(), files = files)

            val result = sut.save(imovel)

            result.shouldBeInstanceOf<AppResult.Success<*>>()
            readImoveis().single().files
                .map { it.imovelPictureUri to it.isMainPicture }
                .shouldContainSame(files.map { it.uriString to it.isMainPicture })
        }

    @Test
    fun deveAtualizarImovelExistenteEmVezDeCriarOutroQuandoSaveRecebeImovelComId(): Unit =
        runBlocking(Dispatchers.Default) {
            val proprietarioId = db.saveFakeProprietario()
            sut.save(
                createFakeImovel(
                    proprietarioId = proprietarioId,
                    prices = listOf(createFakeImovelPrice()),
                )
            ).shouldBeInstanceOf<AppResult.Success<*>>()
            val saved = readImoveis().single()
            val savedPrice = saved.prices.single()

            val editedNeighborhood = faker.random.nextUUID()
            val editedAmount = (faker.random.nextInt(bound = 9999) + 1).toDecimal()
            val edited = createFakeImovel(
                id = saved.imovel.id,
                proprietarioId = proprietarioId,
                neighborhood = editedNeighborhood,
                prices = listOf(createFakeImovelPrice(id = savedPrice.id, amount = editedAmount)),
            )

            val result = sut.save(edited)

            result.shouldBeInstanceOf<AppResult.Success<*>>()
            val imoveis = readImoveis()
            imoveis.shouldHaveSize(1)

            imoveis.single().imovel.neighborhood shouldBeEqualTo editedNeighborhood
            imoveis.single().imovel.id shouldBeEqualTo saved.imovel.id
            val price = imoveis.single().prices.single()

            price.id shouldBeEqualTo savedPrice.id
            price.imovelId shouldBeEqualTo saved.imovel.id
            price.amount shouldBeEqualTo editedAmount
        }

    // endregion

    private fun makePriceInsertionFail() {
        // O trigger faz o banco recusar a inserção, como faria uma violação de constraint
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_price_insertion BEFORE INSERT ON imovel_prices
            BEGIN SELECT RAISE(ABORT, 'price insertion failed'); END
            """
        )
    }

    private suspend fun readImoveis(): List<ImovelCompound> =
        (imovelSharedReadDataSource.getImoveis() as AppResult.Success).data
}
