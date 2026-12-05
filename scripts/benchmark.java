import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;

public class benchmark {
    private static final String REQUEST = """
            {"faceValue":1000,"annualCouponRate":0.05,"annualYield":0.045,
             "issueDate":"2024-01-01","settlementDate":"2025-01-01",
             "maturityDate":"2030-01-01","couponFrequency":2,
             "dayCountConvention":"ACT_365F"}
            """;
    private static final int WARMUP_REQUESTS = 200;
    private static final int MEASURED_REQUESTS = 1_000;

    public static void main(String[] args) throws Exception {
        URI endpoint = URI.create(args.length == 0
                ? "http://localhost:8080/api/v1/bonds/price"
                : args[0].replaceAll("/+$", "") + "/api/v1/bonds/price");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(REQUEST))
                .build();

        for (int i = 0; i < WARMUP_REQUESTS; i++) {
            send(client, request);
        }

        long[] latencyNanos = new long[MEASURED_REQUESTS];
        long runStart = System.nanoTime();
        for (int i = 0; i < MEASURED_REQUESTS; i++) {
            long requestStart = System.nanoTime();
            send(client, request);
            latencyNanos[i] = System.nanoTime() - requestStart;
        }
        long elapsedNanos = System.nanoTime() - runStart;
        Arrays.sort(latencyNanos);

        System.out.printf("JDK: %s (%s)%n", Runtime.version(), System.getProperty("java.vm.name"));
        System.out.printf("Endpoint: %s%n", endpoint);
        System.out.printf("Requests: %d warm-up, %d measured, sequential%n",
                WARMUP_REQUESTS, MEASURED_REQUESTS);
        System.out.printf("Elapsed: %.2f s%n", elapsedNanos / 1_000_000_000.0);
        System.out.printf("Throughput: %.2f requests/s%n",
                MEASURED_REQUESTS * 1_000_000_000.0 / elapsedNanos);
        System.out.printf("Latency: p50 %.3f ms, p95 %.3f ms, p99 %.3f ms%n",
                percentileMillis(latencyNanos, 50),
                percentileMillis(latencyNanos, 95),
                percentileMillis(latencyNanos, 99));
    }

    private static void send(HttpClient client, HttpRequest request) throws Exception {
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200 || !response.body().contains("\"cleanPrice\"")) {
            throw new IllegalStateException(
                    "Pricing request failed: HTTP " + response.statusCode() + " " + response.body());
        }
    }

    private static double percentileMillis(long[] sortedNanos, int percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * sortedNanos.length) - 1;
        return sortedNanos[Math.max(0, index)] / 1_000_000.0;
    }
}
