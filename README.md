# 🌐 Plataforma de Diagnóstico e Monitoramento de Redes utilizando Grafos

<p align="center">
  <strong>Uma plataforma para descoberta, representação, monitoramento e diagnóstico de infraestruturas de redes de computadores utilizando estruturas de dados e algoritmos em grafos.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17%2B-orange?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17+"/>
  <img src="https://img.shields.io/badge/Interface-Java%20Swing-blue?style=for-the-badge" alt="Java Swing"/>
  <img src="https://img.shields.io/badge/Status-Em%20desenvolvimento-yellow?style=for-the-badge" alt="Em desenvolvimento"/>
  <img src="https://img.shields.io/badge/Projeto-Acadêmico-purple?style=for-the-badge" alt="Projeto acadêmico"/>
</p>

---

## 📖 Sumário

- [Sobre o Projeto](#-sobre-o-projeto)
- [Problema e Motivação](#-problema-e-motivação)
- [Objetivos e Diferenciais](#-objetivos-e-diferenciais)
- [Funcionalidades](#-funcionalidades)
- [Tecnologias e Estruturas de Dados](#-tecnologias-e-estruturas-de-dados)
- [Roadmap de Desenvolvimento](#-roadmap-de-desenvolvimento)
- [Arquitetura do Projeto](#-arquitetura-do-projeto)
- [Como Executar](#-como-executar)
- [Equipe](#-equipe)

---

## 🎯 Sobre o Projeto

O projeto consiste no desenvolvimento de uma **plataforma de diagnóstico e monitoramento de redes de computadores**, utilizando grafos dinâmicos e rotulados para representar a infraestrutura de uma rede.

A aplicação permite descobrir equipamentos, estabelecer conexões entre dispositivos, visualizar a topologia e acompanhar o estado dos elementos que compõem a infraestrutura.

A proposta também contempla a utilização de algoritmos clássicos de grafos para identificar falhas, analisar dependências, calcular rotas e detectar pontos críticos da rede.

### 🔬 Questão de Pesquisa

> Como estruturas de dados baseadas em grafos podem melhorar a identificação de falhas e a análise de dependências em infraestruturas de redes de computadores?

---

## 💡 Problema e Motivação

Instituições, universidades, provedores de internet e empresas dependem de infraestruturas compostas por diversos dispositivos interconectados, como:

- Roteadores;
- Switches;
- Servidores;
- Firewalls;
- Pontos de acesso.

À medida que essas infraestruturas crescem, identificar falhas, gargalos, interrupções e dependências entre equipamentos torna-se uma tarefa cada vez mais complexa.

A dispersão das informações e a dificuldade de visualizar as relações entre os dispositivos podem comprometer o diagnóstico e aumentar o tempo necessário para solucionar problemas.

**Nossa proposta:** utilizar a teoria dos grafos para transformar a infraestrutura de rede em uma representação estruturada, visual e analisável computacionalmente.

---

## 🚀 Objetivos e Diferenciais

O principal objetivo é desenvolver uma ferramenta capaz de representar e analisar redes de computadores de maneira dinâmica, facilitando a identificação de problemas e a compreensão da infraestrutura.

### Principais diferenciais

| Diferencial | Descrição |
|:---|:---|
| 🔄 Atualização incremental | Atualização dos estados dos nós e enlaces sem reconstruir toda a topologia. |
| 🔍 Descoberta de equipamentos | Identificação de dispositivos por diferentes métodos de descoberta. |
| 🕸️ Representação por grafos | Modelagem da infraestrutura por vértices e arestas rotuladas e ponderadas. |
| ⚠️ Análise de impacto | Identificação de equipamentos e setores afetados por falhas. |
| 📊 Diagnóstico inteligente | Aplicação de algoritmos para encontrar caminhos, conexões e pontos críticos. |
| 🖥️ Visualização interativa | Representação gráfica da topologia e dos estados dos equipamentos. |

---

## ⚙️ Funcionalidades

### Implementadas

- [x] Cadastro e gerenciamento de equipamentos.
- [x] Representação dos equipamentos como vértices do grafo.
- [x] Representação dos enlaces como arestas rotuladas e ponderadas.
- [x] Implementação própria de Tabela Hash.
- [x] Implementação própria de Min-Heap.
- [x] Gerenciamento dinâmico da topologia.
- [x] Descoberta simulada de equipamentos.
- [x] Descoberta de dispositivos na rede local.
- [x] Importação de equipamentos por arquivo CSV.
- [x] Simulação de descoberta de vizinhança (LLDP/CDP).
- [x] Visualização gráfica interativa da topologia.
- [x] Identificação visual de equipamentos e enlaces inativos.
- [x] Percurso BFS e identificação de componentes conexos considerando equipamentos disponíveis e enlaces ativos.
- [x] Interrupção e restauração de enlaces pela interface, com atualização do diagnóstico.
- [x] Desativação e reativação de equipamentos pela interface, com atualização dos enlaces e grupos.
- [x] Detecção automática de pontos únicos de falha após cada alteração da topologia.
- [x] Análise de equipamentos e setores sem acesso a uma referência selecionável.
- [x] Histórico persistente de falhas, restaurações, cadastros e remoções, com afetados e recuperados.

### Planejadas

- [ ] Implementação de DFS (BFS já implementado).
- [ ] Implementação do algoritmo de Dijkstra.
- [ ] Cálculo de centralidade de intermediação (*Betweenness Centrality*).
- [ ] Detecção de ciclos e redundância.
- [ ] Comparação entre listas e matrizes de adjacência.

---

## 🧠 Tecnologias e Estruturas de Dados

### Tecnologias utilizadas

| Tecnologia | Aplicação |
|:---|:---|
| Java 17+ | Linguagem principal do projeto. |
| Java Swing | Construção da interface gráfica. |
| Graphics2D | Renderização da topologia. |
| InetAddress | Descoberta de dispositivos na rede local. |
| Collections Framework | Estruturas auxiliares de gerenciamento. |

### Estruturas de dados implementadas

**Tabela Hash (`TabelaHash<K, V>`)**

Estrutura responsável pelo armazenamento e pela consulta eficiente de equipamentos através de identificadores únicos.

- Busca e inserção com complexidade média O(1).
- Organização dos equipamentos por identificador.
- Utilizada no gerenciamento da infraestrutura.

**Min-Heap (`MinHeap<T>`)**

Fila de prioridade binária utilizada para organizar equipamentos e eventos de acordo com sua prioridade.

- Inserção com complexidade O(log n).
- Remoção do elemento prioritário com complexidade O(log n).
- Auxilia no gerenciamento de eventos críticos.

**Grafo por Lista de Adjacências**

Representação da topologia através de listas de conexões associadas a cada equipamento.

Cada vértice representa um equipamento, enquanto cada aresta representa um enlace de comunicação.

Os enlaces armazenam informações como:

- Latência (ms);
- Largura de banda (Mbps);
- Estado do enlace (ativo/inativo).

---

## 📍 Roadmap de Desenvolvimento

O desenvolvimento está organizado em etapas, permitindo a evolução gradual da plataforma.

### Entrega 1 - Modelagem, Descoberta e Topologia

<sub><strong>STATUS: CONCLUÍDA</strong></sub>

- [x] Modelagem dos equipamentos e enlaces.
- [x] Implementação da Tabela Hash.
- [x] Implementação da Min-Heap.
- [x] Gerenciamento dinâmico da rede.
- [x] Descoberta de equipamentos.
- [x] Representação da topologia por lista de adjacências.
- [x] Interface gráfica interativa.

### Entrega 2 - Algoritmos e Diagnóstico

<sub><strong>STATUS: EM DESENVOLVIMENTO</strong></sub>

- [ ] Suporte a grafos direcionados e não direcionados.
- [ ] Implementação de matriz de adjacência.
- [ ] Implementação de DFS (BFS já implementado).
- [ ] Implementação de Dijkstra.
- [x] Identificação de componentes conexos.
- [x] Detecção de pontos únicos de falha.
- [ ] Análise de centralidade.
- [ ] Detecção de ciclos e redundância.

### Entrega 3 - Simulação e Monitoramento Avançado

<sub><strong>STATUS: EM DESENVOLVIMENTO</strong></sub>

- [x] Simulação de falhas em equipamentos.
- [x] Simulação de interrupções em enlaces.
- [x] Propagação e visualização do impacto das falhas.
- [x] Identificação automática de setores afetados.
- [x] Histórico de alterações da infraestrutura.
- [x] Painel com diagnóstico, impacto e histórico.

---

## 🏗️ Arquitetura do Projeto

A aplicação está organizada em três pacotes principais, separando as responsabilidades de domínio, estruturas de dados e interface gráfica.

```text
ProjetoRedes/
│
├── src/
│   │
│   ├── Main.java
│   │
│   ├── dominio/
│   │   ├── AnaliseImpacto.java
│   │   ├── DescobertaRede.java
│   │   ├── Enlace.java
│   │   ├── Equipamento.java
│   │   ├── HistoricoRede.java
│   │   ├── Rede.java
│   │   ├── Status.java
│   │   └── TipoEquipamento.java
│   │
│   ├── estruturas/
│   │   ├── MinHeap.java
│   │   └── TabelaHash.java
│   │
│   └── ui/
│       └── VisualizadorTopologia.java
│
├── tests/
│   ├── AnaliseConectividadeTest.java
│   ├── ImpactoHistoricoTest.java
│   └── PontosUnicosDeFalhaTest.java
│
└── README.md
```

### Responsabilidade dos pacotes

| Pacote | Responsabilidade |
|:---|:---|
| `dominio` | Modelagem dos equipamentos, enlaces, descoberta e gerenciamento da rede. |
| `estruturas` | Implementações próprias das estruturas de dados utilizadas. |
| `ui` | Interface gráfica e visualização interativa da topologia. |
| `Main.java` | Ponto de entrada e demonstração do funcionamento da aplicação. |

### Principais classes

| Classe | Descrição |
|:---|:---|
| `Equipamento` | Representa os vértices da topologia. |
| `Enlace` | Representa as conexões entre equipamentos. |
| `Rede` | Gerencia a topologia e integra as estruturas de dados. |
| `DescobertaRede` | Realiza a descoberta de equipamentos e enlaces. |
| `TabelaHash` | Implementação própria de uma tabela de dispersão. |
| `MinHeap` | Implementação própria de uma fila de prioridade. |
| `VisualizadorTopologia` | Exibe graficamente a infraestrutura. |

---

## 💻 Como Executar

### Pré-requisitos

Antes de executar o projeto, certifique-se de possuir:

- **JDK 17 ou superior**;
- IDE de sua preferência (opcional);
- Terminal PowerShell, CMD ou Bash.

### 1. Clone o repositório

```bash
git clone https://github.com/Rafael-Damasceno/ProjetoRedes.git
```

### 2. Acesse a pasta do projeto

```bash
cd ProjetoRedes
```

### 3. Compile a aplicação

Na raiz do projeto, execute:

```bash
javac -d bin src/estruturas/*.java src/dominio/*.java src/ui/*.java src/Main.java
```

No PowerShell, use:

```powershell
New-Item -ItemType Directory -Path bin -Force | Out-Null
javac -d bin (Get-ChildItem src -Recurse -Filter *.java).FullName
```

### 4. Execute o programa

```bash
java -cp bin Main
```

Na janela, selecione um enlace e clique em **Interromper / restaurar enlace**. O painel à direita mostra os componentes conexos calculados por BFS. Para observar a separação da rede simulada, interrompa `RTR-01 ↔ SW-06`: `SW-06` e `AP-04` formam um segundo grupo. Clique novamente para restaurar.

Para simular a falha de um equipamento, selecione um nó e clique em **Desativar / reativar nó**. O nó fica vermelho, seus enlaces deixam de operar e o painel recalcula os grupos. Por exemplo, desativar `SW-06` isola `AP-04`; clique novamente para restaurar o estado anterior do nó.

### Como funciona a análise de impacto

Selecione uma **referência de acesso** na parte superior da janela. O padrão da rede simulada é `RTR-01`. O programa usa BFS para descobrir quais equipamentos ainda conseguem alcançá-la pelos enlaces operacionais. Os demais, inclusive equipamentos offline, são listados como **sem acesso**, junto com seus setores. Um contorno roxo marca esses equipamentos no mapa.

Ao desativar `SW-06`, `AP-04` perde acesso a `RTR-01`; o painel mostra `AP-04` e `SW-06` como afetados e o `Setor B` como setor afetado. Se a referência escolhida ficar offline, todos os equipamentos ficam sem acesso a ela.

A aba **Histórico** registra falhas, restaurações e alterações de cadastro e topologia com data, hora, equipamentos que **acabaram de perder acesso**, setores correspondentes e equipamentos recuperados. A descoberta inicial da rede simulada ocorre antes da escolha da referência e não gera eventos de cadastro. O arquivo `data/historico.txt` é mantido entre execuções locais e não é enviado ao GitHub. A topologia simulada é recriada ao abrir o programa; o histórico guarda os eventos anteriores.

### Como são encontrados os pontos únicos de falha

1. O programa usa BFS para contar os grupos conectados pelos enlaces ativos.
2. Para cada equipamento disponível, calcula novamente os grupos **como se aquele nó fosse removido**. A rede exibida não é modificada durante esse cálculo.
3. Se a remoção aumentar o número de grupos, o equipamento é um ponto único de falha.

Na topologia inicial, `RTR-01` e `SW-06` são pontos únicos de falha. Eles aparecem com contorno amarelo e são listados no painel lateral. A análise é refeita automaticamente quando um nó ou enlace é desativado ou restaurado. Esse método é simples de explicar e adequado à topologia de demonstração; para redes muito grandes, um algoritmo de pontos de articulação por DFS seria mais eficiente.

### Testar a análise de conectividade

Após compilar a aplicação:

```bash
javac -cp bin -d bin tests/AnaliseConectividadeTest.java tests/PontosUnicosDeFalhaTest.java tests/ImpactoHistoricoTest.java
java -cp bin AnaliseConectividadeTest
java -cp bin PontosUnicosDeFalhaTest
java -cp bin ImpactoHistoricoTest
```

### Executando pelo VS Code

1. Abra a pasta `ProjetoRedes` no VS Code.
2. Certifique-se de possuir a extensão **Extension Pack for Java** instalada.
3. Abra o arquivo `src/Main.java`.
4. Clique em **Run** ou pressione `F5`.

---

## 👥 Equipe

Projeto desenvolvido por:

| Integrante |
|:---|
| Ananda |
| João Vitor Gomes |
| Pedro Amorim |
| Rafael Damasceno |
| Samir |

---

<p align="center">
  <strong>Projeto acadêmico - Estruturas de Dados e Teoria dos Grafos</strong>
  <br/>
  Desenvolvido com ☕ e Java.
</p>
