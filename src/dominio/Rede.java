package dominio;

import estruturas.MatrizAdjacencia;
import estruturas.MinHeap;
import estruturas.TabelaHash;
import dominio.Enlace;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.TreeSet;
import java.nio.file.Path;

public class Rede {
    private final String nome;
    private final boolean direcionado;
    private final TabelaHash<String, Equipamento> equipamentos;
    private final MinHeap<Equipamento> filaPrioridade;
    private final Set<Equipamento> naFila;
    private final Set<Equipamento> invalidos;

    // Estrutura de grafo para a topologia
    private final List<Enlace> enlaces;
    private final TabelaHash<String, List<Enlace>> adjacencias;
    private final HistoricoRede historico;
    private String referenciaId;

    public Rede(String nome) {
        this(nome, false, null);
    }

    public Rede(String nome, boolean direcionado) {
        this(nome, direcionado, null);
    }

    public Rede(String nome, Path arquivoHistorico) {
        this(nome, false, arquivoHistorico);
    }

    public Rede(String nome, boolean direcionado, Path arquivoHistorico) {
        this.nome = nome;
        this.direcionado = direcionado;
        this.equipamentos = new TabelaHash<>();
        this.filaPrioridade = new MinHeap<>();
        this.naFila = Collections.newSetFromMap(new IdentityHashMap<>());
        this.invalidos = Collections.newSetFromMap(new IdentityHashMap<>());
        this.enlaces = new ArrayList<>();
        this.adjacencias = new TabelaHash<>();
        this.historico = new HistoricoRede(arquivoHistorico);
    }

    public String getNome() {
        return nome;
    }

    public boolean isDirecionado() {
        return direcionado;
    }

    public void cadastrarEquipamento(Equipamento equipamento) {
        if (equipamento == null || equipamento.getId() == null) {
            throw new IllegalArgumentException("Equipamento e seu id nao podem ser nulos.");
        }

        Equipamento anterior = equipamentos.get(equipamento.getId());
        AnaliseImpacto antes = anterior == null && referenciaId != null ? analisarImpacto() : null;
        equipamentos.put(equipamento.getId(), equipamento);

        if (!adjacencias.containsKey(equipamento.getId())) {
            adjacencias.put(equipamento.getId(), new ArrayList<>());
        }

        if (anterior != null && anterior != equipamento && naFila.contains(anterior)) {
            invalidos.add(anterior);
        }

        if (!naFila.contains(equipamento)) {
            filaPrioridade.offer(equipamento);
            naFila.add(equipamento);
        } else {
            invalidos.remove(equipamento);
        }
        if (antes != null) {
            registrarMudanca("Equipamento " + equipamento.getId() + " cadastrado", antes);
        }
    }

    /**
     * Conecta dois equipamentos ja cadastrados na topologia da rede.
     */
    public void adicionarEnlace(String origemId, String destinoId,
                                double latenciaMs, double larguraBandaMbps, boolean ativo) {
        if (!equipamentos.containsKey(origemId) || !equipamentos.containsKey(destinoId)) {
            throw new IllegalArgumentException("Origem e destino devem estar cadastrados na rede.");
        }
        if (origemId.equals(destinoId)) {
            throw new IllegalArgumentException("Nao e permitido enlace de um equipamento para ele mesmo.");
        }

        Enlace novo = new Enlace(origemId, destinoId, latenciaMs, larguraBandaMbps, ativo);
        Enlace anterior = buscarEnlace(origemId, destinoId);
        if (novo.equals(anterior)) return;
        AnaliseImpacto antes = referenciaId == null ? null : analisarImpacto();
        substituirEnlace(novo);
        if (antes != null) {
            String seta = direcionado ? " → " : " ↔ ";
            registrarMudanca("Enlace " + origemId + seta + destinoId
                    + (anterior == null ? " cadastrado" : " atualizado"), antes);
        }
    }

    private void substituirEnlace(Enlace novo) {
        String origemId = novo.origem();
        String destinoId = novo.destino();
        enlaces.removeIf(e -> mesmoPar(e, origemId, destinoId));
        adjacencias.get(origemId).removeIf(e -> mesmoPar(e, origemId, destinoId));
        if (!direcionado) {
            adjacencias.get(destinoId).removeIf(e -> mesmoPar(e, origemId, destinoId));
        }

        enlaces.add(novo);
        adjacencias.get(origemId).add(novo);
        if (!direcionado) {
            adjacencias.get(destinoId).add(novo);
        }
    }

