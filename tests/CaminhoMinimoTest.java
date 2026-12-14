import dominio.CaminhoMinimo;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;

public class CaminhoMinimoTest {
    public static void main(String[] args) {
        Rede rede = new Rede("Roteamento Latencia");
        for (String id : List.of("A", "B", "C", "D")) {
            rede.cadastrarEquipamento(new Equipamento(id));
        }

        // Rota direta A-D tem latencia 10.0, mas A-B-C-D soma 4.5
        rede.adicionarEnlace("A", "D", 10.0, 100, true);
        rede.adicionarEnlace("A", "B", 1.5, 1000, true);
        rede.adicionarEnlace("B", "C", 2.0, 1000, true);
        rede.adicionarEnlace("C", "D", 1.0, 1000, true);

        CaminhoMinimo rota = rede.menorCaminho("A", "D");
        verificar(rota.encontrado(), "Deve encontrar rota entre A e D");
        verificar(rota.caminho().equals(List.of("A", "B", "C", "D")),
                "Dijkstra deve escolher caminho de menor latencia total");
        verificar(Math.abs(rota.latenciaTotalMs() - 4.5) < 1e-6,
                "Latencia total deve ser 4.5 ms");
        verificar(rota.saltos() == 3, "Devem ocorrer 3 saltos");

        // Interrompendo B-C, rota deve cair para o enlace direto A-D
        rede.definirEstadoEnlace("B", "C", false);
        CaminhoMinimo alternativa = rede.menorCaminho("A", "D");
        verificar(alternativa.caminho().equals(List.of("A", "D")),
                "Deve redirecionar pelo enlace A-D");
        verificar(Math.abs(alternativa.latenciaTotalMs() - 10.0) < 1e-6,
                "Latencia alternativa deve ser 10.0 ms");

        // Desativando D, nao deve haver rota
        rede.definirStatusEquipamento("D", Status.OFFLINE);
        CaminhoMinimo semRota = rede.menorCaminho("A", "D");
        verificar(!semRota.encontrado(), "Destino offline nao deve ter caminho");
        verificar(semRota.caminho().isEmpty(), "Caminho deve ser vazio");

        // Mesmo no de origem e destino
        CaminhoMinimo proprio = rede.menorCaminho("A", "A");
        verificar(proprio.encontrado() && proprio.latenciaTotalMs() == 0.0
                && proprio.caminho().equals(List.of("A")),
                "Origem igual ao destino deve ter custo zero");

        // Grafo direcionado
        Rede dir = new Rede("Direcionada", true);
        dir.cadastrarEquipamento(new Equipamento("X"));
        dir.cadastrarEquipamento(new Equipamento("Y"));
        dir.adicionarEnlace("X", "Y", 3.0, 1000, true);
        verificar(dir.menorCaminho("X", "Y").encontrado(), "X -> Y deve existir");
        verificar(!dir.menorCaminho("Y", "X").encontrado(), "Y -> X nao deve existir");

        System.out.println("OK: Dijkstra, menor latencia, failover, no offline e direcionado");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}