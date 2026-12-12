package dominio;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Mantém e salva os eventos da simulação em um arquivo de texto legível. */
public class HistoricoRede {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final Path arquivo;
    private final List<String> eventos = new ArrayList<>();

    public HistoricoRede(Path arquivo) {
        this.arquivo = arquivo;
        if (arquivo != null && Files.exists(arquivo)) {
            try {
                eventos.addAll(Files.readAllLines(arquivo, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException("Não foi possível ler o histórico: " + arquivo, e);
            }
        }
    }

    public void registrar(String descricao, List<String> afetados,
                         List<String> setores, List<String> recuperados) {
        String linha = FORMATO.format(LocalDateTime.now()) + " | " + descricao
                + " | afetados: " + formatar(afetados)
                + " | setores: " + formatar(setores)
                + " | recuperados: " + formatar(recuperados);
        if (arquivo != null) {
            try {
                Path pasta = arquivo.toAbsolutePath().getParent();
                if (pasta != null) Files.createDirectories(pasta);
                Files.writeString(arquivo, linha + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                throw new UncheckedIOException("Não foi possível salvar o histórico: " + arquivo, e);
            }
        }
        eventos.add(linha);
    }

    public List<String> listar() {
        return List.copyOf(eventos);
    }

    private static String formatar(List<String> itens) {
        return itens.isEmpty() ? "nenhum" : String.join(", ", itens);
    }
}
