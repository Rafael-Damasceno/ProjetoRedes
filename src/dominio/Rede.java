package dominio;

import estruturas.MinHeap;
import estruturas.TabelaHash;
import dominio.Enlace;

import java.util.ArrayList;
import java.util.Collections;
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

    public boolean atualizarStatusEquipamento(String id, Status novoStatus) {
        Equipamento eq = equipamentos.get(id);
        if (eq == null || novoStatus == null) {
            return false;
        }
        eq.setStatus(novoStatus);
        return true;
    }

    public boolean atualizarStatusEnlace(String origemId, String destinoId, boolean ativo) {
        for (Enlace e : enlaces) {
            if (mesmoPar(e, origemId, destinoId)) {
                adicionarEnlace(e.origem(), e.destino(), e.latenciaMs(), e.larguraBandaMbps(), ativo);
                return true;
            }
        }
        return false;
    }
}