# Tratamento de erros — complemento do projeto

Complementa a diretriz base `error-handling` (a escada de 1 a 4 e os princípios) com o que é de
Kotlin e deste projeto.

## Resultado e erro

- **`AppResult<D>`** tem um só parâmetro: `Success(data)` ou `Error(error: BaseError)`. O chamador de
  alto nível agrega com um único `.fold(onError = …, onSuccess = …)`.
- **`BaseError`** (`core/domain/utils/`) é uma `sealed interface` marcadora com 3 subtipos diretos:
  `ApplicationError` (falha de infra, enum), `DomainError` (regra de domínio, `sealed interface` com
  enums aninhados) e `ValidationErrors` (lista de `DomainError` da factory). Nenhum carrega mensagem,
  causa nem exceção. Só `domain/` constrói um `DomainError`.
- **Catálogo central** em `core/domain/utils/` ([ADR-0001](../adr/0001-core-shared-kernel.md)): o caso
  novo é um `enum` aninhado em `DomainError` ou membro de `ApplicationError`, mais o mapper de UI
  exaustivo em `core/presentation`.
- **Formas do erro:**

  | Forma                         | Exemplo                                       |
  |-------------------------------|-----------------------------------------------|
  | `enum class`                  | `ApplicationError.Unknown`                    |
  | `data class`                  | `ValidationErrors(errors)`                    |
  | Hierarquia `sealed interface` | `DomainError.StayPeriod` / `DomainError.Name` |

- **`when` sobre o erro** não tem `else`, e a UI trata todo erro de infra igual
  (`BaseError.toBottomSheetData`).

## Borda de infra

- **`core/infra/utils/BoundaryUtils.kt`** é o único arquivo que captura `Exception` ou
  `RuntimeException` e usa o `catch` de `Flow`. Os wrappers são `onBoundary` e `onDatabase` (agregam
  em `ApplicationError.Unknown`), `asDatabaseFlowResult()`, `maskFailure` (mascara com fallback) e
  `onSerializationRead` (converte em `CorruptionException`, contrato do `Serializer` do DataStore).
  O wrapper novo delega ao protocolo da borda.
- **`ExceptionLogger.log(e)`** (`core/infra/adapters/`) só roda em `infra/`. É um `object` sem estado
  mutável que resolve um `ExceptionLoggerBackend` no Koin (`LogcatExceptionLoggerBackend` no
  flavor dev, `CrashlyticsExceptionLoggerBackend` no prod) e cai em `NoOpExceptionLoggerBackend` sem
  Koin, como nos testes JVM. O teste não verifica o log.
- **Log de depuração:** `Log.*` e `println` só como corpo de `if (BuildConfig.DEBUG)`. O código de
  produção não usa `printStackTrace`, `print`, `System.out` nem `System.err`.
- **`try`, `runCatching` e `.catch`** não aparecem em `domain/`, `application/` nem no arquivo do
  `@Dao`. `presentation/` captura só o subtipo específico.

## Crash e falha irrecuperável

- **Só `infra/` crasha:** `throw`, `require`, `check`, `requireNotNull`, `checkNotNull`, `error` e
  `TODO` ficam nela. `!!` não existe em lugar nenhum, nem em teste.
- **`runCatching`, `mapCatching` e `recoverCatching` não existem**, porque capturam `Throwable`
  (inclusive `CancellationException`). `catch` não captura `Throwable`, tipo terminado em `Error`,
  `SecurityException` nem `GeneralSecurityException`.
- **O wrapper de borda relança as fatais** por `Exception.isFatal()`: `SecurityException` e
  `GeneralSecurityException`, exceto `KeyPermanentlyInvalidatedException`, que é evento esperado
  (recrie a chave e exija novo login). Quem embrulha a exceção de biblioteca (`CryptoUtils`) preserva
  o tipo original para a checagem funcionar.