    private boolean mesmoPar(Enlace e, String a, String b) {
        if (direcionado) {
            return e.origem().equals(a) && e.destino().equals(b);
        }
        return (e.origem().equals(a) && e.destino().equals(b))
                || (e.origem().equals(b) && e.destino().equals(a));
    }

    public List<Enlace> listarEnlaces() {
        return Collections.unmodifiableList(enlaces);
    }

    public List<Enlace> obterEnlacesDoEquipamento(String id) {
        List<Enlace> lista = adjacencias.get(id);
        return lista == null ? List.of() : Collections.unmodifiableList(lista);
    }

    public Enlace buscarEnlace(String origemId, String destinoId) {
        for (Enlace enlace : enlaces) {
            if (mesmoPar(enlace, origemId, destinoId)) return enlace;
        }
        return null;
    }

    /** Altera um enlace existente sem mudar sua latencia ou largura de banda. */
    public boolean definirEstadoEnlace(String origemId, String destinoId, boolean ativo) {
        Enlace enlace = buscarEnlace(origemId, destinoId);
        if (enlace == null) return false;
        if (enlace.ativo() == ativo) return true;
        AnaliseImpacto antes = analisarImpacto();
        substituirEnlace(new Enlace(enlace.origem(), enlace.destino(),
                enlace.latenciaMs(), enlace.larguraBandaMbps(), ativo));
        String seta = direcionado ? " → " : " ↔ ";
        registrarMudanca("Enlace " + enlace.origem() + seta + enlace.destino()
                + (ativo ? " restaurado" : " interrompido"), antes);
        return true;
    }

    /** Atualiza o estado de um equipamento ja cadastrado. */
    public boolean definirStatusEquipamento(String id, Status status) {
        if (status == null) throw new IllegalArgumentException("Status nao pode ser nulo.");
        Equipamento equipamento = buscarEquipamento(id);
        if (equipamento == null) return false;
        Status anterior = equipamento.getStatus();
        if (anterior == status) return true;
        AnaliseImpacto antes = analisarImpacto();
        equipamento.setStatus(status);
        String descricao = status == Status.OFFLINE ? "Nó " + id + " desativado"
                : anterior == Status.OFFLINE ? "Nó " + id + " reativado"
                : "Status do nó " + id + " alterado para " + status;
        registrarMudanca(descricao, antes);
        return true;
    }

    /** Define de qual equipamento o acesso sera avaliado. */
    public void definirReferencia(String id) {
        if (buscarEquipamento(id) == null) {
            throw new IllegalArgumentException("Equipamento de referência inexistente: " + id);
        }
        referenciaId = id;
    }

    public String obterReferencia() {
        return referenciaId;
    }

    /** Lista equipamentos e setores sem caminho até a referência atual. */
    public AnaliseImpacto analisarImpacto() {
        if (referenciaId == null) {
            return new AnaliseImpacto(null, false, List.of(), List.of());
        }
        Set<String> acessiveis = new HashSet<>(percorrerEmLargura(referenciaId));
        List<String> semAcesso = new ArrayList<>();
        for (Equipamento equipamento : listarEquipamentos()) {
            if (!acessiveis.contains(equipamento.getId())) {
                semAcesso.add(equipamento.getId());
            }
        }
        Collections.sort(semAcesso);
        return new AnaliseImpacto(referenciaId, equipamentoDisponivel(referenciaId),
                semAcesso, setoresDos(semAcesso));
    }

    public List<String> listarHistorico() {
        return historico.listar();
    }

    private void registrarMudanca(String descricao, AnaliseImpacto antes) {
        AnaliseImpacto depois = analisarImpacto();
        Set<String> afetadosAntes = new HashSet<>(antes.equipamentosSemAcesso());
        Set<String> afetadosDepois = new HashSet<>(depois.equipamentosSemAcesso());
        List<String> novosAfetados = depois.equipamentosSemAcesso().stream()
                .filter(id -> !afetadosAntes.contains(id)).toList();
        List<String> recuperados = antes.equipamentosSemAcesso().stream()
                .filter(id -> buscarEquipamento(id) != null && !afetadosDepois.contains(id)).toList();
        String contexto = referenciaId == null ? "" : " (referência: " + referenciaId + ")";
        historico.registrar(descricao + contexto, novosAfetados,
                setoresDos(novosAfetados), recuperados);
    }

