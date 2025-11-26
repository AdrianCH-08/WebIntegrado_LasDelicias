package com.delicias.webintegrado.controller;

import com.delicias.webintegrado.service.PayPalClient;
import com.delicias.webintegrado.service.EmailService;
import com.delicias.webintegrado.service.PdfService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador PayPal: create-order & capture-order
 * - Mantiene tu estructura original, sólo agregué:
 *   - @Autowired PdfService
 *   - imports necesarios
 *   - manejo seguro de JSON (path() en vez de get() directo)
 *   - try/catch en generación de PDF y envío de correo para devolver info útil si falla
 */
@RestController
@RequestMapping("/api/paypal")
@CrossOrigin(origins = "*")
public class PayPalController {

    @Autowired
    private PayPalClient payPalClient;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PdfService pdfService;

    @PostMapping("/create-order")
    public Map<String, String> createOrder(@RequestBody Map<String, Object> body) throws Exception {

        String amount = String.valueOf(body.getOrDefault("amount", "10.00"));
        String currency = String.valueOf(body.getOrDefault("currency", "USD"));

        JsonNode order = payPalClient.createOrder(amount, currency);

        return Map.of("orderId", order.get("id").asText());
    }

    @PostMapping("/capture-order/{orderId}")
    public Map<String, Object> captureOrder(@PathVariable String orderId) throws Exception {
        // 1) Llamada a PayPal para capturar
        JsonNode capture = payPalClient.captureOrder(orderId);

        // 2) Extraer monto de forma segura (usa path() para evitar NPE si cambia la estructura)
        String totalPago = "0.00";
        try {
            JsonNode valNode = capture.path("purchase_units")
                    .path(0)
                    .path("payments")
                    .path("captures")
                    .path(0)
                    .path("amount")
                    .path("value");
            if (!valNode.isMissingNode() && !valNode.isNull()) {
                totalPago = valNode.asText();
            }
        } catch (Exception e) {
            // deja totalPago en "0.00" si algo falla
        }

        // 3) Extraer email del comprador si existe
        String buyerEmail = null;
        try {
            JsonNode emailNode = capture.path("payer").path("email_address");
            if (!emailNode.isMissingNode() && !emailNode.isNull()) {
                buyerEmail = emailNode.asText();
            }
        } catch (Exception ignored) {}

        // 4) Preparar modelo para la plantilla PDF (ajusta items según tu carrito real)
        Map<String, Object> model = Map.of(
                "orderId", orderId,
                "ruc", "20512345678",                     // tu RUC (reemplaza si quieres)
                "buyerName", (buyerEmail != null ? buyerEmail : "Cliente"),
                "date", LocalDate.now().toString(),
                "items", List.of(
                        Map.of("name","Keke de fresa","qty",1,"unit","47.70","line","47.70")
                ),
                "total", "S/ " + totalPago
        );

        // 5) Generar PDF y guardarlo (capturamos errores para reportarlos)
        Path pdfPath;
        try {
            pdfPath = pdfService.generateReceiptPdf(orderId, model);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> err = new HashMap<>();
            err.put("capture", capture);
            err.put("error", "Error generando PDF: " + e.getMessage());
            return err;
        }

        // 6) Construir link público al PDF (si expones /receipts/** en WebConfig)
        String publicLink = "http://localhost:8082/receipts/" + pdfPath.getFileName();

        // si quieres la URL completa local: "http://localhost:8080" + publicLink

        // 7) Enviar correo con adjunto y link (no rompemos flujo si falla, devolvemos info)
        String asunto = "Boleta de compra - Las Delicias - Orden " + orderId;
        String cuerpoHtml = "<p>Gracias por tu compra. Adjuntamos tu boleta y el enlace para descargarla.</p>";
        try {
            String destinatario = (buyerEmail != null ? buyerEmail : "prueba@mailtrap.io");
            emailService.sendReceiptEmail(destinatario, asunto, cuerpoHtml, pdfPath.toFile(), publicLink);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> respErr = new HashMap<>();
            respErr.put("capture", capture);
            respErr.put("receipt", publicLink);
            respErr.put("emailSent", false);
            respErr.put("emailError", e.getMessage());
            return respErr;
        }

        // 8) Responder con la captura y enlace a la boleta
        Map<String, Object> resp = new HashMap<>();
        resp.put("capture", capture);
        resp.put("receipt", publicLink);
        resp.put("emailSent", true);
        return resp;
    }
}
