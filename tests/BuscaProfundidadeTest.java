import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;
import java.util.Set;

public class BuscaProfundidadeTest {
    public static void main(String[] args) {
        Rede rede = new Rede("Arvore DFS");
        for (String id : List.of("A", "B", "C", "D", "E")) {
            rede.cadastrarEquipamento(new Equipamento(id));
        }
        rede.adicionarEnlace("A", "B", 1, 100, true);
        rede.adicionarEnlace("A", "C", 1, 100, true);
        rede.adicionarEnlace("B", "D", 1, 100, true);
        rede.adicionarEnlace("B", "E", 1, 100, true);

        verificar(rede.percorrerEmProfundidade("A").equals(List.of("A", "B", "D", "E", "C")),
                "DFS deve aprofundar no ramo B antes de visitar C");
        verificar(rede.percorrerEmProfundidade("X").isEmpty(),
                "Origem inexistente deve retornar vazio");

        rede.definirEstadoEnlace("B", "E", false);
        verificar(rede.percorrerEmProfundidade("A").equals(List.of("A", "B", "D", "C")),
                "DFS nao deve atravessar enlace inativo");

        rede.definirStatusEquipamento("B", Status.OFFLINE);
        verificar(rede.percorrerEmProfundidade("A").equals(List.of("A", "C")),
                "DFS nao deve visitar equipamento offline");
        verificar(rede.percorrerEmProfundidade("B").isEmpty(),
                "DFS nao inicia em equipamento offline");

        Rede dir = new Rede("Direcionada DFS", true);
        dir.cadastrarEquipamento(new Equipamento("1"));
        dir.cadastrarEquipamento(new Equipamento("2"));
        dir.cadastrarEquipamento(new Equipamento("3"));
        dir.adicionarEnlace("1", "2", 1, 100, true);
        dir.adicionarEnlace("2", "3", 1, 100, true);

        verificar(Set.copyOf(dir.percorrerEmProfundidade("1")).equals(Set.of("1", "2", "3")),
                "DFS direcionada deve alcancar 1, 2 e 3");
        verificar(dir.percorrerEmProfundidade("3").equals(List.of("3")),
                "DFS direcionada deve respeitar sentido dos enlaces");

        System.out.println("OK: DFS, enlaces inativos, no offline e grafo direcionado");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}