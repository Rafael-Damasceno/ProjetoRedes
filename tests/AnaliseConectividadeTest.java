import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;
import java.util.Set;

public class AnaliseConectividadeTest {
    public static void main(String[] args) {
        Rede rede = new Rede("Teste");
        for (String id : List.of("A", "B", "C", "D")) {
            rede.cadastrarEquipamento(new Equipamento(id));
        }
        rede.adicionarEnlace("A", "B", 1, 100, true);
        rede.adicionarEnlace("B", "C", 1, 100, true);
        rede.adicionarEnlace("C", "D", 1, 100, true);
        rede.adicionarEnlace("A", "D", 1, 100, false);

        verificar(rede.componentesConexos().size() == 1, "Rede inicial deve estar conectada");
        verificar(Set.copyOf(rede.percorrerEmLargura("A")).equals(Set.of("A", "B", "C", "D")),
                "BFS deve alcançar todos os equipamentos");
        verificar(rede.percorrerEmLargura("X").isEmpty(), "Origem inexistente deve retornar vazio");

        verificar(rede.definirEstadoEnlace("B", "C", false), "Enlace deve existir");
        verificar(rede.componentesConexos().equals(List.of(List.of("A", "B"), List.of("C", "D"))),
                "Falha deve dividir a rede em dois grupos");
        verificar(Set.copyOf(rede.percorrerEmLargura("A")).equals(Set.of("A", "B")),
                "BFS não pode atravessar enlace inativo");
        verificar(!rede.definirEstadoEnlace("A", "C", false), "Não pode criar enlace inexistente");

        verificar(rede.definirEstadoEnlace("B", "C", true), "Enlace deve ser restaurado");
        verificar(rede.componentesConexos().size() == 1, "Restauração deve reconectar a rede");

        verificar(rede.definirStatusEquipamento("C", Status.OFFLINE), "Nó deve existir");
        verificar(rede.obterEnlacesDoEquipamento("C").stream()
                        .noneMatch(rede::enlaceOperacional),
                "Enlaces ligados ao nó offline não devem operar");
        verificar(rede.componentesConexos().equals(List.of(List.of("A", "B"), List.of("D"))),
                "Equipamento offline não pode ser percorrido nem unir grupos");
        verificar(rede.percorrerEmLargura("C").isEmpty(), "BFS não inicia em equipamento offline");
        verificar(!rede.definirStatusEquipamento("X", Status.OFFLINE),
                "Não pode alterar nó inexistente");
        verificar(rede.definirStatusEquipamento("C", Status.ONLINE), "Nó deve ser reativado");
        verificar(rede.componentesConexos().size() == 1, "Reativação deve reconectar a rede");
        verificar(new Rede("Vazia").componentesConexos().isEmpty(), "Rede vazia não tem grupos");

        System.out.println("OK: conectividade, falha, restauração, equipamento offline e rede vazia");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
