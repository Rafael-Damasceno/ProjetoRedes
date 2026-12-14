import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;
import estruturas.MatrizAdjacencia;

import java.util.List;

public class MatrizAdjacenciaTest {
    public static void main(String[] args) {
        Rede rede = new Rede("Nao Direcionada");
        rede.cadastrarEquipamento(new Equipamento("A"));
        rede.cadastrarEquipamento(new Equipamento("B"));
        rede.cadastrarEquipamento(new Equipamento("C"));
        rede.adicionarEnlace("A", "B", 2.5, 1000, true);
        rede.adicionarEnlace("B", "C", 4.0, 100, false);

        MatrizAdjacencia matOperacional = rede.gerarMatrizAdjacencia(true);
        verificar(matOperacional.ordem() == 3, "Matriz deve ter 3 vertices");
        verificar(matOperacional.existeAresta("A", "B"), "Aresta A-B deve existir");
        verificar(matOperacional.existeAresta("B", "A"), "Matriz nao direcionada deve ser simetrica");
        verificar(matOperacional.obterPeso("A", "B") == 2.5, "Peso deve ser a latencia 2.5");
        verificar(!matOperacional.existeAresta("B", "C"), "Enlace inativo nao entra no modo operacional");
        verificar(matOperacional.obterPeso("B", "C") == MatrizAdjacencia.SEM_CONEXAO,
                "Sem conexao deve retornar +Infinito");

        MatrizAdjacencia matCompleta = rede.gerarMatrizAdjacencia(false);
        verificar(matCompleta.existeAresta("B", "C"), "Modo completo inclui enlaces inativos");

        rede.definirStatusEquipamento("B", Status.OFFLINE);
        MatrizAdjacencia matPosFalha = rede.gerarMatrizAdjacencia(true);
        verificar(!matPosFalha.existeAresta("A", "B"), "Enlace ligado a no offline nao opera");

        Rede dir = new Rede("Direcionada", true);
        dir.cadastrarEquipamento(new Equipamento("X"));
        dir.cadastrarEquipamento(new Equipamento("Y"));
        dir.adicionarEnlace("X", "Y", 1.5, 1000, true);

        MatrizAdjacencia matDir = dir.gerarMatrizAdjacencia(true);
        verificar(matDir.existeAresta("X", "Y"), "X -> Y deve existir");
        verificar(!matDir.existeAresta("Y", "X"), "Y -> X nao deve existir em matriz direcionada");
        verificar(matDir.obterVizinhos("X").equals(List.of("Y")), "Vizinhos de X deve ser Y");
        verificar(matDir.obterVizinhos("Y").isEmpty(), "Y nao possui vizinhos de saida");
        verificar(!dir.compararRepresentacoes().isBlank(), "Comparativo deve ser gerado");

        System.out.println("OK: matriz de adjacencia, simetria, assimetria e comparativo");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}