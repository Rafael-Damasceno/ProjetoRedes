import dominio.AnaliseImpacto;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;
import dominio.TipoEquipamento;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ImpactoHistoricoTest {
    public static void main(String[] args) throws Exception {
        Path arquivo = Files.createTempFile("historico-rede-", ".txt");
        try {
            Rede rede = new Rede("Teste", arquivo);
            rede.cadastrarEquipamento(new Equipamento("A", "10.0.0.1",
                    TipoEquipamento.ROTEADOR, "Backbone", 1));
            rede.cadastrarEquipamento(new Equipamento("B", "10.0.0.2",
                    TipoEquipamento.SWITCH, "Setor B", 2));
            rede.cadastrarEquipamento(new Equipamento("C", "10.0.0.3",
                    TipoEquipamento.SERVIDOR, "Setor C", 3));
            rede.adicionarEnlace("A", "B", 1, 100, true);
            rede.adicionarEnlace("B", "C", 1, 100, true);
            rede.definirReferencia("A");

            verificar(rede.analisarImpacto().equipamentosSemAcesso().isEmpty(),
                    "Todos devem alcançar a referência inicialmente");
            rede.definirStatusEquipamento("B", Status.OFFLINE);
            AnaliseImpacto impacto = rede.analisarImpacto();
            verificar(impacto.equipamentosSemAcesso().equals(List.of("B", "C")),
                    "Falha do switch deve afetar o próprio nó e o servidor");
            verificar(impacto.setoresAfetados().equals(List.of("Setor B", "Setor C")),
                    "Setores afetados devem ser identificados");
            verificar(rede.listarHistorico().get(0).contains("afetados: B, C"),
                    "Histórico deve registrar novos afetados");

            rede.definirStatusEquipamento("B", Status.ONLINE);
            verificar(rede.analisarImpacto().equipamentosSemAcesso().isEmpty(),
                    "Restauração deve recuperar o acesso");
            verificar(rede.listarHistorico().get(1).contains("recuperados: B, C"),
                    "Histórico deve registrar recuperados");

            rede.definirEstadoEnlace("B", "C", false);
            verificar(rede.analisarImpacto().equipamentosSemAcesso().equals(List.of("C")),
                    "Queda do enlace deve afetar somente C");
            rede.definirStatusEquipamento("B", Status.OFFLINE);
            verificar(rede.listarHistorico().get(3).contains("afetados: B |"),
                    "Um nó já isolado não deve aparecer como novo afetado");
            rede.definirStatusEquipamento("B", Status.ONLINE);
            verificar(rede.analisarImpacto().equipamentosSemAcesso().equals(List.of("C")),
                    "C continua isolado enquanto o enlace está inativo");
            rede.definirEstadoEnlace("B", "C", true);
            rede.definirStatusEquipamento("A", Status.OFFLINE);
            verificar(rede.analisarImpacto().equipamentosSemAcesso().equals(List.of("A", "B", "C")),
                    "Referência offline deve deixar todos sem acesso");
            rede.definirStatusEquipamento("A", Status.ONLINE);
            verificar(rede.listarHistorico().size() == 8,
                    "Oito mudanças devem ser registradas");
            rede.definirEstadoEnlace("B", "C", true);
            verificar(rede.listarHistorico().size() == 8,
                    "Repetir o mesmo estado não deve criar evento");

            rede.cadastrarEquipamento(new Equipamento("D", "10.0.0.4",
                    TipoEquipamento.SERVIDOR, "Setor D", 4));
            verificar(rede.analisarImpacto().equipamentosSemAcesso().equals(List.of("D")),
                    "Novo equipamento isolado deve aparecer na análise");
            rede.adicionarEnlace("C", "D", 1, 100, true);
            verificar(rede.listarHistorico().get(9).contains("recuperados: D"),
                    "Novo enlace deve registrar a recuperação de D");
            verificar(rede.removerEquipamento("D"), "D deve ser removido");
            verificar(rede.listarHistorico().get(10).contains("Equipamento D removido"),
                    "Remoção deve aparecer no histórico");
            verificar(rede.listarHistorico().get(10).contains("recuperados: nenhum"),
                    "Equipamento removido não pode aparecer como recuperado");

            verificar(new Rede("Reaberta", arquivo).listarHistorico().size() == 11,
                    "Histórico deve ser carregado após reiniciar");
            verificar(Files.readAllLines(arquivo).size() == 11,
                    "Arquivo deve conter os onze eventos");
            System.out.println("OK: impacto, setores, recuperação e histórico persistente");
        } finally {
            Files.deleteIfExists(arquivo);
        }
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
