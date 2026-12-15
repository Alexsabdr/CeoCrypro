package util;

import dto.Candle;
import dto.PricePoint;
import model.Coin;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PriceHistory {

    public static final int MAX_POINTS = 360;

    private final Map<Long, Deque<PricePoint>> history = new ConcurrentHashMap<>();

    public void record(List<Coin> coins) {
        long now = System.currentTimeMillis();
        for (Coin coin : coins) {
            if (coin.getPrice() == null) {
                continue;
            }
            Deque<PricePoint> points = history.computeIfAbsent(coin.getId(), id -> new ArrayDeque<>());
            synchronized (points) {
                points.addLast(new PricePoint(now, coin.getPrice()));
                while (points.size() > MAX_POINTS) {
                    points.removeFirst();
                }
            }
        }
    }

    public void preload(Long coinId, List<PricePoint> points) {
        Deque<PricePoint> deque = history.computeIfAbsent(coinId, id -> new ArrayDeque<>());
        synchronized (deque) {
            deque.clear();
            deque.addAll(points);
            while (deque.size() > MAX_POINTS) {
                deque.removeFirst();
            }
        }
    }

    public List<PricePoint> get(Long coinId) {
        Deque<PricePoint> points = history.get(coinId);
        if (points == null) {
            return Collections.emptyList();
        }
        synchronized (points) {
            return new ArrayList<>(points);
        }
    }

    public List<Candle> candles(Long coinId, long intervalMs) {
        List<Candle> result = new ArrayList<>();
        long bucket = -1;
        BigDecimal open = null;
        BigDecimal high = null;
        BigDecimal low = null;
        BigDecimal close = null;

        for (PricePoint point : get(coinId)) {
            long start = point.time() / intervalMs * intervalMs;

            if (start != bucket) {
                if (bucket != -1) {
                    result.add(new Candle(bucket, open, high, low, close));
                }
                bucket = start;
                open = point.price();
                high = point.price();
                low = point.price();
            }
            high = high.max(point.price());
            low = low.min(point.price());
            close = point.price();
        }

        if (bucket != -1) {
            result.add(new Candle(bucket, open, high, low, close));
        }
        return result;
    }
}
