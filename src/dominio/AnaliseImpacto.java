package dominio;

import java.util.List;

/** Resultado do acesso dos equipamentos a uma referência da rede. */
public record AnaliseImpacto(
        String referencia,
        boolean referenciaDisponivel,
        List<String> equipamentosSemAcesso,
        List<String> setoresAfetados) {

    public AnaliseImpacto {
        equipamentosSemAcesso = List.copyOf(equipamentosSemAcesso);
        setoresAfetados = List.copyOf(setoresAfetados);
    }
}
