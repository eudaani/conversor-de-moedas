import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import com.google.gson.*;

// =========================
// Cliente de API ExchangeRate
// =========================
class ExchangeRateClient {
    private static final String BASE_URL = "https://v6.exchangerate-api.com/v6";
    private final String apiKey;
    private final HttpClient http;

    ExchangeRateClient(String apiKey) {
        this.apiKey = apiKey;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    // Busca taxas: /v6/{apiKey}/latest/{base}
    public String getLatestRatesJson(String base) throws IOException, InterruptedException {
        String url = String.format("%s/%s/latest/%s", BASE_URL, apiKey, base);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            return resp.body();
        } else {
            throw new IOException("Erro HTTP " + resp.statusCode() + ": " + resp.body());
        }
    }
}

// =========================
// DTO do JSON retornado
// =========================
class RatesResponse {
    String result;
    String base_code;
    Map<String, Double> conversion_rates;
}

// =========================
// Parser com Gson
// =========================
class JsonRateParser {
    private final Gson gson = new Gson();

    public RatesResponse parseRates(String json) {
        return gson.fromJson(json, RatesResponse.class);
    }

    public OptionalDouble extractRate(RatesResponse rr, String symbol) {
        if (rr == null || rr.conversion_rates == null) return OptionalDouble.empty();
        Double v = rr.conversion_rates.get(symbol.toUpperCase(Locale.ROOT));
        return (v == null) ? OptionalDouble.empty() : OptionalDouble.of(v);
    }
}

// =========================
// Conversor
// =========================
class CurrencyConverter {
    private final ExchangeRateClient client;
    private final JsonRateParser parser;

    CurrencyConverter(ExchangeRateClient client, JsonRateParser parser) {
        this.client = client;
        this.parser = parser;
    }

    public BigDecimal convert(BigDecimal amount, String from, String to)
            throws IOException, InterruptedException {
        if (from.equalsIgnoreCase(to)) return amount;

        String json = client.getLatestRatesJson(from);
        RatesResponse rr = parser.parseRates(json);

        OptionalDouble rateOpt = parser.extractRate(rr, to);
        if (rateOpt.isEmpty()) throw new IOException("Taxa não encontrada para " + from + " -> " + to);

        BigDecimal rate = BigDecimal.valueOf(rateOpt.getAsDouble());
        return amount.multiply(rate);
    }

    public Map<String, BigDecimal> getRatesFromBase(String base, Collection<String> symbols)
            throws IOException, InterruptedException {
        String json = client.getLatestRatesJson(base);
        RatesResponse rr = parser.parseRates(json);
        Map<String, BigDecimal> out = new LinkedHashMap<>();
        if (rr.conversion_rates != null) {
            for (String s : symbols) {
                Double v = rr.conversion_rates.get(s);
                if (v != null) {
                    out.put(s, BigDecimal.valueOf(v));
                }
            }
        }
        return out;
    }
}

// =========================
// Interface Console
// =========================
public class CurrencyConverterApp {
    private static final Set<String> SUPPORTED = Set.of("USD", "EUR", "BRL", "GBP", "JPY", "ARS", "CAD");

    private static void printHeader() {
        System.out.println("============================================");
        System.out.println("    CONVERSOR DE MOEDAS (ExchangeRate-API)  ");
        System.out.println("============================================\n");
    }

    private static void printMenu() {
        System.out.println("\nEscolha uma opção:");
        System.out.println(" 1) USD -> BRL");
        System.out.println(" 2) BRL -> USD");
        System.out.println(" 3) EUR -> BRL");
        System.out.println(" 4) BRL -> EUR");
        System.out.println(" 5) USD -> EUR");
        System.out.println(" 6) EUR -> USD");
        System.out.println(" 7) Conversão livre (qualquer par)");
        System.out.println(" 8) Ver taxas a partir de uma base");
        System.out.println(" 9) Sair");
        System.out.print("Opção: ");
    }

    private static BigDecimal readAmount(Scanner sc) {
        while (true) {
            System.out.print("Informe o valor: ");
            String line = sc.nextLine().trim().replace(",", ".");
            try {
                return new BigDecimal(line);
            } catch (NumberFormatException ex) {
                System.out.println("Valor inválido, tente novamente.");
            }
        }
    }

    private static String readCurrency(Scanner sc, String label) {
        while (true) {
            System.out.print(label + " (USD, BRL, EUR...): ");
            String code = sc.nextLine().trim().toUpperCase(Locale.ROOT);
            if (code.matches("^[A-Z]{3}$")) return code;
            System.out.println("Código inválido.");
        }
    }

    private static void doFixedConversion(Scanner sc, CurrencyConverter converter, String from, String to) {
        try {
            BigDecimal amount = readAmount(sc);
            BigDecimal result = converter.convert(amount, from, to).setScale(4, RoundingMode.HALF_UP);
            System.out.printf("%s %.2f = %.4f %s%n", from, amount, result, to);
        } catch (Exception e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    private static void doFreeConversion(Scanner sc, CurrencyConverter converter) {
        try {
            String from = readCurrency(sc, "Moeda origem");
            String to = readCurrency(sc, "Moeda destino");
            BigDecimal amount = readAmount(sc);
            BigDecimal result = converter.convert(amount, from, to).setScale(4, RoundingMode.HALF_UP);
            System.out.printf("%s %.2f = %.4f %s%n", from, amount, result, to);
        } catch (Exception e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    private static void doShowRates(Scanner sc, CurrencyConverter converter) {
        try {
            String base = readCurrency(sc, "Base");
            Map<String, BigDecimal> rates = converter.getRatesFromBase(base, SUPPORTED);
            System.out.println("Taxas atuais para 1 " + base + ":");
            rates.forEach((sym, rate) ->
                    System.out.printf("  %s: %.6f%n", sym, rate));
        } catch (Exception e) {
            System.out.println("Erro ao buscar taxas: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        printHeader();

        String apiKey = "96ac5626d55eeb01871430c4"; // sua chave
        ExchangeRateClient client = new ExchangeRateClient(apiKey);
        JsonRateParser parser = new JsonRateParser();
        CurrencyConverter converter = new CurrencyConverter(client, parser);

        try (Scanner sc = new Scanner(System.in)) {
            while (true) {
                printMenu();
                String opt = sc.nextLine().trim();
                switch (opt) {
                    case "1" -> doFixedConversion(sc, converter, "USD", "BRL");
                    case "2" -> doFixedConversion(sc, converter, "BRL", "USD");
                    case "3" -> doFixedConversion(sc, converter, "EUR", "BRL");
                    case "4" -> doFixedConversion(sc, converter, "BRL", "EUR");
                    case "5" -> doFixedConversion(sc, converter, "USD", "EUR");
                    case "6" -> doFixedConversion(sc, converter, "EUR", "USD");
                    case "7" -> doFreeConversion(sc, converter);
                    case "8" -> doShowRates(sc, converter);
                    case "9" -> {
                        System.out.println("Até mais!");
                        return;
                    }
                    default -> System.out.println("Opção inválida.");
                }
            }
        }
    }
}









