package com.delicias.webintegrado.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CheckoutController {

    @Value("${paypal.client.id}")
    private String paypalClientId;

    // Tasa PEN → USD
    @Value("${paypal.conversion.rate:0.27}")
    private double conversionRate;

    @GetMapping("/checkout")
    public String checkoutPage(
            @RequestParam(name = "amountPen", required = false, defaultValue = "10.00") String amountPenStr,
            Model model) {

        double amountPen;
        try {
            amountPen = Double.parseDouble(amountPenStr.replace(",", "."));
        } catch (Exception e) {
            amountPen = 10.00;
        }

        double amountUsdDouble = Math.round((amountPen * conversionRate) * 100.0) / 100.0;
        String amountUsd = String.format("%.2f", amountUsdDouble);

        model.addAttribute("clientId", paypalClientId);
        model.addAttribute("amountPen", String.format("%.2f", amountPen));
        model.addAttribute("amountUsd", amountUsd);

        return "checkout_paypal";
    }
}
