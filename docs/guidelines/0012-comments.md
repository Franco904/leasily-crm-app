# Comentários — complemento do projeto

Complementa a diretriz base `comments` com o que é de Kotlin e deste projeto.

- **Comentário de interface:** é o KDoc, logo acima da declaração pública. A função de produção que
  chama `logMasked` ou `maskFailure` e não é `private` nem `protected` tem KDoc, para declarar a
  degradação ao chamador (`0011-error-handling.md`). A declaração `private` ou `protected` não tem
  KDoc.
- **`//` e `/* */` não substituem o KDoc:** não vêm logo acima de classe, interface, objeto, função,
  `package` ou `import`.
- **Sem número de issue:** o comentário versionado não cita `#<número>` (até cinco dígitos) nem
  `issues/<número>`, inclusive de projeto de terceiro. Vale para Kotlin, Python, shell, batch, SQL,
  XML, YAML, `Makefile` e arquivo de configuração; o Markdown é prosa e fica fora.
- **Sem TODO:** o comentário versionado não tem `TODO`, `FIXME`, `HACK` nem `XXX` fora de crases
  (entre crases é o nome de uma API), e o Kotlin não usa `TODO` em camada nenhuma.
- **Sem código comentado:** a linha de `//` ou `/* */` não tem forma de código (`val x =`, `fun f(`,
  `if (`, `for (`, `while (`, `when {`, `return x`, `import a.b`, `@Anotacao` ou só fechamentos como
  `}` e `)`).
- **Comentário de implementação, exemplo local:** o `@Transaction` que grava o Imóvel e a linha de
  outbox das fotos explica no corpo por que as duas escritas estão na mesma transação (ADR-0003).
