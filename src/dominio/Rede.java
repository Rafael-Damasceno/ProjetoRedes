package dominio;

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

public class Rede {
    private final String nome;
    private final TabelaHash<String, Equipamento> equipamentos;
    private final MinHeap<Equipamento> filaPrioridade;
    private final Set<Equipamento> naFila;
    private final Set<Equipamento> invalidos;

    // Estrutura de grafo para a topologia
    private final List<Enlace> enlaces;
    private final TabelaHash<String, List<Enlace>> adjacencias;

    public Rede(String nome) {
        this.nome = nome;
        this.equipamentos = new TabelaHash<>();
        this.filaPrioridade = new MinHeap<>();
        this.naFila = Collections.newSetFromMap(new IdentityHashMap<>());
        this.invalidos = Collections.newSetFromMap(new IdentityHashMap<>());
        this.enlaces = new ArrayList<>();
        this.adjacencias = new TabelaHash<>();
    }

    public String getNome() {
        return nome;
    }

    public void cadastrarEquipamento(Equipamento equipamento) {
        if (equipamento == null || equipamento.getId() == null) {
            throw new IllegalArgumentException("Equipamento e seu id nao podem ser nulos.");
        }

        Equipamento anterior = equipamentos.get(equipamento.getId());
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

        // Remove enlace anterior entre o mesmo par, se existir
        enlaces.removeIf(e -> mesmoPar(e, origemId, destinoId));
        adjacencias.get(origemId).removeIf(e -> mesmoPar(e, origemId, destinoId));
        adjacencias.get(destinoId).removeIf(e -> mesmoPar(e, origemId, destinoId));

        enlaces.add(novo);
        adjacencias.get(origemId).add(novo);
        adjacencias.get(destinoId).add(novo);
    }

    private boolean mesmoPar(Enlace e, String a, String b) {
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

    /** Altera um enlace existente sem mudar sua latencia ou largura de banda. */
    public boolean definirEstadoEnlace(String origemId, String destinoId, boolean ativo) {
        for (Enlace enlace : enlaces) {
            if (mesmoPar(enlace, origemId, destinoId)) {
                adicionarEnlace(enlace.origem(), enlace.destino(),
                        enlace.latenciaMs(), enlace.larguraBandaMbps(), ativo);
                return true;
            }
        }
        return false;
    }

    /** Atualiza o estado de um equipamento ja cadastrado. */
    public boolean definirStatusEquipamento(String id, Status status) {
        if (status == null) throw new IllegalArgumentException("Status nao pode ser nulo.");
        Equipamento equipamento = buscarEquipamento(id);
        if (equipamento == null) return false;
        equipamento.setStatus(status);
        return true;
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

    private boolean equipamentoDisponivel(String id) {
        Equipamento equipamento = equipamentos.get(id);
        return equipamento != null && equipamento.getStatus() != Status.OFFLINE;
    }

    public Equipamento buscarEquipamento(String id) {
        return equipamentos.get(id);
    }

    public boolean removerEquipamento(String id) {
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
