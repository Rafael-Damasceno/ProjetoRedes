import dominio.AnaliseImpacto;
import dominio.AnaliseRedundancia;
import dominio.CaminhoMinimo;
import dominio.DescobertaRede;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;
import estruturas.MatrizAdjacencia;
import estruturas.MinHeap;
import estruturas.TabelaHash;
import ui.VisualizadorTopologia;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;

/**
 * Demonstracao completa da plataforma: descoberta, estruturas de dados proprias,
 * algoritmos em grafos (BFS, DFS, Dijkstra, Brandes, ciclos/redundancia,
 * componentes conexos, pontos unicos de falha), matriz de adjacencia,
 * grafo direcionado e visualizacao grafica interativa.
 */
public class Main {
    public static void main(String[] args) {
        Rede rede = new Rede("Rede Campus", Path.of("data", "historico.txt"));

        // 1. Descoberta automatica de equipamentos e enlaces
        DescobertaRede descoberta = new DescobertaRede();
        descoberta.descobrirSimulado(rede);
        descoberta.descobrirEnlacesSimulados(rede);

        System.out.println("\n=== 1. Equipamentos cadastrados (TabelaHash) ===");
        for (Equipamento e : rede.listarEquipamentos()) {
            System.out.println("  " + e);
        }
        System.out.println("Total: " + rede.totalEquipamentos());

        // 2. Consulta por id em O(1) medio e atualizacao de estado
        Equipamento sv03 = rede.buscarEquipamento("SV-03");
        System.out.println("\n=== 2. Consulta por id e degradacao de SV-03 ===");
        System.out.println("  Encontrado SV-03: " + sv03);
        System.out.println("  Existe FW-99? " + (rede.buscarEquipamento("FW-99") != null));
        if (sv03 != null) {
            sv03.setStatus(Status.DEGRADADO);
            rede.cadastrarEquipamento(sv03);
            System.out.println("  Apos degradar: " + rede.buscarEquipamento("SV-03"));
        }

        // 3. Percursos BFS e DFS a partir do roteador central
        System.out.println("\n=== 3. Percursos em Grafo (origem: RTR-01) ===");
        System.out.println("  BFS (largura):      " + rede.percorrerEmLargura("RTR-01"));
        System.out.println("  DFS (profundidade): " + rede.percorrerEmProfundidade("RTR-01"));

        // 4. Caminho minimo por latencia (Dijkstra)
        System.out.println("\n=== 4. Caminho Minimo por Latencia (Dijkstra) ===");
        CaminhoMinimo rota = rede.menorCaminho("FW-05", "AP-04");
        System.out.printf("  FW-05 -> AP-04: %s | latencia total = %.1f ms (%d saltos)%n",
                rota.caminho(), rota.latenciaTotalMs(), rota.saltos());

        // 5. Conectividade, pontos unicos de falha e analise de impacto
        System.out.println("\n=== 5. Conectividade, Pontos Criticos e Impacto ===");
        System.out.println("  Componentes conexos:     " + rede.componentesConexos());
        System.out.println("  Pontos unicos de falha:  " + rede.pontosUnicosDeFalha());
        rede.definirReferencia("RTR-01");
        AnaliseImpacto impacto = rede.analisarImpacto();
        System.out.println("  Referencia ativa:        " + impacto.referencia());
        System.out.println("  Equipamentos sem acesso: " + impacto.equipamentosSemAcesso());

        // 6. Centralidade de intermediacao (Brandes)
        System.out.println("\n=== 6. Centralidade de Intermediacao (Brandes) ===");
        for (Map.Entry<String, Double> entry : rede.centralidadeIntermediacao().entrySet()) {
            System.out.printf("  %-8s -> %.2f%n", entry.getKey(), entry.getValue());
        }

        // 7. Deteccao de ciclos e redundancia (antes e depois de ativar enlace de backup)
        System.out.println("\n=== 7. Ciclos e Redundancia (DFS) ===");
        AnaliseRedundancia redAntes = rede.detectarCiclosERedundancia();
        System.out.println("  Topologia inicial -> possui ciclos? " + redAntes.possuiCiclos()
                + " | enlaces redundantes: " + redAntes.enlacesRedundantes());

        // Ativa temporariamente SW-02 <-> SW-06 para demonstrar ciclo e redundancia
        rede.definirEstadoEnlace("SW-02", "SW-06", true);
        AnaliseRedundancia redComAnel = rede.detectarCiclosERedundancia();
        System.out.println("  Com backup SW-02 <-> SW-06 ativo -> ciclos: " + redComAnel.ciclos()
                + " | redundantes: " + redComAnel.enlacesRedundantes());
        rede.definirEstadoEnlace("SW-02", "SW-06", false);

        // 8. Matriz de Adjacencia e comparativo de representacoes
        System.out.println("\n=== 8. Matriz de Adjacencia vs Lista de Adjacencias ===");
        MatrizAdjacencia matriz = rede.gerarMatrizAdjacencia(true);
        System.out.println(rede.compararRepresentacoes());
        System.out.println("\nMatriz de latencias (ms) - apenas enlaces operacionais:");
        System.out.print(matriz.formatarTabela());

        // 9. Demonstracao de Grafo Direcionado (fluxo unidirecional de seguranca)
        System.out.println("=== 9. Grafo Direcionado (Fluxo Unidirecional) ===");
        Rede fluxoDir = new Rede("Politica Firewall", true);
        fluxoDir.cadastrarEquipamento(new Equipamento("WAN"));
        fluxoDir.cadastrarEquipamento(new Equipamento("FW-EDGE"));
        fluxoDir.cadastrarEquipamento(new Equipamento("DMZ"));
        fluxoDir.adicionarEnlace("WAN", "FW-EDGE", 1.0, 10000, true);
        fluxoDir.adicionarEnlace("FW-EDGE", "DMZ", 0.5, 10000, true);
        System.out.println("  Rota WAN -> DMZ: " + fluxoDir.menorCaminho("WAN", "DMZ").caminho());
        System.out.println("  Rota DMZ -> WAN: encontrado = " + fluxoDir.menorCaminho("DMZ", "WAN").encontrado());

        // 10. Abre a janela grafica interativa da topologia
        VisualizadorTopologia.exibir(rede);

        // 11. Fila de prioridade (MinHeap)
        System.out.println("\n=== 11. Processamento por prioridade (MinHeap) ===");
        while (rede.tamanhoFilaPrioridade() > 0) {
            Equipamento prox = rede.proximoPorPrioridade();
            System.out.println("  -> " + prox);
        }

        // 12. Uso direto de TabelaHash e MinHeap
        System.out.println("\n=== 12. Estruturas de Dados Proprias (uso direto) ===");
        TabelaHash<String, Integer> setores = new TabelaHash<>();
        setores.put("Backbone", 3);
        setores.put("Setor A", 10);
        setores.put("Data Center", 7);
        System.out.println("  TabelaHash Setor A = " + setores.get("Setor A")
                + " | Contem 'Nuvem'? " + setores.containsKey("Nuvem"));

        MinHeap<Integer> reverso = new MinHeap<>(Comparator.<Integer>reverseOrder());
        reverso.offer(1);
        reverso.offer(5);
        reverso.offer(3);
        System.out.println("  MinHeap (ordem reversa): " + reverso.poll()
                + ", " + reverso.poll() + ", " + reverso.poll());

        System.out.println("\n=== Fim da demonstracao ===");
    }
}