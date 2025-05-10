package ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Service for interacting with Ollama LLM
 */
public class OllamaService {
    private static final String OLLAMA_API_URL = "http://localhost:11434/api/generate";
    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // Singleton instance
    private static OllamaService instance;

    // Default model to use
    private String model = "llama3.2";

    private OllamaService() {}

    /**
     * Get singleton instance
     */
    public static synchronized OllamaService getInstance() {
        if (instance == null) {
            instance = new OllamaService();
        }
        return instance;
    }

    /**
     * Set model to use
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * Get model being used
     */
    public String getModel() {
        return model;
    }

    /**
     * Send prompt to Ollama and get response asynchronously
     */
    public CompletableFuture<String> generateResponse(String prompt) {
        StringBuilder fullResponseBuffer = new StringBuilder();
        String requestBody = String.format(
                "{\"model\":\"%s\",\"prompt\":\"%s\",\"stream\":true}",  // Stream set to true
                model,
                escapeJson(prompt)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_API_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(HttpResponse::body)
                .thenApply(responseBody -> {
                    // Handle streaming chunks by concatenating them
                    fullResponseBuffer.append(responseBody);
                    return parseResponse(fullResponseBuffer.toString());
                });
    }

    /**
     * Parse JSON response from Ollama
     */
    private String parseResponse(String jsonResponse) {
        // Use regex to extract the value of the "response" field
        Pattern pattern = Pattern.compile("\"response\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
        Matcher matcher = pattern.matcher(jsonResponse);

        StringBuilder responseBuilder = new StringBuilder();
        StringBuilder normal = new StringBuilder();

        while (matcher.find()) {
            String raw = matcher.group(1);

            // Unescape common escape sequences manually
            String unescaped = raw
                    .replace("\\\\", "\\")
                    .replace("\\\"", "\"")
                    .replace("\\n", "")
                    .replace("\\r", "\r")
                    .replace("\\t", "\t")
                    .replace("\\f", "\f")
                    .replace("\\b", "\b");

            responseBuilder.append(unescaped);
            normal.append(raw);
        }

        if (!responseBuilder.isEmpty()) {
            System.out.println("Unescaped Response: " + normal.toString());
            System.out.println("Response: " + responseBuilder.toString());
            return responseBuilder.toString();
        }

        return "AI could not generate a response";
    }

    /**
     * Escape special characters for JSON
     */
    private String escapeJson(String input) {
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("\f", "\\f")
                .replace("\b", "\\b");
    }

    /**
     * Test if Ollama is available
     */
    public boolean isAvailable() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:11434/api/tags"))
                    .GET()
                    .timeout(Duration.ofSeconds(5))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }
}