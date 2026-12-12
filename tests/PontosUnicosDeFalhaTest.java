import dominio.DescobertaRede;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;

import java.util.List;

public class PontosUnicosDeFalhaTest {
    public static void main(String[] args) {
        Rede campus = new Rede("Campus");
        DescobertaRede descoberta = new DescobertaRede();
        descoberta.descobrirSimulado(campus);
        descoberta.descobrirEnlacesSimulados(campus);

        verificar(campus.pontosUnicosDeFalha().equals(List.of("RTR-01", "SW-06")),
                "Roteador e switch devem ser pontos únicos de falha");
        verificar(campus.componentesConexos().size() == 1,
                "A análise não pode alterar a topologia");

        campus.definirStatusEquipamento("SW-06", Status.OFFLINE);
        verificar(campus.pontosUnicosDeFalha().equals(List.of("RTR-01")),
                "Pontos críticos devem ser recalculados após falha de um nó");
        campus.definirStatusEquipamento("SW-06", Status.ONLINE);
        verificar(campus.pontosUnicosDeFalha().equals(List.of("RTR-01", "SW-06")),
                "Pontos críticos devem voltar após restauração");

        Rede ciclo = new Rede("Ciclo");
        for (String id : List.of("A", "B", "C")) {
            ciclo.cadastrarEquipamento(new Equipamento(id));
        }
        ciclo.adicionarEnlace("A", "B", 1, 100, true);
        ciclo.adicionarEnlace("B", "C", 1, 100, true);
        verificar(ciclo.pontosUnicosDeFalha().equals(List.of("B")),
                "B deve ser crítico em uma cadeia");
        ciclo.adicionarEnlace("A", "C", 1, 100, true);
        verificar(ciclo.pontosUnicosDeFalha().isEmpty(),
                "Um ciclo oferece caminho alternativo");

        System.out.println("OK: pontos únicos de falha, restauração e caminho redundante");
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
