package com.delicias.webintegrado.service;

import com.delicias.webintegrado.model.Product;
import com.delicias.webintegrado.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository repo;

    public ProductService(ProductRepository repo) {
        this.repo = repo;
    }

    public List<Product> getAll() {
        return repo.findAll();
    }

    public Optional<Product> getById(Long id) {
        return repo.findById(id);
    }

    public Product create(Product p) {
        // limpiar/validar minimo si quieres
        return repo.save(p);
    }

    public Product update(Long id, Product p) {
        return repo.findById(id)
                .map(existing -> {
                    existing.setName(p.getName());
                    existing.setDescription(p.getDescription());
                    existing.setPrice(p.getPrice());
                    existing.setImageUrl(p.getImageUrl());
                    existing.setStock(p.getStock());
                    return repo.save(existing);
                })
                .orElseGet(() -> {
                    p.setId(id);
                    return repo.save(p);
                });
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    public long count() {
        return repo.count();
    }
}
