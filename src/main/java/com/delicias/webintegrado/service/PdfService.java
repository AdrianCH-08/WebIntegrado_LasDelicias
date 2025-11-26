package com.delicias.webintegrado.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

@Service
public class PdfService {

    @Autowired
    private TemplateEngine templateEngine;

    public Path generateReceiptPdf(String orderId, Map<String, Object> model) throws Exception {

        // 1. Convertir plantilla HTML -> String
        Context context = new Context();
        context.setVariables(model);

        String html = templateEngine.process("receipt", context);

        // 2. Asegurar carpeta receipts/
        Path folder = Paths.get("receipts");
        if (!Files.exists(folder)) {
            Files.createDirectories(folder);
        }

        // 3. Nombre del PDF
        Path output = folder.resolve("boleta-" + orderId + ".pdf");

        // 4. Generar PDF con OpenHTMLtoPDF
        try (FileOutputStream os = new FileOutputStream(output.toFile())) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html, null);
            builder.toStream(os);
            builder.run();
        }

        return output;
    }
}