    private List<String> setoresDos(List<String> ids) {
        Set<String> setores = new TreeSet<>();
        for (String id : ids) {
            Equipamento equipamento = buscarEquipamento(id);
            if (equipamento != null && equipamento.getSetor() != null
                    && !equipamento.getSetor().isBlank()) {
                setores.add(equipamento.getSetor());
            }
        }
        return new ArrayList<>(setores);
    }

    /** Um enlace so funciona quando ele e seus dois extremos estao ativos. */
    public boolean enlaceOperacional(Enlace enlace) {
        return enlace != null && enlace.ativo()
                && equipamentoDisponivel(enlace.origem())
                && equipamentoDisponivel(enlace.destino());
    }

    /** Percorre por BFS somente equipamentos online/degradados e enlaces ativos. */
    public List<String> percorrerEmLargura(String origemId) {
        return percorrerEmLargura(origemId, null);
    }

    /** Percorre por DFS somente equipamentos online/degradados e enlaces ativos. */
    public List<String> percorrerEmProfundidade(String origemId) {
        if (!equipamentoDisponivel(origemId)) {
            return List.of();
        }
        Set<String> visitados = new HashSet<>();
        List<String> ordem = new ArrayList<>();
        dfs(origemId, visitados, ordem);
        return ordem;
    }

    private void dfs(String atual, Set<String> visitados, List<String> ordem) {
        visitados.add(atual);
        ordem.add(atual);

        List<String> vizinhos = new ArrayList<>();
        for (Enlace enlace : obterEnlacesDoEquipamento(atual)) {
            if (!enlaceOperacional(enlace)) continue;
            String vizinho = enlace.origem().equals(atual)
                    ? enlace.destino() : enlace.origem();
            if (equipamentoDisponivel(vizinho)) {
                vizinhos.add(vizinho);
            }
        }
        Collections.sort(vizinhos);

        for (String vizinho : vizinhos) {
            if (!visitados.contains(vizinho)) {
                dfs(vizinho, visitados, ordem);
            }
        }
    }

    /**
     * Calcula o caminho de menor latencia (ms) entre origemId e destinoId
     * utilizando o algoritmo de Dijkstra apoiado na MinHeap e TabelaHash proprias.
     */
    public CaminhoMinimo menorCaminho(String origemId, String destinoId) {
        if (!equipamentoDisponivel(origemId) || !equipamentoDisponivel(destinoId)) {
            return new CaminhoMinimo(origemId, destinoId, false, List.of(),
                    Double.POSITIVE_INFINITY, 0);
        }
        if (origemId.equals(destinoId)) {
            return new CaminhoMinimo(origemId, destinoId, true, List.of(origemId), 0.0, 0);
        }

        TabelaHash<String, Double> distancias = new TabelaHash<>();
        TabelaHash<String, String> anteriores = new TabelaHash<>();
        Set<String> finalizados = new HashSet<>();
        MinHeap<EstadoRota> fila = new MinHeap<>();

        for (Equipamento eq : listarEquipamentos()) {
            distancias.put(eq.getId(), Double.POSITIVE_INFINITY);
        }
        distancias.put(origemId, 0.0);
        fila.offer(new EstadoRota(origemId, 0.0));

        while (!fila.isEmpty()) {
            EstadoRota atual = fila.poll();
            if (!finalizados.add(atual.id)) continue;
            if (atual.id.equals(destinoId)) break;

            for (Enlace enlace : obterEnlacesDoEquipamento(atual.id)) {
                if (!enlaceOperacional(enlace)) continue;
                if (enlace.latenciaMs() < 0) {
                    throw new IllegalArgumentException("Dijkstra nao suporta latencia negativa.");
                }
                String vizinho = enlace.origem().equals(atual.id)
                        ? enlace.destino() : enlace.origem();
                if (!equipamentoDisponivel(vizinho) || finalizados.contains(vizinho)) continue;

                double novaDist = atual.custo + enlace.latenciaMs();
                Double distAtual = distancias.get(vizinho);
                if (distAtual != null && novaDist < distAtual) {
                    distancias.put(vizinho, novaDist);
                    anteriores.put(vizinho, atual.id);
                    fila.offer(new EstadoRota(vizinho, novaDist));
                }
            }
        }

        Double custoFinal = distancias.get(destinoId);
        if (custoFinal == null || Double.isInfinite(custoFinal)) {
            return new CaminhoMinimo(origemId, destinoId, false, List.of(),
                    Double.POSITIVE_INFINITY, 0);
        }

        List<String> caminho = new ArrayList<>();
        String passo = destinoId;
        while (passo != null) {
            caminho.add(passo);
            passo = anteriores.get(passo);
        }
        Collections.reverse(caminho);
        return new CaminhoMinimo(origemId, destinoId, true, caminho,
                custoFinal, caminho.size() - 1);
    }

