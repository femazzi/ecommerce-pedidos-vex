package com.vex.ecommerce.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.NoSuchElementException;
import java.util.Optional;

final class Recursos {
    private Recursos() {}

    static long id(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Informe um ID positivo.");
        }
        return id;
    }

    static <T> T exigir(Optional<T> recurso, String nome, long id) {
        return recurso.orElseThrow(() -> new NoSuchElementException(nome + " não encontrado: " + id));
    }

    static <T> ResponseEntity<T> criado(long id, T corpo) {
        var localizacao = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment(Long.toString(id)).build().toUri();
        return ResponseEntity.created(localizacao).body(corpo);
    }
}
