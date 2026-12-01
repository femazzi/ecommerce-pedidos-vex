package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
}
