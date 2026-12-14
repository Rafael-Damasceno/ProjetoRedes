package dominio;

import estruturas.MatrizAdjacencia;
import estruturas.MinHeap;
import estruturas.TabelaHash;
import dominio.Enlace;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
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