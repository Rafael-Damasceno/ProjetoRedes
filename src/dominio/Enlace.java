package dominio;

public record Enlace(
        String origem,
        String destino,
        double latenciaMs,
        double larguraBandaMbps,
        boolean ativo) {
}


