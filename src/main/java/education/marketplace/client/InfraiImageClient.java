package education.marketplace.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

public final class InfraiImageClient implements AssetTransformer {
    private static final int MAX_ATTEMPTS = 4;

    @FunctionalInterface
    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private final HttpClient http;
    private final ObjectMapper mapper;
    private final String baseUrl;
    private final String apiKey;
    private final Sleeper sleeper;

    public InfraiImageClient(
            HttpClient http,
            ObjectMapper mapper,
            String baseUrl,
            String apiKey,
            Sleeper sleeper) {
        this.http = http;
        this.mapper = mapper;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.sleeper = sleeper;
    }

    @Override
    public JsonNode resizeForMarketplace(byte[] image, String filename, String idempotencyKey) {
        String boundary = "infrai-" + UUID.randomUUID();
        byte[] body = multipart(boundary, image, filename, idempotencyKey);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/image/resize"))
                    .timeout(Duration.ofSeconds(45))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .method("POST", HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            HttpResponse<String> response = send(request);
            JsonNode envelope = decodeEnvelope(response.body(), response.statusCode());
            if (response.statusCode() == 429 && attempt + 1 < MAX_ATTEMPTS) {
                pause(response, attempt);
                continue;
            }
            if (!envelope.path("ok").asBoolean(false)) {
                JsonNode error = envelope.path("error");
                throw new InfraiException(error.path("code").asText("INFRAI_REJECTED"), response.statusCode(), error);
            }
            if (response.statusCode() >= 500) {
                throw new IllegalStateException("Image processing transport error: HTTP " + response.statusCode());
            }
            return envelope.path("data");
        }
        throw new IllegalStateException("Retry budget exhausted");
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Image processing transport error", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Image processing interrupted", e);
        }
    }

    private JsonNode decodeEnvelope(String body, int status) {
        try {
            return mapper.readTree(body);
        } catch (IOException e) {
            throw new IllegalStateException("Non-JSON response: HTTP " + status, e);
        }
    }

    private void pause(HttpResponse<?> response, int attempt) {
        long delayMillis = retryAfterMillis(response.headers().firstValue("Retry-After"))
                .orElse(250L * (1L << attempt));
        try {
            sleeper.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Retry interrupted", e);
        }
    }

    private Optional<Long> retryAfterMillis(Optional<String> header) {
        if (header.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Math.max(0L, Long.parseLong(header.get()) * 1000L));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    private byte[] multipart(String boundary, byte[] image, String filename, String idempotencyKey) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            field(out, boundary, "width", "1200");
            field(out, boundary, "height", "900");
            field(out, boundary, "fit", "cover");
            field(out, boundary, "enlarge", "false");
            field(out, boundary, "format", "webp");
            field(out, boundary, "idempotency_key", idempotencyKey);
            field(out, boundary, "store", "true");
            out.write(("--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"image\"; filename=\"" + safeFilename(filename) + "\"\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(image);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            return out.toByteArray();
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private void field(ByteArrayOutputStream out, String boundary, String name, String value) throws IOException {
        out.write(("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                + value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private String safeFilename(String filename) {
        return filename.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
