package com.delicias.webintegrado.controller;
import org.springframework.beans.factory.annotation.Value;
import com.delicias.webintegrado.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import com.delicias.webintegrado.model.Product;
import java.util.List;



@Controller

public class ViewController {

    private final ProductService productService;

    public ViewController(ProductService productService) {
        this.productService = productService;
    }


    //@GetMapping("/")
    //public String index(Model model) {
       // return "index";
    //}
    @Value("${google.maps.api.key:}")
    private String googleApiKey;
    @GetMapping("/catalogo")
    public String catalogo(Model model) {
        model.addAttribute("products", productService.getAll());
        return "catalogo";
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("googleMapsApiKey", googleApiKey);
        return "index"; // nombre de la plantilla Thymeleaf (src/main/resources/templates/index.html)
    }
    @GetMapping("/carrito")
    public String carrito() {
        return "carrito";
    }

    @GetMapping("/iniciarsesion")
    public String iniciarsesion() {
        return "iniciarsesion";
    }


    // --- Carrito en sesión (añadir, ver, eliminar, actualizar)
    private static final String SESSION_CART_KEY = "SESSION_CART_MAP";

    @PostMapping("/api/cart/add")
    @ResponseBody
    public Map<String, Object> addToCart(@RequestBody Map<String, Object> payload, HttpSession session) {
        try {
            Long productId = Long.valueOf(payload.get("productId").toString());
            int qty = payload.get("quantity") != null ? Integer.parseInt(payload.get("quantity").toString()) : 1;

            // Obtener el producto (usa tu ProductService)
            java.util.Optional<Product> opt = productService.getById(productId);
            if (!opt.isPresent()) {
                Map<String, Object> err = new HashMap<>();
                err.put("error", "Producto no encontrado");
                return err;
            }

            // Map<Long,Integer> productId -> qty en sesión
            @SuppressWarnings("unchecked")
            Map<Long, Integer> cart = (Map<Long, Integer>) session.getAttribute(SESSION_CART_KEY);
            if (cart == null) cart = new HashMap<>();

            cart.put(productId, cart.getOrDefault(productId, 0) + qty);
            session.setAttribute(SESSION_CART_KEY, cart);

            // Calcular totales
            int totalItems = cart.values().stream().mapToInt(Integer::intValue).sum();

            double totalAmount = cart.entrySet().stream()
                    .mapToDouble(e -> {
                        Product p = productService.getById(e.getKey()).orElse(null);
                        if (p == null || p.getPrice() == null) return 0.0;
                        // p.getPrice() es BigDecimal; multiplicar por cantidad y devolver double
                        BigDecimal price = p.getPrice();
                        BigDecimal qtyBd = BigDecimal.valueOf(e.getValue());
                        return price.multiply(qtyBd).doubleValue();
                    })
                    .sum();

            Map<String, Object> resp = new HashMap<>();
            resp.put("totalItems", totalItems);
            resp.put("totalAmount", totalAmount);
            return resp;

        } catch (Exception ex) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "payload inválido");
            return err;
        }
    }


    @GetMapping("/api/cart")
    @ResponseBody
    public Map<String, Object> getCart(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<Long, Integer> cart = (Map<Long, Integer>) session.getAttribute(SESSION_CART_KEY);
        if (cart == null) cart = new HashMap<>();

        List<Map<String, Object>> items = cart.entrySet().stream().map(e -> {
            Product p = productService.getById(e.getKey()).orElse(null);

            Map<String, Object> it = new HashMap<>();
            it.put("productId", e.getKey());
            it.put("quantity", e.getValue());

            if (p != null) {
                it.put("name", p.getName());
                it.put("price", p.getPrice()); // BigDecimal
                it.put("imageUrl", p.getImageUrl());
            }

            return it;
        }).collect(Collectors.toList());

        int totalItems = cart.values().stream().mapToInt(Integer::intValue).sum();

        double totalAmount = items.stream()
                .mapToDouble(i -> {
                    if (i.get("price") == null) return 0.0;

                    BigDecimal price = (BigDecimal) i.get("price");
                    int qty = ((Number) i.get("quantity")).intValue();

                    return price.multiply(BigDecimal.valueOf(qty)).doubleValue();
                })
                .sum();

        Map<String, Object> resp = new HashMap<>();
        resp.put("items", items);
        resp.put("totalItems", totalItems);
        resp.put("totalAmount", totalAmount);
        return resp;
    }


    @PostMapping("/api/cart/remove")
    @ResponseBody
    public Map<String, Object> removeFromCart(@RequestBody Map<String, Object> payload, HttpSession session) {
        try {
            Long productId = Long.valueOf(payload.get("productId").toString());

            @SuppressWarnings("unchecked")
            Map<Long, Integer> cart = (Map<Long, Integer>) session.getAttribute(SESSION_CART_KEY);
            if (cart == null) cart = new HashMap<>();

            cart.remove(productId);
            session.setAttribute(SESSION_CART_KEY, cart);

            int totalItems = cart.values().stream().mapToInt(Integer::intValue).sum();

            double totalAmount = cart.entrySet().stream()
                    .mapToDouble(e -> {
                        Product p = productService.getById(e.getKey()).orElse(null);
                        if (p == null || p.getPrice() == null) return 0.0;
                        return p.getPrice()
                                .multiply(BigDecimal.valueOf(e.getValue()))
                                .doubleValue();
                    })
                    .sum();

            Map<String, Object> resp = new HashMap<>();
            resp.put("totalItems", totalItems);
            resp.put("totalAmount", totalAmount);
            return resp;

        } catch (Exception ex) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "payload inválido");
            return err;
        }
    }


    @PostMapping("/api/cart/update")
    @ResponseBody
    public Map<String, Object> updateCart(@RequestBody Map<String, Object> payload, HttpSession session) {
        try {
            Long productId = Long.valueOf(payload.get("productId").toString());
            int quantity = Integer.parseInt(payload.get("quantity").toString());

            @SuppressWarnings("unchecked")
            Map<Long, Integer> cart = (Map<Long, Integer>) session.getAttribute(SESSION_CART_KEY);
            if (cart == null) cart = new HashMap<>();

            if (quantity <= 0) cart.remove(productId);
            else cart.put(productId, quantity);

            session.setAttribute(SESSION_CART_KEY, cart);

            int totalItems = cart.values().stream().mapToInt(Integer::intValue).sum();

            double totalAmount = cart.entrySet().stream()
                    .mapToDouble(e -> {
                        Product p = productService.getById(e.getKey()).orElse(null);
                        if (p == null || p.getPrice() == null) return 0.0;

                        return p.getPrice()
                                .multiply(BigDecimal.valueOf(e.getValue()))
                                .doubleValue();
                    })
                    .sum();

            Map<String, Object> resp = new HashMap<>();
            resp.put("totalItems", totalItems);
            resp.put("totalAmount", totalAmount);
            return resp;

        } catch (Exception ex) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "payload inválido");
            return err;
        }
    }


}
