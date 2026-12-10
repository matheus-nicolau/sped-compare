# SPED Compare

Aplicativo desktop (Java 25 + JavaFX) que confere o **SPED Fiscal (EFD ICMS/IPI)** contra os **relatórios de Entradas e Saídas (.xls)** do sistema contábil. Ele aponta, nota a nota, divergências de CFOP, de valor do ICMS e de valor total, além das notas ausentes em um dos lados.

É distribuído como instalador `.exe` para Windows, com o runtime Java embutido.

## Funcionalidades

- **Carregamento de arquivos:** SPED Fiscal (`.txt`, obrigatório) e ao menos um dos relatórios, Entradas e/ou Saídas (`.xls`). Aceita seleção ou arrastar e soltar. O processamento roda em segundo plano.
- **Notas do SPED:** lista todas as notas (C100 e D100) com operação, documento, número, série, data, participante, CFOP, valor total, ICMS e situação. As colunas podem ser ordenadas.
- **Busca:** um único campo filtra por CFOP, valor (`1.234,56`, `1234,56` ou `1234.56`), número, participante, descrição de item ou informações complementares, sem diferenciar acentos nem maiúsculas.
- **Detalhe da nota** (duplo clique): cabeçalho, itens (C170), resumo por CFOP (C190/D190), informações complementares e observações (C110/C195/D195) e as linhas originais do SPED.
- **Comparações** (barra lateral), em duas colunas `[SPED] | [Relatório]`, divididas em ENTRADA e SAÍDA:

  | Comparação | SPED | Relatório |
  |---|---|---|
  | CFOP | CFOPs dos registros C190/D190 | CFOPs das linhas da nota |
  | Valor ICMS | `VL_ICMS` do C100/D100 | soma de "Valor" nas linhas com Tipo = ICMS |
  | Valor TOTAL | `VL_DOC` do C100/D100 | soma de "Valor Contábil" |
  | Notas Ausentes | nota existe no SPED? | nota existe no relatório? |

  Cada nota recebe um status:

  | Status | Cor | Quando |
  |---|---|---|
  | OK | verde | o critério confere (tolerância de R$ 0,01 nos valores) |
  | Divergente | vermelho | a nota existe nos dois lados, mas o critério não confere |
  | Ausente | vermelho | a nota existe só no SPED ou só no relatório |
  | Cancelada | cinza | COD_SIT 02/03/04/05 no SPED; não entra nas comparações |

  Se só um relatório for carregado, apenas as notas daquela operação são comparadas e só a seção correspondente aparece.

## Regras de leitura

**SPED Fiscal**
- Codificação ISO-8859-1, registros no formato `|REG|campo|...|`.
- A leitura para no registro `9999`; depois dele vem a assinatura digital, que é binária.
- Registros usados: 0000, 0150, 0200, 0450, 0460, C100 (+ C110, C170, C190, C195) e D100 (+ D190, D195).

**Relatórios `.xls`**
- Os arquivos gerados pelo sistema contábil são BIFF8 fora do padrão, e o `HSSFWorkbook` do Apache POI não encontra a planilha neles. Por isso o `BiffXlsReader` percorre os registros do arquivo em sequência, usando o POI em baixo nível.
- As colunas são localizadas pelo **nome do cabeçalho**, porque mudam de posição entre Entradas e Saídas.
- Cabeçalhos repetidos a cada página, linhas "Total Dia" e subtotais são descartados.
- Linhas de continuação (SUBTRI, ICMSA etc.) são anexadas à nota anterior.
- Uma nota com várias linhas (uma por CFOP) é agrupada.
- Só entram as notas dentro do período do SPED (registro 0000). O relatório de saídas pode trazer vários anos.

**Casamento das notas**
- A chave é operação + número + série, ambos sem zeros à esquerda.
- Nas entradas, a chave inclui também o CNPJ/CPF do participante.
- Se a chave completa não casar e houver um único candidato com mesma operação, número e série, ele é usado.

## Fluxograma

