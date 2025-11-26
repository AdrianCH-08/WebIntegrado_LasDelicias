package com.delicias.webintegrado.service;

import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.io.File;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    public EmailService(JavaMailSender mailSender) { this.mailSender = mailSender; }

    public void sendReceiptEmail(String to, String subject, String htmlBody, File pdfFile, String publicLink) throws Exception {
        MimeMessage msg = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");

        helper.setTo(to);
        helper.setSubject(subject);
        // cuerpo: html con link al pdf
        String body = htmlBody + "<br/><p>Descargar boleta: <a href=\"" + publicLink + "\">Ver PDF</a></p>";
        helper.setText(body, true);
        helper.setFrom("no-reply@lasdelicias.local");

        if (pdfFile != null && pdfFile.exists()) {
            helper.addAttachment("boleta_" + pdfFile.getName(), new FileSystemResource(pdfFile));
        }
        mailSender.send(msg);
    }
}
