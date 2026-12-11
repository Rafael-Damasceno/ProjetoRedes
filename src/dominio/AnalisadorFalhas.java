package dominio;

import estruturas.MinHeap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class AnalisadorFalhas {
    private final Rede rede;

    public AnalisadorFalhas(Rede rede) {
        this.rede = rede;
    }

    // 1. IDENTIFICAÇÃO DE FALHAS

    public List<Equipamento> listarEquipamentosComFalha() {
        List<Equipamento> falhas = new ArrayList<>();
        for (Equipamento eq : rede.listarEquipamentos()) {
            if (eq.getStatus() != Status.ONLINE) {
                falhas.add(eq);
            }
        }
        return falhas;
    }

    public List<Enlace> listarEnlacesInativos() {
        List<Enlace> inativos = new ArrayList<>();
        for (Enlace e : rede.listarEnlaces()) {
            if (!e.ativo()) {
                inativos.add(e);
            }
        }
        return inativos;
    }

    // 2. COMPONENTES CONEXOS E DESCONEXÕES (BFS)

    public List<List<Equipamento>> encontrarComponentesConexos() {
        Set<String> visitados = new HashSet<>();
        List<List<Equipamento>> componentes = new ArrayList<>();

        for (Equipamento eq : rede.listarEquipamentos()) {
            if (estaAtivo(eq) && !visitados.contains(eq.getId())) {
                Set<String> alcancaveis = bfsAlcancaveis(eq.getId(), null);
                visitados.addAll(alcancaveis);

                List<Equipamento> componente = new ArrayList<>();
                for (String id : alcancaveis) {
                    componente.add(rede.buscarEquipamento(id));
                }
                componentes.add(componente);
            }
        }
        return componentes;
    }

    public boolean redeFragmentada() {
        return encontrarComponentesConexos().size() > 1;
    }

    /**
     * Retorna equipamentos ONLINE que não conseguem alcançar o equipamento raiz.
     */
    public List<Equipamento> identificarDesconectados(String idRaiz) {
        Set<String> alcancaveis = bfsAlcancaveis(idRaiz, null);
        List<Equipamento> desconectados = new ArrayList<>();

        for (Equipamento eq : rede.listarEquipamentos()) {
            if (estaAtivo(eq) && !alcancaveis.contains(eq.getId())) {
                desconectados.add(eq);
            }
        }
        return desconectados;
    }

    // 3. ANÁLISE DE DEPENDÊNCIA / IMPACTO (SIMULAÇÃO SEM ALTERAR O GRAFO)

    /**
     * Simula a falha de 'idAlvo' e retorna os equipamentos ONLINE que perderiam
     * comunicação com 'idRaiz'.
     */
    public List<Equipamento> analisarDependencia(String idAlvo, String idRaiz) {
        if (idAlvo == null || idRaiz == null || idAlvo.equals(idRaiz)) {
            return List.of();
        }

        Set<String> antes = bfsAlcancaveis(idRaiz, null);
        if (!antes.contains(idAlvo)) {
            return List.of();
        }

        Set<String> depois = bfsAlcancaveis(idRaiz, idAlvo);
        List<Equipamento> impactados = new ArrayList<>();

        for (String id : antes) {
            if (!id.equals(idAlvo) && !depois.contains(id)) {
                impactados.add(rede.buscarEquipamento(id));
            }
        }
        return impactados;
    }

    // 4. MENOR CAMINHO / ROTAS ALTERNATIVAS (DIJKSTRA COM MINHEAP)

    public List<Equipamento> calcularMenorCaminho(String idOrigem, String idDestino) {
        Equipamento origem = rede.buscarEquipamento(idOrigem);
        Equipamento destino = rede.buscarEquipamento(idDestino);

        if (!estaAtivo(origem) || !estaAtivo(destino)) {
            return List.of();
        }

        Map<String, Double> distancias = new HashMap<>();
        Map<String, String> anteriores = new HashMap<>();
        Set<String> visitados = new HashSet<>();
        MinHeap<NoDistancia> heap = new MinHeap<>();

        distancias.put(idOrigem, 0.0);
        heap.offer(new NoDistancia(idOrigem, 0.0));

        while (!heap.isEmpty()) {
            NoDistancia atual = heap.poll();
            if (!visitados.add(atual.id())) {
                continue;
            }
            if (atual.id().equals(idDestino)) {
                break;
            }

            for (Enlace enlace : rede.obterEnlacesDoEquipamento(atual.id())) {
                if (!enlace.ativo()) {
                    continue;
                }
                String vizinhoId = obterOutroExtremo(enlace, atual.id());
                Equipamento vizinho = rede.buscarEquipamento(vizinhoId);

                if (!estaAtivo(vizinho) || visitados.contains(vizinhoId)) {
                    continue;
                }

                double novaDist = atual.distancia() + enlace.latenciaMs();
                if (novaDist < distancias.getOrDefault(vizinhoId, Double.POSITIVE_INFINITY)) {
                    distancias.put(vizinhoId, novaDist);
                    anteriores.put(vizinhoId, atual.id());
                    heap.offer(new NoDistancia(vizinhoId, novaDist));
                }
            }
        }

        if (!distancias.containsKey(idDestino)) {
            return List.of(); // Sem rota disponível
        }

        List<Equipamento> caminho = new ArrayList<>();
        String passo = idDestino;
        while (passo != null) {
            caminho.add(rede.buscarEquipamento(passo));
            passo = anteriores.get(passo);
        }
        Collections.reverse(caminho);
        return caminho;
    }

    // MÉTODOS AUXILIARES

    private Set<String> bfsAlcancaveis(String idInicio, String idIgnorado) {
        Set<String> visitados = new HashSet<>();
        if (idInicio == null || idInicio.equals(idIgnorado)) {
            return visitados;
        }

        Equipamento inicio = rede.buscarEquipamento(idInicio);
        if (!estaAtivo(inicio)) {
            return visitados;
        }

        Queue<String> fila = new ArrayDeque<>();
        visitados.add(idInicio);
        fila.add(idInicio);

        while (!fila.isEmpty()) {
            String atual = fila.poll();
            for (Enlace enlace : rede.obterEnlacesDoEquipamento(atual)) {
                if (!enlace.ativo()) {
                    continue;
                }
                String vizinhoId = obterOutroExtremo(enlace, atual);
                if (vizinhoId.equals(idIgnorado) || visitados.contains(vizinhoId)) {
                    continue;
                }
                Equipamento vizinho = rede.buscarEquipamento(vizinhoId);
                if (estaAtivo(vizinho)) {
                    visitados.add(vizinhoId);
                    fila.add(vizinhoId);
                }
            }
        }
        return visitados;
    }

    private String obterOutroExtremo(Enlace enlace, String idAtual) {
        return enlace.origem().equals(idAtual) ? enlace.destino() : enlace.origem();
    }

    private boolean estaAtivo(Equipamento eq) {
        return eq != null && eq.getStatus() == Status.ONLINE;
    }

    private record NoDistancia(String id, double distancia) implements Comparable<NoDistancia> {
        @Override
        public int compareTo(NoDistancia outro) {
            return Double.compare(this.distancia, outro.distancia);
        }
    }
}