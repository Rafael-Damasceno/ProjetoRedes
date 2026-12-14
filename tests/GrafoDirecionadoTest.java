import dominio.Equipamento;
import dominio.Rede;

import java.util.List;
import java.util.Set;

public class GrafoDirecionadoTest {
    public static void main(String[] args) {
        Rede rede = new Rede("Firewall Direcionado", true);
        rede.cadastrarEquipamento(new Equipamento("A"));
        rede.cadastrarEquipamento(new Equipamento("B"));
        rede.cadastrarEquipamento(new Equipamento("C"));

        rede.adicionarEnlace("A", "B", 1.0, 1000, true);
        rede.adicionarEnlace("B", "C", 2.0, 1000, true);

        verificar(rede.isDirecionado(), "Rede deve ser direcionada");
        verificar(rede.buscarEnlace("A", "B") != null, "Enlace A -> B deve existir");
        verificar(rede.buscarEnlace("B", "A") == null, "Enlace reverso B -> A não deve existir");

        verificar(rede.percorrerEmLargura("A").equals(List.of("A", "B", "C")),
                "A deve alcançar B e C");
        verificar(rede.percorrerEmLargura("C").equals(List.of("C")),
                "C não deve alcançar A nem B");

        rede.definirReferencia("A");
        verificar(rede.analisarImpacto().equipamentosSemAcesso().isEmpty(),
                "Todos são alcançáveis a partir de A");

        rede.definirReferencia("C");
        verificar(Set.copyOf(rede.analisarImpacto().equipamentosSemAcesso()).equals(Set.of("A", "B")),
                "A partir de C, A e B são inalcançáveis");

        rede.adicionarEnlace("B", "A", 15.0, 100, true);
        verificar(rede.buscarEnlace("A", "B").latenciaMs() == 1.0, "Latência A -> B preservada");
        verificar(rede.buscarEnlace("B", "A").latenciaMs() == 15.0, "Latência B -> A independente");

        System.out.println("OK: grafo direcionado, assimetria de enlaces e BFS direcionada");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}