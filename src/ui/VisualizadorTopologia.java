package ui;

import dominio.AnaliseImpacto;
import dominio.AnaliseRedundancia;
import dominio.CaminhoMinimo;
import dominio.Enlace;
import dominio.Equipamento;
import dominio.Rede;
import dominio.Status;
import dominio.TipoEquipamento;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Interface grafica em Java Swing para visualizacao interativa da topologia da Rede.
 */
public class VisualizadorTopologia extends JPanel {
    private static final int RAIO_NO = 28;

    private final Rede rede;
    private final Map<String, Point> posicoes = new HashMap<>();
    private final JLabel barraStatus;
    private final JTextArea diagnostico = new JTextArea();
    private final JTextArea metricas = new JTextArea();
    private final JTextArea historico = new JTextArea();
    private Set<String> pontosCriticos = Set.of();
    private Set<String> semAcesso = Set.of();
    private List<String> rotaDestacada = List.of();
    private Set<String> enlacesRota = Set.of();

    private String noSelecionado = null;
    private String noArrastado = null;
    private Point offsetArrasto = new Point(0, 0);

    public VisualizadorTopologia(Rede rede, JLabel barraStatus) {
        this.rede = rede;
        this.barraStatus = barraStatus;
        setPreferredSize(new Dimension(960, 640));
        setBackground(new Color(245, 247, 250));

        calcularLayoutCircular(960, 600);
        configurarInteracaoMouse();
        configurarAreaTexto(diagnostico, 13);
        configurarAreaTexto(metricas, 12);
        configurarAreaTexto(historico, 12);
        atualizarDiagnostico();
        atualizarMetricas();
        atualizarHistorico();
    }

