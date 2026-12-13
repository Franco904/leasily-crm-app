# Testes de ViewModel — complemento do projeto

Complementa a diretriz base `tests` (seção "Apresentação") com o que é de Android/Kotlin e deste
projeto.

## Escopo

Testes de ViewModel em `app/src/test/` — executam na JVM, sem device. Verificam estados emitidos por
`StateFlow`, eventos emitidos pelo `Channel` de `UiEvent` e as chamadas às dependências após
interações do Corretor.

Padrões comuns a todos os níveis de teste: ver [0002-all-tests.md](0002-all-tests.md). Estrutura
`@Nested`, framework e mocks: ver [0003-unit-tests.md](0003-unit-tests.md).

---

## 1. Anotação obrigatória

A classe de teste deve usar `@ViewModelTest` de `testUtils/annotations/`, que aplica
`@ExtendWith(MainDispatcherExtension::class)` e troca `Dispatchers.Main` pelo
`UnconfinedTestDispatcher`.

---

## 2. O que verificar

- **Eventos (`uiEvents`):** via Turbine, `uiEvents.test { awaitItem() }`.
- **Estado (`uiState`):** o `.value` do `StateFlow` é determinístico por causa do
  `UnconfinedTestDispatcher`. A sequência `Loading` → `Loaded` pede Turbine. Leitura de `Flow` e
  coletores: ver [0002](0002-all-tests.md) §2.2.
- **Chamadas às dependências:** `coVerify { useCaseMock(...) }`.
