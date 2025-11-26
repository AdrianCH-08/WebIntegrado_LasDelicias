package com.delicias.webintegrado.controller;

import com.delicias.webintegrado.model.User;
import com.delicias.webintegrado.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;
// Ya no necesitamos jakarta.servlet.http.HttpSession si usamos Spring Security
// import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // --- NUEVO: Muestra la vista de registro ---
    @GetMapping("/registro")
    public String showRegistrationForm(Model model) {
        // Asegúrate de pasar un objeto User vacío para el formulario de Thymeleaf
        if (!model.containsAttribute("user")) {
            model.addAttribute("user", new User());
        }
        return "login"; // Nombre de tu archivo Thymeleaf: registro.html
    }


    @PostMapping("/registro")
    public String registrar(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        try {
            User saved = userService.save(user);
            redirectAttributes.addFlashAttribute("registrationSuccess", "¡Cuenta creada con éxito! Por favor, inicia sesión.");
            return "redirect:/login";
        }
        // <-- Primero capturamos la excepción de BD específica
        catch (DataIntegrityViolationException ex) {
            // Mensaje amigable si la BD rechazó por unique/constraint
            redirectAttributes.addFlashAttribute("registrationError", "Error al crear la cuenta: ya existe un usuario con esos datos.");
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/registro";
        }
        // <-- Después capturamos validaciones/controladas por el servicio
        catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("registrationError", ex.getMessage());
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/registro";
        }
        // <-- por si ocurre cualquier otra cosa inesperada
        catch (Exception ex) {
            redirectAttributes.addFlashAttribute("registrationError", "Error inesperado al crear la cuenta.");
            redirectAttributes.addFlashAttribute("user", user);
            return "redirect:/registro";
        }
    }



    // --- NUEVO: Muestra la vista de login (con manejo de errores de Spring Security) ---
    @GetMapping("/login")
    public String login(Model model) {
        return "IniciarSesion"; // <- coincide con tu archivo IniciarSesion.html
    }


    // --- ELIMINADO: @PostMapping("/login") ---
    // Ya no necesitamos este método, porque Spring Security se encarga de
    // la autenticación (login) a través de la URL /iniciarsesion
    // configurada en SecurityConfig.
}