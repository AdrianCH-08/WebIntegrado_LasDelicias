package com.delicias.webintegrado.controller;

import com.delicias.webintegrado.model.User;
import com.delicias.webintegrado.repository.UserRepository;
import com.delicias.webintegrado.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalControllerAdvice {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @ModelAttribute("nombreUsuario")
    public String addUsuarioNombre(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        String email = authentication.getName(); // email es tu username en Spring Security
        User user = userRepository.findByEmail(email);
        return (user != null) ? user.getNombre() : null;
    }
    public String nombreUsuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }

        // auth.getName() devuelve el username (tu caso: email)
        String email = auth.getName();

        // Intentamos con userService (más limpio) y fallback a userRepository
        User user = null;
        try {
            if (userService != null) {
                user = userService.findByEmail(email);
            }
        } catch (Exception ignore) {}

        if (user == null) {
            user = userRepository.findByEmail(email);
        }

        return (user != null && user.getNombre() != null && !user.getNombre().isBlank())
                ? user.getNombre()
                : email; // fallback al email si no hay nombre
    }

}
