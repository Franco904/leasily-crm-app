# Leasily CRM — Subdomínios

Classificação dos subdomínios do aplicativo pelo valor de negócio que entregam. A classificação define
quanto investir em modelagem e o padrão da lógica de negócio de cada um. Os módulos de cada contexto
delimitado estão na tabela de "Estrutura do Projeto" do `README.md`.

- **Principal (Core):** diferencial competitivo, com as regras de negócio mais complexas e exclusivas.
  Recebe o maior investimento em modelagem.
- **Suporte (Supporting):** necessário para o produto funcionar, sem ser o diferencial. Padrões
  simples bastam.
- **Genérico (Generic):** resolvido por biblioteca de mercado. O código interno só a encapsula num
  Adapter, para permitir a troca.

## Classificação

| Subdomínio                          | Classificação | Contextos delimitados | Observação                                                                                                                                                                                 |
|-------------------------------------|---------------|-----------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Gestão de Clientes e Atendimento    | Principal     | Clientes, Atendimento | A transição de estado Lead/Hóspede/Hóspede antigo e o matching de Imóveis com as preferências de procura são as regras mais exclusivas do produto                                          |
| Gestão de Períodos Ocupados         | Principal     | Períodos Ocupados     | Do cadastro ao check-out, com prevenção de overbooking, movimentações financeiras e notificações de check-in/check-out                                                                      |
| Relatórios Analíticos               | Suporte       | Relatórios Analíticos | Próximo do Core, porque a ausência de analytics é a principal lacuna dos concorrentes. Deve subir para Core se o cômputo de KPIs acumular complexidade real                                 |
| Gestão de Imóveis                   | Suporte       | Imóveis               | CRUD com estrutura de atributos rica (físicos, condomínio, financeiro por imóvel)                                                                                                          |
| Gestão de Proprietários             | Suporte       | Proprietários         | Gestão de contatos; CRUD simples                                                                                                                                                           |
| Autenticação e Login                | Suporte       | Autenticação          | O perfil profissional (Creci) é configurado separadamente do login                                                                                                                         |
| Sincronização Offline-First         | Suporte       | Sincronização         | Lazy Writes com espera exponencial; a sessão única por Corretor elimina conflitos. Não tem módulo dedicado: é distribuída nos módulos de cadastro                                          |
| Criptografia local de token         | Genérico      | Autenticação          | —                                                                                                                                                                                          |
| Armazenamento de mídia remota       | Genérico      | Compartilhado         | —                                                                                                                                                                                          |
| Log e monitoramento de falhas       | Genérico      | Compartilhado         | —                                                                                                                                                                                          |
| Analytics de uso                    | Genérico      | Compartilhado         | —                                                                                                                                                                                          |

As bibliotecas do subdomínio Genérico estão declaradas em `gradle/libs.versions.toml`.

## Padrão da lógica de negócio

| Classificação | Padrão                                            | Como aplicar                                                                                                                                                                |
|---------------|---------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Principal** | **Modelo de Domínio**                             | Entidades ricas com comportamento, Value Objects com invariantes, erros tipados via `AppResult` + `DomainError`/`ValidationErrors` e casos de uso que orquestram agregados  |
| **Suporte**   | **Script de Transação** ou Modelo de Domínio leve | Com ramificação de negócio relevante, Modelo de Domínio; com recuperação e persistência direta, Script de Transação                                                         |
| **Genérico**  | **Nenhum** — delegar à biblioteca                 | Um Adapter encapsula a biblioteca                                                                                                                                           |

Quando o código e a classificação divergirem, o código prevalece: o agente deve sinalizar ao dev a
revisão da classificação (Suporte com lógica de estado relevante, Genérico com lógica própria
crescendo).