    private static void configurarAreaTexto(JTextArea area, int tamanhoFonte) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("SansSerif", Font.PLAIN, tamanhoFonte));
        area.setBackground(new Color(245, 247, 250));
    }

    private void atualizarDiagnostico() {
        List<List<String>> componentes = rede.componentesConexos();
        List<String> criticos = rede.pontosUnicosDeFalha();
        pontosCriticos = Set.copyOf(criticos);
        AnaliseImpacto impacto = rede.analisarImpacto();
        semAcesso = Set.copyOf(impacto.equipamentosSemAcesso());
        List<String> offline = rede.listarEquipamentos().stream()
                .filter(e -> e.getStatus() == Status.OFFLINE)
                .map(Equipamento::getId).sorted().toList();
        StringBuilder texto = new StringBuilder("ANÁLISE DE CONECTIVIDADE\n\n");
        texto.append(componentes.size()).append(componentes.size() == 1
                ? " componente conexo\n" : " componentes conexos\n");
        if (componentes.isEmpty()) {
            texto.append("Nenhum equipamento disponível.\n");
        }
        for (int i = 0; i < componentes.size(); i++) {
            List<String> grupo = componentes.get(i);
            texto.append("\nGrupo ").append(i + 1).append(" (")
                    .append(grupo.size()).append("): ")
                    .append(String.join(", ", grupo)).append('\n');
        }
        texto.append("\nNós offline: ")
                .append(offline.isEmpty() ? "nenhum" : String.join(", ", offline))
                .append("\n\nPontos únicos de falha: ")
                .append(criticos.isEmpty() ? "nenhum" : String.join(", ", criticos))
                .append("\n\nREFERÊNCIA DE ACESSO: ")
                .append(impacto.referencia() == null ? "não definida" : impacto.referencia())
                .append(impacto.referencia() != null && !impacto.referenciaDisponivel()
                        ? " (offline)" : "")
                .append("\nSem acesso: ")
                .append(impacto.equipamentosSemAcesso().isEmpty()
                        ? "nenhum" : String.join(", ", impacto.equipamentosSemAcesso()))
                .append("\nSetores afetados: ")
                .append(impacto.setoresAfetados().isEmpty()
                        ? "nenhum" : String.join(", ", impacto.setoresAfetados()))
                .append("\n\nContorno amarelo: ponto crítico.")
                .append("\nContorno roxo: sem acesso à referência.")
                .append("\nLinha azul: menor caminho (Dijkstra).");
        diagnostico.setText(texto.toString());
        diagnostico.setCaretPosition(0);
    }

    private void atualizarMetricas() {
        Map<String, Double> centralidade = rede.centralidadeIntermediacao();
        AnaliseRedundancia redundancia = rede.detectarCiclosERedundancia();

        StringBuilder texto = new StringBuilder("CENTRALIDADE DE INTERMEDIAÇÃO\n(Algoritmo de Brandes)\n\n");
        if (centralidade.isEmpty()) {
            texto.append("Nenhum equipamento ativo.\n");
        } else {
            for (Map.Entry<String, Double> entry : centralidade.entrySet()) {
                texto.append(String.format("• %-8s : %.2f%n", entry.getKey(), entry.getValue()));
            }
        }

        texto.append("\n────────────────────────\n");
        texto.append("CICLOS E REDUNDÂNCIA (DFS)\n\n");
        texto.append("Possui ciclos: ").append(redundancia.possuiCiclos() ? "Sim" : "Não").append('\n');
        if (!redundancia.ciclos().isEmpty()) {
            for (int i = 0; i < redundancia.ciclos().size(); i++) {
                List<String> ciclo = redundancia.ciclos().get(i);
                List<String> fechado = new ArrayList<>(ciclo);
                fechado.add(ciclo.get(0));
                texto.append("  Ciclo ").append(i + 1).append(": ")
                        .append(String.join(" → ", fechado)).append('\n');
            }
        }
        texto.append("\nEnlaces redundantes:\n");
        if (redundancia.enlacesRedundantes().isEmpty()) {
            texto.append("  nenhum\n");
        } else {
            for (String link : redundancia.enlacesRedundantes()) {
                texto.append("  • ").append(link).append('\n');
            }
        }

        texto.append("\n────────────────────────\n");
        texto.append("REPRESENTAÇÃO EM MEMÓRIA\n\n");
        texto.append(rede.compararRepresentacoes());

        metricas.setText(texto.toString());
        metricas.setCaretPosition(0);
    }

    private void atualizarHistorico() {
        List<String> eventos = rede.listarHistorico();
        if (eventos.isEmpty()) {
            historico.setText("Nenhuma falha ou restauração registrada.");
        } else {
            StringBuilder texto = new StringBuilder();
            for (int i = eventos.size() - 1; i >= 0; i--) {
                texto.append(eventos.get(i)).append("\n\n");
            }
            historico.setText(texto.toString());
        }
        historico.setCaretPosition(0);
    }

    private void destacarRota(CaminhoMinimo rota) {
        if (rota == null || !rota.encontrado()) {
            rotaDestacada = List.of();
            enlacesRota = Set.of();
            return;
        }
        rotaDestacada = rota.caminho();
        Set<String> pares = new HashSet<>();
        for (int i = 0; i < rotaDestacada.size() - 1; i++) {
            pares.add(chavePar(rotaDestacada.get(i), rotaDestacada.get(i + 1)));
        }
        enlacesRota = pares;
    }

    private String chavePar(String a, String b) {
        if (rede.isDirecionado()) {
            return a + "->" + b;
        }
        return a.compareTo(b) <= 0 ? a + "<->" + b : b + "<->" + a;
    }

    private void atualizarPainel() {
        atualizarDiagnostico();
        atualizarMetricas();
        atualizarHistorico();
        repaint();
    }

    private void calcularLayoutCircular(int largura, int altura) {
        List<Equipamento> lista = rede.listarEquipamentos();
        int total = lista.size();
        if (total == 0) return;

        int centroX = largura / 2;
        int centroY = altura / 2 + 10;
        int raioLayout = Math.min(largura, altura) / 2 - 120;

        for (int i = 0; i < total; i++) {
            double angulo = (2 * Math.PI * i / total) - (Math.PI / 2);
            int x = centroX + (int) (raioLayout * Math.cos(angulo));
            int y = centroY + (int) (raioLayout * Math.sin(angulo));
            posicoes.put(lista.get(i).getId(), new Point(x, y));
        }
    }

    private void configurarInteracaoMouse() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                String clicado = encontrarNoEm(e.getPoint());
                noSelecionado = clicado;
                noArrastado = clicado;

                if (clicado != null) {
                    Point p = posicoes.get(clicado);
                    offsetArrasto = new Point(e.getX() - p.x, e.getY() - p.y);
                    Equipamento eq = rede.buscarEquipamento(clicado);
                    if (eq != null) {
                        barraStatus.setText(" Selecionado: " + eq);
                    }
                } else {
                    barraStatus.setText(" Dica: arraste os nos para reorganizar a topologia ou clique para inspecionar.");
                }
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (noArrastado != null) {
                    int novoX = Math.max(50, Math.min(getWidth() - 50, e.getX() - offsetArrasto.x));
                    int novoY = Math.max(70, Math.min(getHeight() - 60, e.getY() - offsetArrasto.y));
                    posicoes.put(noArrastado, new Point(novoX, novoY));
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                noArrastado = null;
            }
        };

        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    private String encontrarNoEm(Point clique) {
        for (Map.Entry<String, Point> entry : posicoes.entrySet()) {
            if (clique.distance(entry.getValue()) <= RAIO_NO) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        desenharCabecalhoELegenda(g2);

        List<Equipamento> equipamentos = rede.listarEquipamentos();
        if (equipamentos.isEmpty()) {
            g2.setColor(Color.DARK_GRAY);
            g2.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2.drawString("Nenhum equipamento cadastrado na rede.", getWidth() / 2 - 150, getHeight() / 2);
            return;
        }

        // 1. Desenha todos os enlaces primeiro (ficam atras dos nos)
        for (Enlace enlace : rede.listarEnlaces()) {
            Point p1 = posicoes.get(enlace.origem());
            Point p2 = posicoes.get(enlace.destino());
            if (p1 != null && p2 != null) {
                desenharEnlace(g2, enlace, p1, p2);
            }
        }

        // 2. Desenha os equipamentos (nos)
        for (Equipamento eq : equipamentos) {
            Point p = posicoes.get(eq.getId());
            if (p != null) {
                desenharEquipamento(g2, eq, p, eq.getId().equals(noSelecionado));
            }
        }
    }

    private void desenharCabecalhoELegenda(Graphics2D g2) {
        g2.setColor(new Color(30, 41, 59));
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString("Topologia: " + rede.getNome()
                + "  (" + rede.totalEquipamentos() + " nos | "
                + rede.listarEnlaces().size() + " enlaces)", 20, 30);

        // Legenda de status no canto superior direito
        int xLegenda = getWidth() - 340;
        desenharItemLegenda(g2, xLegenda, 22, new Color(46, 125, 50), "Online");
        desenharItemLegenda(g2, xLegenda + 95, 22, new Color(239, 108, 0), "Degradado");
        desenharItemLegenda(g2, xLegenda + 210, 22, new Color(198, 40, 40), "Offline");
    }

    private void desenharItemLegenda(Graphics2D g2, int x, int y, Color cor, String texto) {
        g2.setColor(cor);
        g2.fillOval(x, y - 10, 12, 12);
        g2.setColor(new Color(51, 65, 85));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString(texto, x + 17, y);
    }

    private void desenharEnlace(Graphics2D g2, Enlace enlace, Point p1, Point p2) {
        boolean operacional = rede.enlaceOperacional(enlace);
        boolean noOffline = enlace.ativo() && !operacional;
        boolean naRota = operacional && enlacesRota.contains(chavePar(enlace.origem(), enlace.destino()));
        if (naRota) {
            g2.setColor(new Color(37, 99, 235));
            g2.setStroke(new BasicStroke(4.2f));
        } else if (operacional) {
            g2.setColor(new Color(100, 116, 139));
            float espessura = enlace.larguraBandaMbps() >= 10000 ? 3.2f : 2.0f;
            g2.setStroke(new BasicStroke(espessura));
        } else {
            g2.setColor(noOffline ? new Color(148, 163, 184) : new Color(220, 38, 38));
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10.0f, new float[]{8.0f, 6.0f}, 0.0f));
        }

        g2.drawLine(p1.x, p1.y, p2.x, p2.y);
        if (rede.isDirecionado()) {
            desenharSeta(g2, p1, p2);
        }
        g2.setStroke(new BasicStroke(1.0f));

        // Etiqueta no meio da linha com latencia e banda
        int midX = (p1.x + p2.x) / 2;
        int midY = (p1.y + p2.y) / 2;
        String rotulo = operacional
                ? String.format("%.1fms | %dMbps", enlace.latenciaMs(), (int) enlace.larguraBandaMbps())
                : noOffline ? "NÓ OFFLINE" : "INATIVO";

        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(rotulo) + 8;
        int h = fm.getHeight();

        g2.setColor(new Color(255, 255, 255, 230));
        g2.fillRoundRect(midX - w / 2, midY - h / 2, w, h, 6, 6);
        g2.setColor(naRota ? new Color(29, 78, 216)
                : operacional ? new Color(51, 65, 85)
                : noOffline ? new Color(71, 85, 105) : new Color(185, 28, 28));
        g2.drawString(rotulo, midX - w / 2 + 4, midY + fm.getAscent() / 2 - 2);
    }

    private void desenharSeta(Graphics2D g2, Point p1, Point p2) {
        double dx = p2.x - p1.x;
        double dy = p2.y - p1.y;
        double distancia = Math.hypot(dx, dy);
        if (distancia <= RAIO_NO * 2) return;

        double angulo = Math.atan2(dy, dx);
        int pontaX = (int) (p2.x - RAIO_NO * Math.cos(angulo));
        int pontaY = (int) (p2.y - RAIO_NO * Math.sin(angulo));

        int tamanhoSeta = 11;
        double abertura = Math.toRadians(25);

        int x1 = (int) (pontaX - tamanhoSeta * Math.cos(angulo - abertura));
        int y1 = (int) (pontaY - tamanhoSeta * Math.sin(angulo - abertura));
        int x2 = (int) (pontaX - tamanhoSeta * Math.cos(angulo + abertura));
        int y2 = (int) (pontaY - tamanhoSeta * Math.sin(angulo + abertura));

        g2.fillPolygon(new int[]{pontaX, x1, x2}, new int[]{pontaY, y1, y2}, 3);
    }

    private void desenharEquipamento(Graphics2D g2, Equipamento eq, Point p, boolean selecionado) {
        Color corStatus = corPorStatus(eq.getStatus());

        // Destaque de selecao
        if (selecionado) {
            g2.setColor(new Color(37, 99, 235, 70));
            g2.fillOval(p.x - RAIO_NO - 7, p.y - RAIO_NO - 7, (RAIO_NO + 7) * 2, (RAIO_NO + 7) * 2);
        }

        if (semAcesso.contains(eq.getId())) {
            g2.setColor(new Color(124, 58, 237));
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawOval(p.x - RAIO_NO - 9, p.y - RAIO_NO - 9,
                    (RAIO_NO + 9) * 2, (RAIO_NO + 9) * 2);
            g2.setStroke(new BasicStroke(1.0f));
        }

        if (pontosCriticos.contains(eq.getId())) {
            g2.setColor(new Color(234, 179, 8));
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawOval(p.x - RAIO_NO - 4, p.y - RAIO_NO - 4,
                    (RAIO_NO + 4) * 2, (RAIO_NO + 4) * 2);
            g2.setStroke(new BasicStroke(1.0f));
        }

        // Circulo principal
        g2.setColor(corStatus);
        g2.fillOval(p.x - RAIO_NO, p.y - RAIO_NO, RAIO_NO * 2, RAIO_NO * 2);

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawOval(p.x - RAIO_NO, p.y - RAIO_NO, RAIO_NO * 2, RAIO_NO * 2);

        // Sigla do tipo dentro do circulo
        String sigla = siglaPorTipo(eq.getTipo());
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(sigla, p.x - fm.stringWidth(sigla) / 2, p.y + fm.getAscent() / 2 - 2);

        // Informacoes abaixo do no
        String titulo = eq.getId() + " [P" + eq.getPrioridade() + "]";
        String subtitulo = eq.getIp() + " (" + eq.getSetor() + ")";

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        fm = g2.getFontMetrics();
        g2.setColor(new Color(15, 23, 42));
        g2.drawString(titulo, p.x - fm.stringWidth(titulo) / 2, p.y + RAIO_NO + 16);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        fm = g2.getFontMetrics();
        g2.setColor(new Color(71, 85, 105));
        g2.drawString(subtitulo, p.x - fm.stringWidth(subtitulo) / 2, p.y + RAIO_NO + 31);
    }

    private Color corPorStatus(Status status) {
        if (status == null) return Color.GRAY;
        return switch (status) {
            case ONLINE -> new Color(46, 125, 50);
            case DEGRADADO -> new Color(239, 108, 0);
            case OFFLINE -> new Color(198, 40, 40);
        };
    }

    private String siglaPorTipo(TipoEquipamento tipo) {
        if (tipo == null) return "EQP";
        return switch (tipo) {
            case ROTEADOR -> "RTR";
            case SWITCH -> "SW";
            case SERVIDOR -> "SRV";
            case ACCESS_POINT -> "AP";
            case FIREWALL -> "FW";
        };
    }

    /**
     * Abre a janela grafica exibindo a topologia da rede informada.
     */
    public static void exibir(Rede rede) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Visualizador de Topologia - " + rede.getNome());
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());

            JLabel status = new JLabel(" Dica: arraste os nos para reorganizar a topologia ou clique para inspecionar.");
            status.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            status.setFont(new Font("SansSerif", Font.PLAIN, 12));

            String referenciaInicial = rede.listarEquipamentos().stream()
                    .filter(e -> e.getTipo() == TipoEquipamento.ROTEADOR)
                    .map(Equipamento::getId).sorted().findFirst()
                    .orElseGet(() -> rede.listarEquipamentos().stream()
                            .map(Equipamento::getId).sorted().findFirst().orElse(null));
            if (referenciaInicial != null) rede.definirReferencia(referenciaInicial);
            VisualizadorTopologia painel = new VisualizadorTopologia(rede, status);
            List<Enlace> opcoesEnlaces = List.copyOf(rede.listarEnlaces());
            String seta = rede.isDirecionado() ? " → " : " ↔ ";
            JComboBox<String> seletor = new JComboBox<>();
            for (Enlace enlace : opcoesEnlaces) {
                seletor.addItem(enlace.origem() + seta + enlace.destino());
            }
            JButton alternar = new JButton("Interromper / restaurar enlace");
            alternar.setEnabled(!opcoesEnlaces.isEmpty());
            alternar.addActionListener(evento -> {
                int indice = seletor.getSelectedIndex();
                if (indice < 0) return;
                Enlace escolhido = opcoesEnlaces.get(indice);
                Enlace atual = rede.buscarEnlace(escolhido.origem(), escolhido.destino());
                if (atual == null) return;
                try {
                    rede.definirEstadoEnlace(atual.origem(), atual.destino(), !atual.ativo());
                    status.setText(" Enlace " + atual.origem() + seta + atual.destino()
                            + (atual.ativo() ? " interrompido." : " restaurado."));
                } catch (UncheckedIOException erro) {
                    status.setText(" Falha ao salvar histórico: " + erro.getMessage());
                }
                painel.destacarRota(null);
                painel.atualizarPainel();
            });

            JComboBox<String> seletorNo = new JComboBox<>();
            rede.listarEquipamentos().stream().map(Equipamento::getId).sorted()
                    .forEach(seletorNo::addItem);
            Map<String, Status> statusAntesFalha = new HashMap<>();
            JButton alternarNo = new JButton("Desativar / reativar nó");
            alternarNo.setEnabled(seletorNo.getItemCount() > 0);
            alternarNo.addActionListener(evento -> {
                String id = (String) seletorNo.getSelectedItem();
                Equipamento equipamento = rede.buscarEquipamento(id);
                if (equipamento == null) return;
                boolean estavaOffline = equipamento.getStatus() == Status.OFFLINE;
                try {
                    if (estavaOffline) {
                        Status anterior = statusAntesFalha.getOrDefault(id, Status.ONLINE);
                        statusAntesFalha.remove(id);
                        rede.definirStatusEquipamento(id, anterior);
                    } else {
                        statusAntesFalha.put(id, equipamento.getStatus());
                        rede.definirStatusEquipamento(id, Status.OFFLINE);
                    }
                    status.setText(" Nó " + id + (estavaOffline ? " reativado." : " desativado."));
                } catch (UncheckedIOException erro) {
                    status.setText(" Falha ao salvar histórico: " + erro.getMessage());
                }
                painel.destacarRota(null);
                painel.atualizarPainel();
            });

            JComboBox<String> seletorReferencia = new JComboBox<>();
            rede.listarEquipamentos().stream().map(Equipamento::getId).sorted()
                    .forEach(seletorReferencia::addItem);
            if (referenciaInicial != null) seletorReferencia.setSelectedItem(referenciaInicial);
            seletorReferencia.addActionListener(evento -> {
                String id = (String) seletorReferencia.getSelectedItem();
                if (id == null) return;
                rede.definirReferencia(id);
                painel.atualizarDiagnostico();
                painel.repaint();
                status.setText(" Referência de acesso: " + id);
            });

            // Consulta interativa de menor caminho (Dijkstra)
            JComboBox<String> seletorOrigem = new JComboBox<>();
            JComboBox<String> seletorDestino = new JComboBox<>();
            List<String> idsOrdenados = rede.listarEquipamentos().stream()
                    .map(Equipamento::getId).sorted().collect(Collectors.toList());
            for (String id : idsOrdenados) {
                seletorOrigem.addItem(id);
                seletorDestino.addItem(id);
            }
            if (idsOrdenados.size() > 1) {
                seletorDestino.setSelectedIndex(idsOrdenados.size() - 1);
            }
            JButton calcularRota = new JButton("Calcular rota");
            calcularRota.setEnabled(idsOrdenados.size() > 1);
            calcularRota.addActionListener(evento -> {
                String origem = (String) seletorOrigem.getSelectedItem();
                String destino = (String) seletorDestino.getSelectedItem();
                if (origem == null || destino == null) return;
                CaminhoMinimo rota = rede.menorCaminho(origem, destino);
                painel.destacarRota(rota);
                painel.repaint();
                if (rota.encontrado()) {
                    status.setText(String.format(" Menor caminho: %s | Latência: %.1f ms (%d saltos)",
                            String.join(" → ", rota.caminho()), rota.latenciaTotalMs(), rota.saltos()));
                } else {
                    status.setText(" Sem rota operacional entre " + origem + " e " + destino + ".");
                }
            });

            JPanel controleEnlace = new JPanel();
            controleEnlace.add(new JLabel("Enlace:"));
            controleEnlace.add(seletor);
            controleEnlace.add(alternar);
            JPanel controleNo = new JPanel();
            controleNo.add(new JLabel("Nó:"));
            controleNo.add(seletorNo);
            controleNo.add(alternarNo);
            JPanel controleReferencia = new JPanel();
            controleReferencia.add(new JLabel("Referência:"));
            controleReferencia.add(seletorReferencia);
            JPanel controleRota = new JPanel();
            controleRota.add(new JLabel("Menor caminho:"));
            controleRota.add(seletorOrigem);
            controleRota.add(new JLabel("→"));
            controleRota.add(seletorDestino);
            controleRota.add(calcularRota);

            JPanel controles = new JPanel(new GridLayout(2, 2));
            controles.add(controleEnlace);
            controles.add(controleNo);
            controles.add(controleReferencia);
            controles.add(controleRota);

            JPanel lateral = new JPanel(new BorderLayout());
            lateral.setPreferredSize(new Dimension(295, 640));
            lateral.setBorder(BorderFactory.createEmptyBorder(20, 12, 12, 12));
            JTabbedPane abas = new JTabbedPane();
            abas.addTab("Diagnóstico", new JScrollPane(painel.diagnostico));
            abas.addTab("Métricas", new JScrollPane(painel.metricas));
            abas.addTab("Histórico", new JScrollPane(painel.historico));
            abas.setSelectedIndex(0);
            lateral.add(abas, BorderLayout.CENTER);

            frame.add(controles, BorderLayout.NORTH);
            frame.add(painel, BorderLayout.CENTER);
            frame.add(lateral, BorderLayout.EAST);
            frame.add(status, BorderLayout.SOUTH);

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}