    private record EstadoRota(String id, double custo) implements Comparable<EstadoRota> {
        @Override
        public int compareTo(EstadoRota outro) {
            return Double.compare(this.custo, outro.custo);
        }
    }

    /**
     * Calcula a centralidade de intermediacao (Betweenness Centrality)
     * ponderada pela latencia (ms) usando o algoritmo de Brandes.
     * Retorna um mapa ordenado decrescentemente pela centralidade de cada equipamento ativo.
     */
    public Map<String, Double> centralidadeIntermediacao() {
        List<String> ativos = new ArrayList<>();
        for (Equipamento eq : listarEquipamentos()) {
            if (equipamentoDisponivel(eq.getId())) {
                ativos.add(eq.getId());
            }
        }
        Collections.sort(ativos);

        Map<String, Double> centralidade = new HashMap<>();
        for (String v : ativos) {
            centralidade.put(v, 0.0);
        }

        for (String origem : ativos) {
            ArrayDeque<String> pilha = new ArrayDeque<>();
            Map<String, List<String>> predecessores = new HashMap<>();
            Map<String, Double> sigma = new HashMap<>();
            Map<String, Double> dist = new HashMap<>();
            MinHeap<EstadoRota> fila = new MinHeap<>();

            for (String v : ativos) {
                predecessores.put(v, new ArrayList<>());
                sigma.put(v, 0.0);
                dist.put(v, Double.POSITIVE_INFINITY);
            }
            sigma.put(origem, 1.0);
            dist.put(origem, 0.0);
            fila.offer(new EstadoRota(origem, 0.0));

            while (!fila.isEmpty()) {
                EstadoRota atual = fila.poll();
                if (atual.custo > dist.get(atual.id) + 1e-9) continue;
                pilha.push(atual.id);

                for (Enlace enlace : obterEnlacesDoEquipamento(atual.id)) {
                    if (!enlaceOperacional(enlace)) continue;
                    String vizinho = enlace.origem().equals(atual.id)
                            ? enlace.destino() : enlace.origem();
                    if (!dist.containsKey(vizinho)) continue;

                    double novaDist = atual.custo + enlace.latenciaMs();
                    double distVizinho = dist.get(vizinho);

                    if (novaDist < distVizinho - 1e-9) {
                        dist.put(vizinho, novaDist);
                        fila.offer(new EstadoRota(vizinho, novaDist));
                        sigma.put(vizinho, sigma.get(atual.id));
                        predecessores.get(vizinho).clear();
                        predecessores.get(vizinho).add(atual.id);
                    } else if (Math.abs(novaDist - distVizinho) <= 1e-9) {
                        sigma.put(vizinho, sigma.get(vizinho) + sigma.get(atual.id));
                        predecessores.get(vizinho).add(atual.id);
                    }
                }
            }

            Map<String, Double> delta = new HashMap<>();
            for (String v : ativos) {
                delta.put(v, 0.0);
            }

            while (!pilha.isEmpty()) {
                String w = pilha.pop();
                double sigmaW = sigma.get(w);
                if (sigmaW > 0.0) {
                    for (String v : predecessores.get(w)) {
                        double contribuicao = (sigma.get(v) / sigmaW) * (1.0 + delta.get(w));
                        delta.put(v, delta.get(v) + contribuicao);
                    }
                }
                if (!w.equals(origem)) {
                    centralidade.put(w, centralidade.get(w) + delta.get(w));
                }
            }
        }

        if (!direcionado) {
            for (String v : ativos) {
                centralidade.put(v, centralidade.get(v) / 2.0);
            }
        }

        ativos.sort((a, b) -> {
            int cmp = Double.compare(centralidade.get(b), centralidade.get(a));
            return cmp != 0 ? cmp : a.compareTo(b);
        });

        Map<String, Double> resultado = new LinkedHashMap<>();
        for (String id : ativos) {
            resultado.put(id, centralidade.get(id));
        }
        return Collections.unmodifiableMap(resultado);
    }

