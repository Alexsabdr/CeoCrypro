package util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dto.PricePoint;
import model.Coin;
import repository.CoinRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class MarketDataLoader {

    private static final Logger LOG = Logger.getLogger(MarketDataLoader.class.getName());

    private static final String KLINE_URL = "https://api.bybit.com/v5/market/kline?category=spot&interval=1&limit=30&symbol=";
    private static final Duration TIMEOUT = Duration.ofSeconds(4);
    private static final long MINUTE = 60_000;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public int load(List<Coin> coins, CoinRepository coinRepository, PriceHistory priceHistory) {
        int loaded = 0;
        for (Coin coin : coins) {
            if ("USDT".equalsIgnoreCase(coin.getSymbol())) {
                continue;
            }
            List<PricePoint> points;
            try {
                points = fetchHistory(coin.getSymbol().toUpperCase() + "USDT");
            } catch (IOException e) {
                LOG.warning("Не удалось загрузить цены с Bybit (" + e + "), используем цены из базы");
                return loaded;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return loaded;
            }
            if (points.isEmpty()) {
                LOG.info("Монеты " + coin.getSymbol() + " нет на Bybit, оставляем цену из базы");
                continue;
            }

            BigDecimal lastPrice = points.get(points.size() - 1).price();
            coinRepository.updatePrice(coin.getId(), lastPrice);
            priceHistory.preload(coin.getId(), points);
            loaded++;
        }
        LOG.info("Цены с Bybit загружены для " + loaded + " монет");
        return loaded;
    }

    private List<PricePoint> fetchHistory(String symbol) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(KLINE_URL + symbol))
                .timeout(TIMEOUT)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        List<PricePoint> points = new ArrayList<>();
        JsonNode root = objectMapper.readTree(response.body());
        if (response.statusCode() != 200 || root.path("retCode").asInt(-1) != 0) {
            return points;
        }
        JsonNode list = root.path("result").path("list");

        long now = System.currentTimeMillis();
        for (int i = list.size() - 1; i >= 0; i--) {
            JsonNode k = list.get(i);
            long start = k.get(0).asLong();
            BigDecimal open = new BigDecimal(k.get(1).asText());
            BigDecimal high = new BigDecimal(k.get(2).asText());
            BigDecimal low = new BigDecimal(k.get(3).asText());
            BigDecimal close = new BigDecimal(k.get(4).asText());

            boolean up = close.compareTo(open) >= 0;
            BigDecimal[] prices = up
                    ? new BigDecimal[]{open, low, high, close}
                    : new BigDecimal[]{open, high, low, close};
            for (int j = 0; j < prices.length; j++) {
                long time = Math.min(start + j * MINUTE / 4, now - 1);
                points.add(new PricePoint(time, prices[j]));
            }
        }
        return points;
    }
}
