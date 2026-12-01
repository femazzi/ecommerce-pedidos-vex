package com.vex.ecommerce.persistencia;

import java.util.Optional;

public interface Repositorio<Entrada, Registro> {
    long inserir(Entrada entrada);

    Optional<Registro> buscarPorId(long id);

    void atualizar(long id, Entrada entrada);

    void excluir(long id);
}
