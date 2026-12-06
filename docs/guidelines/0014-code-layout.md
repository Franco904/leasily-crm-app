# Layout de código

O leitor deve entender o trecho sem abrir a declaração do que ele chama.

As regras deste documento valem para o `.kt`.

## Formatador ligado

Arquivos `.kt` não devem desligar o formatador: nem pelo comentário `@formatter:off`, nem por
`@Suppress` ou `@SuppressWarnings` com argumento iniciado por `ktlint` ou com um nome de inspeção
da IDE que o ktlint aceita (`UnusedImport`, `RemoveCurlyBracesFromTemplate`). Em `main`, as demais
supressões são permitidas; no teste, nenhuma ([0002](0002-all-tests.md#22-framework)).

## Argumentos nomeados

O chamador deve nomear o argumento. Só a variável com o mesmo nome do parâmetro dispensa o nome:
literal, expressão e variável de outro nome pedem `parâmetro = valor`.

```kotlin
fun createSut(imovelId: String, isEditing: Boolean, today: LocalDate)

// BOM: `imovelId` já diz o parâmetro
createSut(imovelId, isEditing = true, today = clock.today())

// RUIM: o leitor precisa da assinatura para saber o que é `true`
createSut(imovelId, true, clock.today())
```

A regra não alcança o que o Kotlin não deixa nomear (método ou construtor Java, chamada de valor de
tipo função, operador e notação infix) nem `vararg` e lambda fora dos parênteses.

Só o revisor verifica: argumento sem nome no diff é `[should fix]`. O código que o diff não toca não
deve ser migrado.

## Blocos

Mais de 3 instruções irmãs de uma linha não devem vir sem linha em branco entre elas: o autor deve
separá-las por intenção. Vale para todo bloco de código (função, lambda, `if`, laço, `init` etc.),
em produção e em teste. A instrução de várias linhas interrompe a contagem; o comentário não conta
nem interrompe.

```kotlin
// BOM: cada bloco tem uma intenção
fun registerEstadia(estadia: Estadia) {
    val period = estadia.period
    val imovelId = estadia.imovelId

    validate(imovelId, period)
    save(estadia)
    scheduleNotification(estadia)
}

// RUIM: cinco instruções coladas
fun registerEstadia(estadia: Estadia) {
    val period = estadia.period
    val imovelId = estadia.imovelId
    validate(imovelId, period)
    save(estadia)
    scheduleNotification(estadia)
}
```

A regra não engloba o corpo direto de um `apply`, que configura um único objeto. Quatro ou mais
instruções de várias linhas coladas ficam com o revisor.

Não há correção automática: onde quebrar é escolha de quem escreve.

## Saltos (jump statements)

Todo salto (`return`, `throw`, `continue`, `break`) que começa a linha, sozinho ou em `if (…) salto`
sem chaves, deve ter uma linha em branco acima e outra abaixo. Acima, `{` ou `->` no fim da linha
anterior a dispensa; abaixo, o `}` que é o próximo código. O comentário colado acima pertence ao
salto: a linha em branco vai acima dele. O comentário em linha própria não deve ficar entre o salto e
o `}`: ele deve ir acima do salto ou na linha dele.

```kotlin
// BOM: cada guarda se lê sozinha
fun validate(start: LocalDate, end: LocalDate) {
    if (start.isBefore(today)) return

    // O período de uma diária termina no dia seguinte
    if (!end.isAfter(start)) return

    save(start, end)
}

// RUIM: guardas coladas
fun validate(start: LocalDate, end: LocalDate) {
    if (start.isBefore(today)) return
    if (!end.isAfter(start)) return
    save(start, end)
}
```

A regra não engloba o salto no meio da linha (`?: return`, `else return`) nem o que é ramo de
`when` — esses são usos legítimos.

O `make format` insere as linhas.