```mermaid
flowchart TD
    A([Início: abrir SPED Compare]) --> B["Tela de carregamento"]
    B --> B1["SPED Fiscal .txt<br/>obrigatório"]
    B --> B2["Relatório de Entradas .xls<br/>opcional"]
    B --> B3["Relatório de Saídas .xls<br/>opcional"]
    B1 & B2 & B3 --> V{"Validação<br/>SPED + ao menos um relatório,<br/>registro 0000 presente,<br/>cabeçalho do relatório encontrado"}
    V -- inválido --> E1["Mensagem de erro<br/>e volta ao carregamento"] --> B
    V -- ok --> P["Processamento em segundo plano<br/>javafx.concurrent.Task"]

    subgraph PARSE [Leitura]
        direction TB
        P1["SpedParser<br/>lê até o 9999, ignora a assinatura<br/>0000, 0150, 0200, C100/C110/C170/C190/C195,<br/>D100/D190/D195"]
        P2["XlsReportParser: Entradas<br/>BiffXlsReader, colunas pelo cabeçalho"]
        P3["XlsReportParser: Saídas<br/>mesmo parser, layout diferente"]
        P2 --> L["Limpeza do relatório<br/>descarta cabeçalhos repetidos,<br/>Total Dia e subtotais;<br/>junta linhas de continuação"]
        P3 --> L
        P1 --> PER["Período do SPED<br/>0000 DT_INI e DT_FIN"]
        PER --> F["Filtra o relatório pela data<br/>dentro do período"]
        L --> F
    end

    P --> P1
    P -- se informado --> P2
    P -- se informado --> P3
    F --> REC["Reconciler<br/>só operações com relatório carregado<br/>chave: operação + número + série<br/>+ CNPJ nas entradas"]
    P1 --> REC

    REC --> M["Tela principal<br/>lista de todas as notas do SPED"]
    M --> S["Busca: CFOP, valor, número,<br/>participante ou descrição"]
    S --> M
    M -- duplo clique --> DET["Detalhe da nota<br/>C100 + C110 + C170 + C190 + C195<br/>ou D100 + D190 + D195"]
    DET --> M

    M --> SB{"Sidebar: comparações"}
    SB --> C1["CFOP<br/>CFOPs do C190/D190 = CFOPs do relatório"]
    SB --> C2["Valor ICMS<br/>VL_ICMS = soma de Valor onde Tipo = ICMS"]
    SB --> C3["Valor TOTAL<br/>VL_DOC = soma de Valor Contábil"]
    SB --> C4["Notas Ausentes<br/>a nota existe nos dois lados?"]

    C1 & C2 & C3 & C4 --> CL{"Status por nota"}
    CL --> OK["OK: verde"]
    CL --> DV["Divergente: vermelho"]
    CL --> AU["Ausente: vermelho"]
    CL --> CA["Cancelada: cinza<br/>COD_SIT 02/03/04/05, não compara"]

    OK & DV & AU & CA --> R["Resultado em tela<br/>colunas SPED | Relatório<br/>seções ENTRADA e/ou SAÍDA"]
    R --> SB
    R --> Z([Fim])
```

## Tecnologias

| Item | Versão |
|---|---|
| Java | 25 (compila com `release 25`) |
| JavaFX | 25 (`javafx-controls`) |
| Apache POI | 5.4.1 (leitura BIFF em baixo nível) |
| JUnit | 5.12 |
| Maven | 3.9.16 (via wrapper `mvnw`) |

## Estrutura

```
src/main/java/sped/compare
├── app/        Launcher (main), SpedCompareApp, FileLoader, Session
├── domain/     Invoice, InvoiceItem, AnalyticalSummary, Participant, Product, SpedFile,
│               ReportInvoice, ReportRow, ReportTax, ReportFile, Operation
├── parser/
│   ├── sped/   SpedParser
│   └── xls/    BiffXlsReader, Sheet, XlsReportParser
├── compare/    InvoiceKey, InvoicePair, Reconciler, ComparisonStatus, Comparison,
│               CfopComparison, IcmsComparison, TotalAmountComparison, MissingInvoicesComparison
├── search/     InvoiceFilter
├── ui/         MainView, SidebarView, LoadingView, InvoicesView, InvoiceDetailView,
│               ComparisonView, Columns
└── util/       Numbers, Dates, TextUtils
src/main/resources/sped/compare/ui/app.css
```

Parsers, conciliação e busca não dependem de JavaFX e são cobertos por testes. As telas são montadas em código, sem FXML.

## Como executar

Pré-requisito: JDK 25 ou superior. O Maven é baixado pelo wrapper.

```bash
./mvnw javafx:run
```

No Windows, use `mvnw.cmd javafx:run`.

## Testes

```bash
./mvnw test
```

Os testes de regressão usam arquivos reais (SPED + `Entradas.xls` + `Saídas.xls`). Eles não ficam no repositório, porque contêm dados fiscais, e só rodam quando a pasta é informada:

```bash
./mvnw test -Dsped.fixtures=/caminho/para/a/pasta
```

O arquivo SPED da pasta deve começar com `SpedEFD`.

## Gerar o instalador `.exe` (Windows)

O `jpackage` só gera `.exe` no próprio Windows.

Pré-requisitos:
- JDK 25, que já traz o `jpackage`;
- [WiX Toolset](https://wixtoolset.org/) no PATH;
- Git.

```powershell
git clone <repo> sped-compare
cd sped-compare
powershell -ExecutionPolicy Bypass -File .\build-windows.ps1
```

O script `build-windows.ps1`:
1. roda `mvnw clean package`, que executa os testes e gera `target\libs` com o jar e as dependências;
2. chama o `jpackage`, que cria `target\installer\SPED Compare-1.0.0.exe` com atalho no menu Iniciar e na área de trabalho.

Se existir `src\main\resources\icon.ico`, ele é usado como ícone do aplicativo.