    /**
     * Detecta ciclos operacionais por DFS e identifica enlaces redundantes
     * (enlaces cuja interrupcao nao aumenta o numero de componentes conexos).
     */
    public AnaliseRedundancia detectarCiclosERedundancia() {
        List<String> ativos = new ArrayList<>();
        for (Equipamento eq : listarEquipamentos()) {
            if (equipamentoDisponivel(eq.getId())) {
                ativos.add(eq.getId());
            }
        }
        Collections.sort(ativos);

        List<List<String>> ciclosEncontrados = new ArrayList<>();
        Set<String> assinaturasCiclos = new HashSet<>();

        if (direcionado) {
            Map<String, Integer> estado = new HashMap<>();
            List<String> pilhaCaminho = new ArrayList<>();
            for (String id : ativos) {
                if (estado.getOrDefault(id, 0) == 0) {
                    dfsCiclosDirecionado(id, estado, pilhaCaminho, ciclosEncontrados, assinaturasCiclos);
                }
            }
        } else {
            Set<String> visitados = new HashSet<>();
            List<String> pilhaCaminho = new ArrayList<>();
            for (String id : ativos) {
                if (!visitados.contains(id)) {
                    dfsCiclosNaoDirecionado(id, null, visitados, pilhaCaminho, ciclosEncontrados, assinaturasCiclos);
                }
            }
        }

        List<String> redundantes = new ArrayList<>();
        String seta = direcionado ? " → " : " ↔ ";
        for (Enlace enlace : enlaces) {
            if (!enlaceOperacional(enlace)) continue;
            if (enlacePossuiRotaAlternativa(enlace)) {
                redundantes.add(enlace.origem() + seta + enlace.destino());
            }
        }
        Collections.sort(redundantes);

        return new AnaliseRedundancia(!ciclosEncontrados.isEmpty(), ciclosEncontrados, redundantes);
    }

    private void dfsCiclosDirecionado(String atual, Map<String, Integer> estado,
                                      List<String> pilhaCaminho, List<List<String>> ciclos,
                                      Set<String> assinaturas) {
        estado.put(atual, 1);
        pilhaCaminho.add(atual);

        for (String vizinho : vizinhosOrdenados(atual)) {
            int estViz = estado.getOrDefault(vizinho, 0);
            if (estViz == 0) {
                dfsCiclosDirecionado(vizinho, estado, pilhaCaminho, ciclos, assinaturas);
            } else if (estViz == 1) {
                int idx = pilhaCaminho.indexOf(vizinho);
                if (idx >= 0) {
                    registrarCiclo(new ArrayList<>(pilhaCaminho.subList(idx, pilhaCaminho.size())),
                            ciclos, assinaturas);
                }
            }
        }

        pilhaCaminho.remove(pilhaCaminho.size() - 1);
        estado.put(atual, 2);
    }

    private void dfsCiclosNaoDirecionado(String atual, String pai, Set<String> visitados,
                                         List<String> pilhaCaminho, List<List<String>> ciclos,
                                         Set<String> assinaturas) {
        visitados.add(atual);
        pilhaCaminho.add(atual);

        for (String vizinho : vizinhosOrdenados(atual)) {
            if (vizinho.equals(pai)) continue;
            int idx = pilhaCaminho.indexOf(vizinho);
            if (idx >= 0) {
                registrarCiclo(new ArrayList<>(pilhaCaminho.subList(idx, pilhaCaminho.size())),
                        ciclos, assinaturas);
            } else if (!visitados.contains(vizinho)) {
                dfsCiclosNaoDirecionado(vizinho, atual, visitados, pilhaCaminho, ciclos, assinaturas);
            }
        }

        pilhaCaminho.remove(pilhaCaminho.size() - 1);
    }

