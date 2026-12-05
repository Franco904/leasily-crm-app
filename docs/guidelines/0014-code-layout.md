# Layout de código

O leitor deve entender o trecho sem abrir a declaração do que ele chama.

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

O `make format` insere as linhas, e o teste do módulo `:codeLayout` reprova o que faltar. A
verificação é determinística só em Kotlin (`.kt`): em Python, a regra fica com o revisor, e os
`.kts` ficam fora.
