package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public class CompletableFutureFlightHotelAggregator implements FlightHotelAggregator {

    @Override
    public AggregatedResult aggregateOffers(SearchQuery query) {
        return aggregateOffersAsync(query).join();
    }

    public CompletableFuture<AggregatedResult> aggregateOffersAsync(SearchQuery query) {
        long startedAt = System.nanoTime();
        SearchQuery.validate(query);

        List<CompletableFuture<List<TravelOffer>>> futures = new ArrayList<>();
        for (TravelProvider provider : TravelProvider.values()) {
            Executor delayedExecutor = CompletableFuture.delayedExecutor(
                    provider.randomDelayMs(), TimeUnit.MILLISECONDS);
            CompletableFuture<List<TravelOffer>> future = CompletableFuture
                    .supplyAsync(() -> provider.createOffers(query), delayedExecutor)
                    .exceptionally(exception -> List.of());
            futures.add(future);
        }

        return CompletableFuture.allOf(futures.toArray(CompletableFuture<?>[]::new))
                .thenApply(ignored -> {
                    List<TravelOffer> offers = new ArrayList<>();
                    for (CompletableFuture<List<TravelOffer>> future : futures) {
                        offers.addAll(future.join());
                    }

                    String traceId = "TRACE-FLIGHT-" + UUID.randomUUID();
                    long executionTimeMs =
                            TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
                    return new AggregatedResult(traceId, query, List.copyOf(offers), executionTimeMs);
                });
    }
}