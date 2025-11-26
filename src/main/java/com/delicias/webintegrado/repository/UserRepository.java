package com.delicias.webintegrado.repository;

import com.delicias.webintegrado.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByNumero(String numero);
    boolean existsByEmail(String email);
    boolean existsByDni(String dni);   // <--- añade esto si no está
    User findByNumero(String numero);
    User findByEmail(String email);
}
