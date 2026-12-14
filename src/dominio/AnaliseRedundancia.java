package dominio;

import java.util.List;

/** Resultado da deteccao de ciclos e caminhos redundantes na topologia. */
public record AnaliseRedundancia(
        boolean possuiCiclos,
        List<List<String>> ciclos,
        List<String> enlacesRedundantes) {

    public AnaliseRedundancia {
        ciclos = ciclos.stream().map(List::copyOf).toList();
        enlacesRedundantes = List.copyOf(enlacesRedundantes);
    }
}