    private List<String> vizinhosOrdenados(String id) {
        List<String> vizinhos = new ArrayList<>();
        for (Enlace enlace : obterEnlacesDoEquipamento(id)) {
            if (!enlaceOperacional(enlace)) continue;
            String vizinho = enlace.origem().equals(id) ? enlace.destino() : enlace.origem();
            if (equipamentoDisponivel(vizinho)) {
                vizinhos.add(vizinho);
            }
        }
        Collections.sort(vizinhos);
        return vizinhos;
    }

    private void registrarCiclo(List<String> ciclo, List<List<String>> ciclos, Set<String> assinaturas) {
        if (ciclo.size() < 2) return;
        List<String> ordenado = new ArrayList<>(ciclo);
        Collections.sort(ordenado);
        String assinatura = String.join("-", ordenado);
        if (assinaturas.add(assinatura)) {
            ciclos.add(ciclo);
        }
    }

    private boolean enlacePossuiRotaAlternativa(Enlace ignorado) {
        String origem = ignorado.origem();
        String destino = ignorado.destino();
        Set<String> visitados = new HashSet<>();
        ArrayDeque<String> fila = new ArrayDeque<>();
        visitados.add(origem);
        fila.add(origem);

        while (!fila.isEmpty()) {
            String atual = fila.remove();
            if (atual.equals(destino)) return true;
            for (Enlace enlace : obterEnlacesDoEquipamento(atual)) {
                if (!enlaceOperacional(enlace) || mesmoPar(enlace, ignorado.origem(), ignorado.destino())) {
                    continue;
                }
                String vizinho = enlace.origem().equals(atual) ? enlace.destino() : enlace.origem();
                if (equipamentoDisponivel(vizinho) && visitados.add(vizinho)) {
                    fila.add(vizinho);
                }
            }
        }
        return false;
    }

    private List<String> percorrerEmLargura(String origemId, String idExcluido) {
        if (!equipamentoDisponivel(origemId) || origemId.equals(idExcluido)) {
            return List.of();
        }
        Set<String> visitados = new HashSet<>();
        List<String> ordem = new ArrayList<>();
        ArrayDeque<String> fila = new ArrayDeque<>();
        visitados.add(origemId);
        fila.add(origemId);

        while (!fila.isEmpty()) {
            String atual = fila.remove();
            ordem.add(atual);
            for (Enlace enlace : obterEnlacesDoEquipamento(atual)) {
                if (!enlaceOperacional(enlace)) continue;
                String vizinho = enlace.origem().equals(atual)
                        ? enlace.destino() : enlace.origem();
                if (!vizinho.equals(idExcluido)
                        && equipamentoDisponivel(vizinho) && visitados.add(vizinho)) {
                    fila.add(vizinho);
                }
            }
        }
        return ordem;
    }

    /** Grupos de equipamentos disponiveis que conseguem se comunicar. */
    public List<List<String>> componentesConexos() {
        return componentesConexosExcluindo(null);
    }

    private List<List<String>> componentesConexosExcluindo(String idExcluido) {
        List<String> ids = new ArrayList<>();
        for (Equipamento equipamento : listarEquipamentos()) {
            if (!equipamento.getId().equals(idExcluido)
                    && equipamentoDisponivel(equipamento.getId())) {
                ids.add(equipamento.getId());
            }
        }
        Collections.sort(ids);

        List<List<String>> componentes = new ArrayList<>();
        Set<String> visitados = new HashSet<>();
        for (String id : ids) {
            if (visitados.contains(id)) continue;
            List<String> componente = new ArrayList<>(percorrerEmLargura(id, idExcluido));
            Collections.sort(componente);
            visitados.addAll(componente);
            componentes.add(componente);
        }
        return componentes;
    }

    /**
     * Um equipamento e ponto unico de falha quando sua remocao hipotetica
     * aumenta o numero de componentes conexos. A rede real nao e alterada.
     * Usa BFS para cada candidato; custa O(V * (V log V + E))
     * incluindo a ordenacao dos resultados.
     */
    public List<String> pontosUnicosDeFalha() {
        int gruposOriginais = componentesConexos().size();
        List<String> pontosCriticos = new ArrayList<>();
        for (Equipamento equipamento : listarEquipamentos()) {
            String id = equipamento.getId();
            if (equipamentoDisponivel(id)
                    && componentesConexosExcluindo(id).size() > gruposOriginais) {
                pontosCriticos.add(id);
            }
        }
        Collections.sort(pontosCriticos);
        return pontosCriticos;
    }

