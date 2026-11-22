package property;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiClient {
    private static final String BASE_URL = "https://api.infrai.cc";
    private static final Pattern OK = Pattern.compile("\\\"ok\\\"\\s*:\\s*(true|false)");
    private static final Pattern ERROR_CODE = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private static final Pattern VALUE = Pattern.compile("\\\"(key_secret|key_id|key|id|user_id|webhook_id)\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String key;

    public InfraiClient(String key) { this.key = key; }

    public record ScopedKey(String id, String key) {}

    public ScopedKey createScopedKey(String tenantId) throws IOException, InterruptedException, InfraiException {
        String body = "{\"project_id\":\"" + json(tenantId) + "\",\"name\":\"" + json(tenantId + " property key")
                + "\",\"scopes\":[\"property.tenant\"],\"idempotency_key\":\"tenant-" + json(tenantId) + "-key\"}";
        String envelope = request("POST", "/v1/account/keys/create", body, null);
        return new ScopedKey(value(envelope, "key_id"), value(envelope, "key_secret"));
    }

    public String createUser(String email, String name, String idempotencyKey) throws IOException, InterruptedException, InfraiException {
        String body = "{\"email\":\"" + json(email) + "\",\"name\":\"" + json(name)
                + "\",\"idempotency_key\":\"" + json(idempotencyKey) + "\"}";
        return request("POST", "/v1/auth/user/create", body, "user_id");
    }

    private String request(String method, String path, String body, String wanted) throws IOException, InterruptedException, InfraiException {
        // Authorization: Bearer
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            Matcher ok = OK.matcher(envelope);
            boolean successful = ok.find() && Boolean.parseBoolean(ok.group(1));
            if (response.statusCode() == 429) {
                long delay = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L << attempt);
                Thread.sleep(Math.min(delay, 8) * 1000L);
                continue;
            }
            if (!successful) {
                Matcher code = ERROR_CODE.matcher(envelope);
                throw new InfraiException(code.find() ? code.group(1) : "REQUEST_REJECTED", envelope, response.statusCode());
            }
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return wanted == null ? envelope : value(envelope, wanted);
            }
            throw new IOException("HTTP " + response.statusCode());
        }
        throw new IOException("request retry budget exhausted");
    }

    private static String value(String envelope, String wanted) {
        Matcher value = VALUE.matcher(envelope);
        while (value.find()) if (value.group(1).equals(wanted)) return value.group(2);
        return envelope;
    }

    private static String json(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
