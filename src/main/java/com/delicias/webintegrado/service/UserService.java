package com.delicias.webintegrado.service;

import com.delicias.webintegrado.model.User;
import com.delicias.webintegrado.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
// Implementar UserDetailsService es clave para que Spring Security funcione.
public class UserService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // --- 1. Lógica para crear la cuenta (llamada desde UserController) ---
    public User save(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("El email ya está registrado.");
        }
        if (userRepository.existsByNumero(user.getNumero())) {
            throw new RuntimeException("El número de teléfono ya está registrado.");
        }
        if (userRepository.existsByDni(user.getDni())) {
            throw new RuntimeException("El DNI ya está registrado.");
        }

        // ¡Cifrar la contraseña ANTES de guardarla es FUNDAMENTAL!
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    // --- 2. Lógica para el Login (implementación de UserDetailsService) ---
    // Spring Security llama a este método cuando un usuario intenta iniciar sesión.
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Buscamos al usuario por el email (que es el "username" para Spring Security)
        User user = userRepository.findByEmail(email);

        if (user == null) {
            // Lanza una excepción que Spring Security maneja
            throw new UsernameNotFoundException("Email o contraseña inválidos.");
        }

        // Retorna un objeto UserDetails estándar con el email y la contraseña cifrada
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                Collections.emptyList() // Sin roles
        );
    }
    public User findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

}