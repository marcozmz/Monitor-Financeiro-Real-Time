package MonitorInvestimentos;

import MonitorInvestimentos.Ativo;
import MonitorInvestimentos.Moeda;
import MonitorInvestimentos.RespostaAPI;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

public class MonitorInterface extends JFrame {
    private DefaultTableModel modelo;
    private String token = "[SEU TOKEN]";
    private String[] meusFiis = {"MXRF11", "HGLG11", "VISC11"};
    private HttpClient client = HttpClient.newHttpClient();
    private Gson gson = new Gson();

    public MonitorInterface() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) { }

        setTitle("📊 Invest - Terminal");
        setSize(700, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel header = new JPanel();
        header.setBackground(new Color(33, 37, 41)); // Cor escura
        JLabel titulo = new JLabel("MONITOR DE MERCADO EM TEMPO REAL");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 18));
        header.add(titulo);
        add(header, BorderLayout.NORTH);

        String[] colunas = {"ATIVO", "VALOR ATUAL", "CATEGORIA"};
        modelo = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; } // Bloqueia edição
        };

        JTable tabela = new JTable(modelo);
        tabela.setRowHeight(30);
        tabela.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tabela.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        tabela.setDefaultRenderer(Object.class, centerRenderer);

        JScrollPane scrollPane = new JScrollPane(tabela);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(scrollPane, BorderLayout.CENTER);

        JLabel statusLabel = new JLabel(" Atualizando a cada 30s...");
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        add(statusLabel, BorderLayout.SOUTH);

        setVisible(true);

        new Thread(() -> {
            while (true) {
                atualizarDados();
                try {
                    Thread.sleep(30000);
                } catch (InterruptedException e) { e.printStackTrace(); }
            }
        }).start();
    }

    private void atualizarDados() {
        modelo.setRowCount(0);
        try {
            String urlMoeda = "https://economia.awesomeapi.com.br/last/USD-BRL,EUR-BRL";
            HttpRequest reqMoeda = HttpRequest.newBuilder().uri(URI.create(urlMoeda)).build();
            HttpResponse<String> respMoeda = client.send(reqMoeda, HttpResponse.BodyHandlers.ofString());

            java.lang.reflect.Type type = new TypeToken<Map<String, Moeda>>(){}.getType();
            Map<String, Moeda> moedas = gson.fromJson(respMoeda.body(), type);

            adicionarLinhaFormatada("💵 Dólar", moedas.get("USDBRL").bid, "Câmbio");
            adicionarLinhaFormatada("💶 Euro", moedas.get("EURBRL").bid, "Câmbio");

            for (String ticker : meusFiis) {
                String url = "https://brapi.dev/api/quote/" + ticker + "?token=" + token;
                HttpRequest reqFii = HttpRequest.newBuilder().uri(URI.create(url)).build();
                HttpResponse<String> respFii = client.send(reqFii, HttpResponse.BodyHandlers.ofString());

                RespostaAPI dados = gson.fromJson(respFii.body(), RespostaAPI.class);
                if (dados.results != null && !dados.results.isEmpty()) {
                    Ativo fii = dados.results.getFirst();
                    adicionarLinhaFormatada("🏢 " + fii.symbol, String.valueOf(fii.regularMarketPrice), "FII");
                }
            }
        } catch (Exception e) {
            System.err.println("Erro: " + e.getMessage());
        }
    }

    private void adicionarLinhaFormatada(String nome, String valor, String tipo) {
        try {
            double v = Double.parseDouble(valor.replace(",", "."));
            String formatado = String.format("R$ %.2f", v);
            modelo.addRow(new Object[]{nome, formatado, tipo});
        } catch (Exception e) {
            modelo.addRow(new Object[]{nome, "R$ " + valor, tipo});
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MonitorInterface::new);
    }
}