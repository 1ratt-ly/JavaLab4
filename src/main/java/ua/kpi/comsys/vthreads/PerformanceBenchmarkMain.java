package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class PerformanceBenchmarkMain {

    private static final int WARMUP_REQUESTS = 1_000;
    private static final int MEASURED_REQUESTS = 10_000;

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        SearchQuery query = new SearchQuery("KBP", "LHR", LocalDate.now().plusDays(1));

        try (ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            try (ThreadPoolFlightHotelAggregator aggregator = new ThreadPoolFlightHotelAggregator()) {
                measure("ThreadPool", aggregator, clients, query);
            }

            measure("CompletableFuture", new CompletableFutureFlightHotelAggregator(), clients, query);

            try (VirtualThreadFlightHotelAggregator aggregator = new VirtualThreadFlightHotelAggregator()) {
                measure("Virtual Threads", aggregator, clients, query);
            }
        }
    }

    private static void measure(String name, FlightHotelAggregator aggregator,
                                ExecutorService clients, SearchQuery query)
            throws InterruptedException, ExecutionException {
        System.out.println("Running " + name + "...");
        runRequests(aggregator, clients, query, WARMUP_REQUESTS);

        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        threads.resetPeakThreadCount();

        long startedAt = System.nanoTime();
        long[] latencies = runRequests(aggregator, clients, query, MEASURED_REQUESTS);
        double totalSeconds = (System.nanoTime() - startedAt) / 1_000_000_000.0;

        int peakThreads = threads.getPeakThreadCount();
        Runtime runtime = Runtime.getRuntime();
        double heapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024.0 * 1024);

        Arrays.sort(latencies);
        System.out.printf(
                "Total: %.2f s, throughput: %.2f ops/sec%n" +
                        "Latency: p50=%.2f ms, p95=%.2f ms, p99=%.2f ms%n" +
                        "Peak platform threads: %d, heap: %.2f MiB%n%n",
                totalSeconds, MEASURED_REQUESTS / totalSeconds,
                percentileMs(latencies, 0.50), percentileMs(latencies, 0.95),
                percentileMs(latencies, 0.99), peakThreads, heapMb);
    }

    private static long[] runRequests(FlightHotelAggregator aggregator, ExecutorService clients,
                                      SearchQuery query, int count)
            throws InterruptedException, ExecutionException {
        List<Future<Long>> requests = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            long submittedAt = System.nanoTime();
            requests.add(clients.submit(() -> {
                aggregator.aggregateOffers(query);
                return System.nanoTime() - submittedAt;
            }));
        }

        long[] latencies = new long[count];
        for (int i = 0; i < count; i++) {
            latencies[i] = requests.get(i).get();
        }
        return latencies;
    }

    private static double percentileMs(long[] sortedLatencies, double percentile) {
        int index = (int) Math.ceil(percentile * sortedLatencies.length) - 1;
        return sortedLatencies[index] / 1_000_000.0;
    }
}