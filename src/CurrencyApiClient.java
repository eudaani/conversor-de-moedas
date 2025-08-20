import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;

public class CurrencyApiClient {
    private static final String API_KEY = "96ac5626d55eeb01871430c4";
    private static final String BASE_URL = "https://v6.exchangerate-api.com/v6/";

    public static String getRates(String baseCurrency) {
        String url = BASE_URL + API_KEY + "/latest/" + baseCurrency;
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.body();
        } catch (Exception e) {
            System.out.println("Erro ao buscar taxas: " + e.getMessage());
            return null;
        }
    }
}