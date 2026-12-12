# Design de interfaces — complemento do projeto

Complementa a diretriz base `interface-design` com o que é de Kotlin e deste projeto.

- **`interface` do Kotlin:** a que não é `sealed` nem `@Dao` tem 2+ implementações em qualquer
  source set (classe, objeto ou `object :` anônimo; o fake de teste conta). Com menos, ela vira
  classe concreta. `*Impl` não existe em nenhuma camada.
- **Mock parcial:** o teste não usa `spyk`, `@SpyK`, `callOriginal` nem `originalCall`.
- **Estado compartilhado:** `object`, `companion object`, `enum class` e o topo do arquivo não
  guardam `var`, `MutableState`, coleção mutável nem objeto anônimo com `var`. A propriedade de
  extensão fica fora, porque não guarda valor. O estado compartilhado mora numa instância criada no
  composition root.
- **Teste da exclusão:** o UseCase raso entre o ViewModel e o DAO é pass-through
  (`0007-application-use-cases.md`).