    /**
     * Gera uma matriz de adjacencia ponderada pela latencia (ms) a partir
     * do estado atual da rede (apenas enlaces operacionais ou todos os cadastrados).
     */
    public MatrizAdjacencia gerarMatrizAdjacencia(boolean apenasOperacionais) {
        List<String> ids = new ArrayList<>();
        for (Equipamento equipamento : listarEquipamentos()) {
            ids.add(equipamento.getId());
        }
        Collections.sort(ids);

        MatrizAdjacencia matriz = new MatrizAdjacencia(ids, direcionado);
        for (Enlace enlace : enlaces) {
            if (!apenasOperacionais || enlaceOperacional(enlace)) {
                matriz.definirAresta(enlace.origem(), enlace.destino(), enlace.latenciaMs());
            }
        }
        return matriz;
    }

    /**
     * Compara o uso de memoria e caracteristicas estruturais entre a
     * Lista de Adjacencias atual e a Matriz de Adjacencia equivalente.
     */
    public String compararRepresentacoes() {
        MatrizAdjacencia matriz = gerarMatrizAdjacencia(true);
        int v = totalEquipamentos();
        int e = matriz.totalArestas();
        int entradasLista = direcionado ? e : e * 2;
        long bytesMatriz = matriz.memoriaEstimadaBytes();
        long bytesLista = (v * 32L) + (entradasLista * 40L);

        return String.format(
                "Comparativo (%d vertices, %d arestas operacionais, densidade %.2f%%):%n"
                + "  - Lista de Adjacencias: ~%d bytes | Consulta aresta: O(grau) | Espaco: O(V + E)%n"
                + "  - Matriz de Adjacencia: ~%d bytes | Consulta aresta: O(1)    | Espaco: O(V^2)",
                v, e, matriz.densidade() * 100.0, bytesLista, bytesMatriz);
    }

    private boolean equipamentoDisponivel(String id) {
        Equipamento equipamento = equipamentos.get(id);
        return equipamento != null && equipamento.getStatus() != Status.OFFLINE;
    }

    public Equipamento buscarEquipamento(String id) {
        return equipamentos.get(id);
    }

    public boolean removerEquipamento(String id) {
        AnaliseImpacto antes = analisarImpacto();
        Equipamento e = equipamentos.remove(id);
        if (e == null) {
            return false;
        }
        if (naFila.contains(e)) {
            invalidos.add(e);
        }
        adjacencias.remove(id);
        enlaces.removeIf(en -> en.origem().equals(id) || en.destino().equals(id));
        for (Equipamento eq : equipamentos.values()) {
            List<Enlace> vizinhos = adjacencias.get(eq.getId());
            if (vizinhos != null) {
                vizinhos.removeIf(en -> en.origem().equals(id) || en.destino().equals(id));
            }
        }
        if (referenciaId != null) {
            registrarMudanca("Equipamento " + id + " removido", antes);
        }
        return true;
    }

    public Equipamento proximoPorPrioridade() {
        limparTopo();
        if (filaPrioridade.isEmpty()) {
            throw new NoSuchElementException("Nao ha equipamentos na fila de prioridade.");
        }
        Equipamento proximo = filaPrioridade.poll();
        naFila.remove(proximo);
        return proximo;
    }

    public Equipamento espiarProximoPorPrioridade() {
        limparTopo();
        return filaPrioridade.isEmpty() ? null : filaPrioridade.peek();
    }

    private void limparTopo() {
        while (!filaPrioridade.isEmpty()) {
            Equipamento topo = filaPrioridade.peek();
            if (topo != null && invalidos.contains(topo)) {
                filaPrioridade.poll();
                naFila.remove(topo);
                invalidos.remove(topo);
            } else {
                break;
            }
        }
    }

    public int totalEquipamentos() {
        return equipamentos.size();
    }

    public int tamanhoFilaPrioridade() {
        return filaPrioridade.size() - invalidos.size();
    }

    public List<Equipamento> listarEquipamentos() {
        return equipamentos.values();
    }
}