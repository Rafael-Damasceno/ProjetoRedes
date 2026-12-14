package dominio;

import java.util.List;

/** Resultado do calculo de menor caminho (Dijkstra) entre dois equipamentos. */
public record CaminhoMinimo(
        String origem,
        String destino,
        boolean encontrado,
        List<String> caminho,
        double latenciaTotalMs,
        int saltos) {

    public CaminhoMinimo {
        caminho = List.copyOf(caminho);
    }
}