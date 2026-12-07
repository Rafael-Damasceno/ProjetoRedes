package dominio;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Modulo responsavel pela descoberta automatica (simulada, real ou via arquivo)
 * e cadastro de equipamentos na Rede.
 */
public class DescobertaRede {

    /**
     * Simula uma varredura ICMP/ARP em uma faixa de IPs (ex: 10.0.0.1 a 10.0.0.8)
     * e cadastra automaticamente os hosts ativos na rede.
     *
     * @return lista dos equipamentos descobertos nesta varredura
     */
    public List<Equipamento> descobrirSimulado(Rede rede) {
        Map<String, Equipamento> hostsAtivos = Map.of(
            "10.0.0.1", new Equipamento("RTR-01", "10.0.0.1", TipoEquipamento.ROTEADOR, "Backbone", 1),
            "10.0.0.2", new Equipamento("SW-02", "10.0.0.2", TipoEquipamento.SWITCH, "Setor A", 5),
            "10.0.0.3", new Equipamento("SV-03", "10.0.0.3", TipoEquipamento.SERVIDOR, "Data Center", 2),
            "10.0.0.4", new Equipamento("AP-04", "10.0.0.4", TipoEquipamento.ACCESS_POINT, "Setor B", 8),
            "10.0.0.5", new Equipamento("FW-05", "10.0.0.5", TipoEquipamento.FIREWALL, "Perimetro", 1),
            "10.0.0.8", new Equipamento("SW-06", "10.0.0.8", TipoEquipamento.SWITCH, "Setor B", 4)
        );

        List<Equipamento> descobertos = new ArrayList<>();
        System.out.println("Iniciando varredura na sub-rede 10.0.0.1 - 10.0.0.8...");

        for (int host = 1; host <= 8; host++) {
            String ip = "10.0.0." + host;
            Equipamento encontrado = hostsAtivos.get(ip);

            if (encontrado != null) {
                encontrado.setStatus(Status.ONLINE);
                rede.cadastrarEquipamento(encontrado);
                descobertos.add(encontrado);
                System.out.println("  [OK] Host ativo em " + ip + " -> " + encontrado.getId()
                        + " (" + encontrado.getTipo() + ")");
            } else {
                System.out.println("  [--] Sem resposta em " + ip);
            }
        }

        return descobertos;
    }

    /**
     * Varre uma faixa real de IPs na rede local (ex: prefixo "192.168.1", inicio 1, fim 20).
     * Dispositivos que responderem ao ping/TCP echo sao cadastrados automaticamente.
     */
    public List<Equipamento> descobrirNaRedeLocal(Rede rede, String prefixoSubrede,
                                                  int inicio, int fim, int timeoutMs) {
        List<Equipamento> descobertos = new ArrayList<>();
        System.out.println("Varrendo rede real " + prefixoSubrede + "." + inicio + " ate ." + fim + "...");

        for (int i = inicio; i <= fim; i++) {
            String ip = prefixoSubrede + "." + i;
            try {
                InetAddress endereco = InetAddress.getByName(ip);
                if (endereco.isReachable(timeoutMs)) {
                    String hostname = endereco.getHostName();
                    String id = hostname.equals(ip) ? "HOST-" + i : hostname;
                    TipoEquipamento tipo = (i == 1) ? TipoEquipamento.ROTEADOR : TipoEquipamento.SERVIDOR;
                    int prioridade = (i == 1) ? 1 : 5;

                    Equipamento eq = new Equipamento(id, ip, tipo, "Rede Local", prioridade);
                    eq.setStatus(Status.ONLINE);
                    rede.cadastrarEquipamento(eq);
                    descobertos.add(eq);

                    System.out.println("  [ONLINE] " + ip + " (" + id + ")");
                }
            } catch (IOException ignored) {
                // Ignora timeouts ou IPs inacessiveis
            }
        }

        return descobertos;
    }

    /**
     * Importa e cadastra equipamentos a partir de um arquivo CSV.
     * Formato esperado por linha: id;ip;TIPO;setor;prioridade
     * Exemplo: RTR-01;10.0.0.1;ROTEADOR;Backbone;1
     */
    public List<Equipamento> descobrirPorArquivo(Rede rede, Path caminhoArquivo) throws IOException {
        List<Equipamento> descobertos = new ArrayList<>();
        List<String> linhas = Files.readAllLines(caminhoArquivo);

        for (String linha : linhas) {
            linha = linha.trim();
            if (linha.isEmpty() || linha.startsWith("#")) {
                continue;
            }
            String[] partes = linha.split(";");
            if (partes.length < 5) {
                continue;
            }

            String id = partes[0].trim();
            String ip = partes[1].trim();
            TipoEquipamento tipo = TipoEquipamento.valueOf(partes[2].trim().toUpperCase());
            String setor = partes[3].trim();
            int prioridade = Integer.parseInt(partes[4].trim());

            Equipamento eq = new Equipamento(id, ip, tipo, setor, prioridade);
            rede.cadastrarEquipamento(eq);
            descobertos.add(eq);
        }

        return descobertos;
    }

    /**
     * Simula a descoberta de enlaces fisicos/logicos (ex: via LLDP/CDP)
     * entre os equipamentos ja cadastrados na rede.
     */
    public void descobrirEnlacesSimulados(Rede rede) {
        System.out.println("Descobrindo enlaces de topologia (LLDP/CDP)...");
        conectarSeExistir(rede, "FW-05", "RTR-01", 1.2, 10000, true);
        conectarSeExistir(rede, "RTR-01", "SV-03", 0.8, 10000, true);
        conectarSeExistir(rede, "RTR-01", "SW-02", 2.5, 1000, true);
        conectarSeExistir(rede, "RTR-01", "SW-06", 3.1, 1000, true);
        conectarSeExistir(rede, "SW-06", "AP-04", 4.5, 300, true);
        // Enlace redundante desativado para demonstrar estado inativo no mapa
        conectarSeExistir(rede, "SW-02", "SW-06", 12.0, 100, false);
    }

    private void conectarSeExistir(Rede rede, String origem, String destino,
                                   double latenciaMs, double bandaMbps, boolean ativo) {
        if (rede.buscarEquipamento(origem) != null && rede.buscarEquipamento(destino) != null) {
            rede.adicionarEnlace(origem, destino, latenciaMs, bandaMbps, ativo);
            System.out.println("  [LINK] " + origem + " <--> " + destino
                    + " (" + latenciaMs + " ms | " + (int) bandaMbps + " Mbps | "
                    + (ativo ? "ATIVO" : "INATIVO") + ")");
        }
    }
}