import dominio.AnaliseRedundancia;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;

public class CiclosRedundanciaTest {
    public static void main(String[] args) {
        Rede estrela = new Rede("Estrela");
        for (String id : List.of("CORE", "N1", "N2", "N3")) {
            estrela.cadastrarEquipamento(new Equipamento(id));
        }
        estrela.adicionarEnlace("CORE", "N1", 1.0, 1000, true);
        estrela.adicionarEnlace("CORE", "N2", 1.0, 1000, true);
        estrela.adicionarEnlace("CORE", "N3", 1.0, 1000, true);

        AnaliseRedundancia semCiclo = estrela.detectarCiclosERedundancia();
        verificar(!semCiclo.possuiCiclos(), "Topologia em estrela nao possui ciclos");
        verificar(semCiclo.enlacesRedundantes().isEmpty(), "Nao ha enlaces redundantes na estrela");

        // Fecha triangulo entre CORE, N1 e N2
        estrela.adicionarEnlace("N1", "N2", 1.0, 1000, true);
        AnaliseRedundancia comCiclo = estrela.detectarCiclosERedundancia();
        verificar(comCiclo.possuiCiclos(), "Anel CORE-N1-N2 deve ser detectado como ciclo");
        verificar(comCiclo.enlacesRedundantes().size() == 3,
                "Os 3 enlaces do triangulo possuem rota alternativa");

        // Desativando N2, o ciclo e a redundancia deixam de existir
        estrela.definirStatusEquipamento("N2", Status.OFFLINE);
        AnaliseRedundancia posFalha = estrela.detectarCiclosERedundancia();
        verificar(!posFalha.possuiCiclos(), "Com N2 offline nao ha mais ciclos operacionais");
        verificar(posFalha.enlacesRedundantes().isEmpty(), "Nao restam enlaces redundantes");

        // Grafo direcionado
        Rede dir = new Rede("Anel Direcionado", true);
        for (String id : List.of("A", "B", "C", "D")) {
            dir.cadastrarEquipamento(new Equipamento(id));
        }
        dir.adicionarEnlace("A", "B", 1.0, 1000, true);
        dir.adicionarEnlace("B", "C", 1.0, 1000, true);
        verificar(!dir.detectarCiclosERedundancia().possuiCiclos(),
                "Caminho A->B->C sem retorno nao forma ciclo direcionado");

        dir.adicionarEnlace("C", "A", 1.0, 1000, true);
        AnaliseRedundancia cicloDir = dir.detectarCiclosERedundancia();
        verificar(cicloDir.possuiCiclos(), "A->B->C->A deve formar ciclo direcionado");
        verificar(cicloDir.enlacesRedundantes().isEmpty(),
                "Ciclo direcionado simples nao oferece rota alternativa no mesmo sentido");

        // Adiciona rota paralela A -> D -> B tornando A -> B redundante
        dir.adicionarEnlace("A", "D", 1.0, 1000, true);
        dir.adicionarEnlace("D", "B", 1.0, 1000, true);
        AnaliseRedundancia redundanciaDir = dir.detectarCiclosERedundancia();
        verificar(redundanciaDir.enlacesRedundantes().equals(List.of("A → B")),
                "A -> B passa a ter rota alternativa A -> D -> B");

        System.out.println("OK: deteccao de ciclos por DFS e enlaces redundantes");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}