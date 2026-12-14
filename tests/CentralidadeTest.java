import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;
import java.util.Map;

public class CentralidadeTest {
    public static void main(String[] args) {
        Rede estrela = new Rede("Estrela");
        for (String id : List.of("CORE", "N1", "N2", "N3")) {
            estrela.cadastrarEquipamento(new Equipamento(id));
        }
        estrela.adicionarEnlace("CORE", "N1", 1.0, 1000, true);
        estrela.adicionarEnlace("CORE", "N2", 1.0, 1000, true);
        estrela.adicionarEnlace("CORE", "N3", 1.0, 1000, true);

        Map<String, Double> centEstrela = estrela.centralidadeIntermediacao();
        verificar(Math.abs(centEstrela.get("CORE") - 3.0) < 1e-6,
                "CORE intermedia os 3 pares entre N1, N2 e N3");
        verificar(Math.abs(centEstrela.get("N1")) < 1e-6,
                "Folhas devem ter centralidade zero");

        // Caminho alternativo mais rapido reduz centralidade do no antigo
        estrela.adicionarEnlace("N1", "N2", 0.5, 1000, true);
        Map<String, Double> centAtalho = estrela.centralidadeIntermediacao();
        verificar(Math.abs(centAtalho.get("CORE") - 2.0) < 1e-6,
                "Atalho N1-N2 reduz intermediacao de CORE para 2.0");

        // No offline nao participa do calculo
        estrela.definirStatusEquipamento("N3", Status.OFFLINE);
        Map<String, Double> centOffline = estrela.centralidadeIntermediacao();
        verificar(!centOffline.containsKey("N3"), "No offline nao aparece na centralidade");
        verificar(Math.abs(centOffline.get("CORE")) < 1e-6,
                "Sem N3, CORE nao intermedia mais os pares restantes");

        // Grafo direcionado A -> B -> C
        Rede dir = new Rede("Linha Direcionada", true);
        for (String id : List.of("A", "B", "C")) {
            dir.cadastrarEquipamento(new Equipamento(id));
        }
        dir.adicionarEnlace("A", "B", 1.0, 1000, true);
        dir.adicionarEnlace("B", "C", 1.0, 1000, true);

        Map<String, Double> centDir = dir.centralidadeIntermediacao();
        verificar(Math.abs(centDir.get("B") - 1.0) < 1e-6,
                "B intermedia o unico caminho direcionado A -> C");
        verificar(Math.abs(centDir.get("A")) < 1e-6 && Math.abs(centDir.get("C")) < 1e-6,
                "Extremos tem centralidade zero");

        System.out.println("OK: centralidade de intermediacao (Brandes) em grafos nao direcionados e direcionados");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}