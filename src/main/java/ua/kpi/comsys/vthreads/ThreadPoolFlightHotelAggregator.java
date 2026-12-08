package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolFlightHotelAggregator implements FlightHotelAggregator, AutoCloseable {

    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            100, 100, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());

    @Override
    public AggregatedResult aggregateOffers(SearchQuery query) {
        long startedAt = System.nanoTime();
        SearchQuery.validate(query);

        List<Callable<List<TravelOffer>>> tasks = new ArrayList<>();
        for (TravelProvider provider : TravelProvider.values()) {
            tasks.add(() -> provider.fetchOffers(query));
        }

        List<TravelOffer> offers = new ArrayList<>();
        try {
            for (Future<List<TravelOffer>> future : executor.invokeAll(tasks)) {
                try {
                    offers.addAll(future.get());
                } catch (ExecutionException ignored) {
                    // Пропускаємо результат провайдера, який завершився з помилкою.
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Агрегацію перервано", exception);
        }

        String traceId = "TRACE-FLIGHT-" + UUID.randomUUID();
        long executionTimeMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
        return new AggregatedResult(traceId, query, List.copyOf(offers), executionTimeMs);
    }

    @Override
    public void close() {
        executor.close();
    }
}