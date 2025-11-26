package com.delicias.webintegrado.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.Map;

@Component
public class PayPalClient {

    @Value("${paypal.client.id}")
    private String clientId;

    @Value("${paypal.client.secret}")
    private String clientSecret;

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String base = "https://api-m.sandbox.paypal.com";

    // Obtiene access token (OAuth2)
    public String getAccessToken() throws Exception {
        String auth = clientId + ":" + clientSecret;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/v1/oauth2/token"))
                .header("Authorization", "Basic " + encodedAuth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new RuntimeException("No se pudo obtener access token de PayPal: " + resp.body());
        }
        JsonNode json = mapper.readTree(resp.body());
        return json.get("access_token").asText();
    }

    // Crea orden (intent = CAPTURE). amount en string, ej "10.00"
    public JsonNode createOrder(String amount, String currency) throws Exception {
        String token = getAccessToken();

        String body = mapper.writeValueAsString(Map.of(
                "intent", "CAPTURE",
                "purchase_units", new Object[] {
                        Map.of("amount", Map.of("currency_code", currency, "value", amount))
                }
        ));

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/v2/checkout/orders"))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 201) {
            throw new RuntimeException("Error creando orden PayPal: " + resp.body());
        }
        return mapper.readTree(resp.body());
    }

    // Captura una orden (orderId)
    public JsonNode captureOrder(String orderId) throws Exception {
        String token = getAccessToken();

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/v2/checkout/orders/" + orderId + "/capture"))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 201 && resp.statusCode() != 200) {
            throw new RuntimeException("Error capturando orden PayPal: " + resp.body());
        }
        return mapper.readTree(resp.body());
    }
}
