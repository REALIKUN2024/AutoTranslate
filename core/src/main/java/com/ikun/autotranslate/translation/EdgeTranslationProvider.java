package com.ikun.autotranslate.translation;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Microsoft Edge anonymous text translation endpoint. This is an experimental,
 * unofficial endpoint: it needs no key but has no service guarantee and may
 * rate-limit or change its response format. Failures are reported as normal
 * provider failures and the caller keeps the original text.
 */
public final class EdgeTranslationProvider implements TranslationProvider {
    public static final String ENDPOINT = "https://edge.microsoft.com/translate/translatetext";
    public static final int MAX_BATCH_UNITS = 12;
    public static final int MAX_BATCH_CHARS = 12000;
    private static final Gson GSON = new Gson();
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final URI endpoint;
    private final String targetLanguage;
    private final HttpClient client;

    public EdgeTranslationProvider(String targetLanguage) {
        this(targetLanguage, URI.create(ENDPOINT + "?to="
                + URLEncoder.encode(targetLanguage == null || targetLanguage.isBlank()
                ? "zh-Hans" : targetLanguage.trim(), StandardCharsets.UTF_8)
                + "&isEnterpriseClient=false"));
    }

    EdgeTranslationProvider(String targetLanguage, URI endpoint) {
        String target = targetLanguage == null || targetLanguage.isBlank()
                ? "zh-Hans" : targetLanguage.trim();
        this.targetLanguage = target;
        this.endpoint = endpoint;
        this.client = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String targetLanguage() {
        return targetLanguage;
    }

    @Override
    public String translate(String source) throws Exception {
        List<String> result = translateBatch(List.of(source));
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public int maxBatchSize() {
        return MAX_BATCH_UNITS;
    }

    @Override
    public int maxBatchChars() {
        return MAX_BATCH_CHARS;
    }

    @Override
    public List<String> translateBatch(List<String> sources) throws Exception {
        if (sources == null || sources.isEmpty()) {
            return List.of();
        }
        String body = GSON.toJson(sources);
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("User-Agent", "AutoTranslate/0.2.0")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Microsoft Edge translation endpoint returned HTTP " + response.statusCode());
        }
        return extractTranslations(response.body(), sources.size());
    }

    static List<String> extractTranslations(String responseBody, int expectedCount) throws IOException {
        try {
            JsonElement parsed = JsonParser.parseString(responseBody);
            if (!parsed.isJsonArray()) {
                throw new IOException("Microsoft Edge translation response is not an array");
            }
            JsonArray array = parsed.getAsJsonArray();
            if (array.size() != expectedCount) {
                throw new IOException("Microsoft Edge translation response count mismatch: expected "
                        + expectedCount + ", got " + array.size());
            }
            List<String> result = new ArrayList<>(expectedCount);
            for (JsonElement element : array) {
                if (!element.isJsonObject()) {
                    throw new IOException("Microsoft Edge translation entry is not an object");
                }
                JsonObject entry = element.getAsJsonObject();
                JsonElement translationsElement = entry.get("translations");
                if (translationsElement == null || !translationsElement.isJsonArray()
                        || translationsElement.getAsJsonArray().isEmpty()) {
                    throw new IOException("Microsoft Edge translation entry has no translations");
                }
                JsonElement translation = translationsElement.getAsJsonArray().get(0);
                if (!translation.isJsonObject()) {
                    throw new IOException("Microsoft Edge translation entry is malformed");
                }
                JsonElement text = translation.getAsJsonObject().get("text");
                if (text == null || text.isJsonNull() || !text.isJsonPrimitive()
                        || !text.getAsJsonPrimitive().isString()) {
                    throw new IOException("Microsoft Edge translation entry has no text");
                }
                result.add(text.getAsString());
            }
            return result;
        } catch (IOException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new IOException("Unexpected Microsoft Edge translation response", exception);
        }
    }
}
