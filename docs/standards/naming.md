# Nomes — complemento do projeto

Complementa a diretriz base `naming` com o que é de Kotlin e deste projeto.

## Palavras extras

Em `application/` e `domain/`, o nome declarado não leva `Manager`, `Helper`, `DataService`, `Json` nem
`Validator`, no singular ou no plural, e o nome composto não termina em `Data` nem `Info`
(`imovelData`). A descrição de teste fica fora. `Impl` não existe em nenhuma camada. `presentation/` e
`infra/` nomeiam tipos da plataforma e ficam fora da lista (`CredentialManager`, `WorkManager`).

## Idioma

Vale em todos os source sets: nomes de variável, método, parâmetro e classe/interface usam
**inglês**, exceto quando o nome é (ou incorpora) um termo definido em `GLOSSARY.md`: esse termo
permanece em português, palavra por palavra, sem acento e sem preposição. O nome declarado e o
caminho de arquivo devem usar só ASCII, sem acento nem cedilha. Descrições de testes são exceção;
usam português com preposição, conforme a [all-tests](all-tests.md#1-nomenclatura-e-idioma).

Errado: `getStay()` (tradução do termo de domínio), `temArquivoDeImagem()` (português para o que é genérico) e
`taxaDeLimpeza` (preposição do glossário). Certo: `getEstadia()`, `hasPictureFile()` e `taxaLimpeza`.

Termo com preposição vira camelCase sem ela: `OrigemContato`, `ValorPendenteCheckIn`,
`StatusEstadia`. As preposições são `de`, `da`, `do`, `das`, `dos`, `em`, `no`, `na`, `nos`,
`nas`, `para` e `com`. Os `_Alias de código_` do `GLOSSARY.md` são legado: código novo usa o termo
em português.

## Sufixos por artefato

Em inglês, com o termo do domínio do `GLOSSARY.md` (ver [Idioma](#idioma)); o teste de arquitetura
cobra o sufixo e o pacote.

| Artefato                    | Sufixo / padrão                                                               |
|-----------------------------|-------------------------------------------------------------------------------|
| Caso de uso                 | `<VerboInglês><TermoDeDomínio>UseCase` (`RegisterCheckOutUseCase`)            |
| Repositório (sincronização) | `<Agregado>SyncRepository` (classe concreta, sem `Impl`)                      |
| DataSource (só Room)        | `@Dao abstract class <Contexto>WriteDataSource` / `<Contexto>ReadDataSource`  |
| ViewModel                   | `<Contexto>ViewModel`                                                         |
| UiState                     | `<Contexto>UiState`                                                           |
| Composable (tela)           | `<Contexto>Screen`                                                            |
| Composable (componente)     | `<Contexto>` ou nome descritivo sem sufixo                                    |
| Arquivo de teste            | `<ArquivoProducao>Test.kt` (`PeriodoOcupadoRegistrationViewModelTest.kt`)     |

## Red flag do projeto

| Red flag                | Severidade     |
|-------------------------|----------------|
| Idioma errado (Idioma)  | `[should fix]` |
