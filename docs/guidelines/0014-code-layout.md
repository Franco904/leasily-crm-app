# Layout de código

O leitor deve entender o trecho sem abrir a declaração do que ele chama.

## Argumento nomeado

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
