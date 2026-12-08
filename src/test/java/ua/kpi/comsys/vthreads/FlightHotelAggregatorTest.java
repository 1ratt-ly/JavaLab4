package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightHotelAggregatorTest {

    @Test
    void aggregatesOnThreadPool() {
        try (ThreadPoolFlightHotelAggregator aggregator = new ThreadPoolFlightHotelAggregator()) {
            checkAggregator(aggregator);
        }
    }

    @Test
    void aggregatesWithCompletableFuture() {
        checkAggregator(new CompletableFutureFlightHotelAggregator());
    }

    @Test
    void aggregatesOnVirtualThreads() {
        try (VirtualThreadFlightHotelAggregator aggregator = new VirtualThreadFlightHotelAggregator()) {
            checkAggregator(aggregator);
        }
    }

    private void checkAggregator(FlightHotelAggregator aggregator) {
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        SearchQuery query = new SearchQuery("KBP", "LHR", tomorrow);
        AggregatedResult result = aggregator.aggregateOffers(query);

        assertEquals(query, result.query());
        assertTrue(result.traceId().startsWith("TRACE-FLIGHT-"));
        assertTrue(result.executionTimeMs() >= 0);
        assertTrue(result.offers().size() <= 3);

        for (TravelOffer offer : result.offers()) {
            assertTrue(offer.price().compareTo(BigDecimal.valueOf(50)) >= 0);
            assertTrue(offer.price().compareTo(BigDecimal.valueOf(2500)) <= 0);
            assertTrue(offer.rating() >= 1.0 && offer.rating() <= 5.0);
        }

        assertThrows(IllegalArgumentException.class,
                () -> aggregator.aggregateOffers(new SearchQuery("kbp", "LHR", tomorrow)));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.aggregateOffers(new SearchQuery("KBP", "KBP", tomorrow)));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.aggregateOffers(new SearchQuery("KBP", "LHR", today)));
    }
}