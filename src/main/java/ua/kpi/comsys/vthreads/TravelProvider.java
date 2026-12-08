package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

enum TravelProvider {
    SKYSCANNER("SkyScanner"),
    BOOKING("Booking"),
    EXPEDIA("Expedia");

    private final String providerName;

    TravelProvider(String providerName) {
        this.providerName = providerName;
    }

    List<TravelOffer> fetchOffers(SearchQuery query) throws InterruptedException {
        Thread.sleep(randomDelayMs());
        return createOffers(query);
    }

    int randomDelayMs() {
        return ThreadLocalRandom.current().nextInt(200, 801);
    }

    List<TravelOffer> createOffers(SearchQuery query) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (random.nextInt(100) < 15) {
            throw new RuntimeException("Provider timeout");
        }

        BigDecimal price = BigDecimal.valueOf(random.nextInt(5_000, 250_001), 2);
        double rating = random.nextInt(10, 51) / 10.0;
        String details = query.origin() + " - " + query.destination() + ", " + query.date();

        return List.of(new TravelOffer(providerName, price, rating, details));
    }
}