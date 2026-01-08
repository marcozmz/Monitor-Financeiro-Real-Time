package MonitorInvestimentos;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws InterruptedException, IOException {
        String token = "[SEU TOKEN]";
        String[] meusFiis = {"MXRF11", "HGLG11", "VISC11"};

        HttpClient client = HttpClient.newHttpClient();
        Gson gson = new Gson();

        String urlMoeda = "https://economia.awesomeapi.com.br/last/USD-BRL,EUR-BRL";
        HttpRequest requestMoedas = HttpRequest.newBuilder().uri(URI.create(urlMoeda)).build();

        System.out.println("--- INICIANDO MONITORAMENTO ---");

        do {
            try {
                HttpResponse<String> respMoedas = client.send(requestMoedas, HttpResponse.BodyHandlers.ofString());

                Type type = new TypeToken<Map<String, Moeda>>(){}.getType();
                Map<String, Moeda> moedas = gson.fromJson(respMoedas.body(), type);

                System.out.println("\n=== CÂMBIO AGORA ===");
                System.out.println("Dólar: R$ " + moedas.get("USDBRL").bid);
                System.out.println("Euro:  R$ " + moedas.get("EURBRL").bid);
                System.out.println("====================\n");

                for (String ticker : meusFiis) {
                    String url = "https://brapi.dev/api/quote/" + ticker + "?token=" + token;
                    HttpRequest requestFii = HttpRequest.newBuilder().uri(URI.create(url)).build();

                    HttpResponse<String> responseFii = client.send(requestFii, HttpResponse.BodyHandlers.ofString());
                    RespostaAPI dados = gson.fromJson(responseFii.body(), RespostaAPI.class);

                    if (dados.results != null && !dados.results.isEmpty()) {
                        Ativo fii = dados.results.get(0);
                        System.out.println("Ticker: " + fii.symbol + " | Preço: R$ " + fii.regularMarketPrice);
                    }
                }

            } catch (Exception e) {
                System.out.println("Erro na rodada de monitoramento: " + e.getMessage());
            }

            System.out.println("\nAguardando 30 segundos para a próxima atualização...");
            Thread.sleep(30000);

        } while (true);
    }
}