package estruturas;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Representacao de grafo por matriz de adjacencia ponderada e rotulada.
 * Consulta de existencia e peso de aresta em O(1), com consumo de memoria O(V^2).
 */
public class MatrizAdjacencia {
    public static final double SEM_CONEXAO = Double.POSITIVE_INFINITY;

    private final boolean direcionado;
    private final List<String> vertices;
    private final TabelaHash<String, Integer> indices;
    private final double[][] pesos;
    private final boolean[][] adjacente;

    public MatrizAdjacencia(List<String> idsVertices, boolean direcionado) {
        if (idsVertices == null) {
            throw new IllegalArgumentException("Lista de vertices nao pode ser nula.");
        }
        this.direcionado = direcionado;
        this.vertices = List.copyOf(idsVertices);
        this.indices = new TabelaHash<>(Math.max(16, vertices.size() * 2));

        int n = vertices.size();
        this.pesos = new double[n][n];
        this.adjacente = new boolean[n][n];

        for (int i = 0; i < n; i++) {
            String id = vertices.get(i);
            if (id == null || indices.containsKey(id)) {
                throw new IllegalArgumentException("Vertices devem ser nao nulos e unicos: " + id);
            }
            indices.put(id, i);
            Arrays.fill(pesos[i], SEM_CONEXAO);
            pesos[i][i] = 0.0;
        }
    }

    public void definirAresta(String origem, String destino, double peso) {
        Integer i = indices.get(origem);
        Integer j = indices.get(destino);
        if (i == null || j == null) {
            throw new IllegalArgumentException("Vertice inexistente na matriz: " + origem + " -> " + destino);
        }
        adjacente[i][j] = true;
        pesos[i][j] = peso;
        if (!direcionado) {
            adjacente[j][i] = true;
            pesos[j][i] = peso;
        }
    }

    public void removerAresta(String origem, String destino) {
        Integer i = indices.get(origem);
        Integer j = indices.get(destino);
        if (i == null || j == null) return;
        adjacente[i][j] = false;
        pesos[i][j] = (i.equals(j)) ? 0.0 : SEM_CONEXAO;
        if (!direcionado) {
            adjacente[j][i] = false;
            pesos[j][i] = (i.equals(j)) ? 0.0 : SEM_CONEXAO;
        }
    }

    /** Consulta de adjacencia em O(1). */
    public boolean existeAresta(String origem, String destino) {
        Integer i = indices.get(origem);
        Integer j = indices.get(destino);
        if (i == null || j == null) return false;
        return adjacente[i][j];
    }

    /** Retorna o peso da aresta em O(1), ou SEM_CONEXAO (+Infinito) se nao existir. */
    public double obterPeso(String origem, String destino) {
        Integer i = indices.get(origem);
        Integer j = indices.get(destino);
        if (i == null || j == null) return SEM_CONEXAO;
        return pesos[i][j];
    }

    public List<String> obterVizinhos(String origem) {
        Integer i = indices.get(origem);
        if (i == null) return List.of();
        List<String> vizinhos = new ArrayList<>();
        for (int j = 0; j < vertices.size(); j++) {
            if (adjacente[i][j]) {
                vizinhos.add(vertices.get(j));
            }
        }
        return Collections.unmodifiableList(vizinhos);
    }

    public int ordem() {
        return vertices.size();
    }

    public boolean isDirecionado() {
        return direcionado;
    }

    public List<String> getVertices() {
        return vertices;
    }

    public int totalArestas() {
        int cont = 0;
        int n = vertices.size();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (adjacente[i][j]) cont++;
            }
        }
        return direcionado ? cont : cont / 2;
    }

    public double densidade() {
        int n = vertices.size();
        if (n <= 1) return 0.0;
        int maxArestas = direcionado ? n * (n - 1) : (n * (n - 1)) / 2;
        return (double) totalArestas() / maxArestas;
    }

    /** Estimativa em bytes das matrizes primitivas alocadas: O(V^2). */
    public long memoriaEstimadaBytes() {
        long n = vertices.size();
        return (n * n * Double.BYTES) + (n * n);
    }

    public String formatarTabela() {
        int n = vertices.size();
        if (n == 0) return "(matriz vazia)";
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-10s", ""));
        for (String v : vertices) {
            sb.append(String.format("%-10s", v));
        }
        sb.append('\n');
        for (int i = 0; i < n; i++) {
            sb.append(String.format("%-10s", vertices.get(i)));
            for (int j = 0; j < n; j++) {
                if (i == j) {
                    sb.append(String.format("%-10s", "0"));
                } else if (adjacente[i][j]) {
                    sb.append(String.format("%-10.1f", pesos[i][j]));
                } else {
                    sb.append(String.format("%-10s", "INF"));
                }
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}