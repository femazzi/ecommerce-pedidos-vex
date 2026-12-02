package com.vex.ecommerce.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ConflitoDeEstadoException;
import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
class ErrosApi {
    private static final Logger LOG = LoggerFactory.getLogger(ErrosApi.class);

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    record Erro(int status, String erro, String mensagem, String caminho, Instant instante,
                Map<String, String> campos) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Erro> validacao(MethodArgumentNotValidException falha, HttpServletRequest requisicao) {
        var campos = new LinkedHashMap<String, String>();
        falha.getBindingResult().getFieldErrors().forEach(erro ->
                campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
        return responder(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", "Revise os campos informados.",
                requisicao, campos);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<Erro> formato(Exception falha, HttpServletRequest requisicao) {
        return responder(HttpStatus.BAD_REQUEST, "FORMATO_INVALIDO",
                "Confira os parâmetros da rota e o formato do corpo JSON.", requisicao, Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Erro> entradaInvalida(IllegalArgumentException falha, HttpServletRequest requisicao) {
        return responder(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", falha.getMessage(), requisicao, Map.of());
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<Erro> ausente(NoSuchElementException falha, HttpServletRequest requisicao) {
        return responder(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", falha.getMessage(), requisicao, Map.of());
    }

    @ExceptionHandler({CadastroDuplicadoException.class, EstoqueInsuficienteException.class,
            PagamentoRecusadoException.class, PedidoInvalidoException.class, ConflitoDeEstadoException.class})
    ResponseEntity<Erro> conflito(Exception falha, HttpServletRequest requisicao) {
        return responder(HttpStatus.CONFLICT, "CONFLITO", falha.getMessage(), requisicao, Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Erro> falha(Exception falha, HttpServletRequest requisicao) {
        if (falha instanceof ErrorResponse erro && erro.getStatusCode().is4xxClientError()) {
            HttpStatus status = HttpStatus.valueOf(erro.getStatusCode().value());
            return ResponseEntity.status(status).headers(erro.getHeaders())
                    .body(new Erro(status.value(), status.name(), "A requisição não pôde ser atendida.",
                            requisicao.getRequestURI(), Instant.now(), Map.of()));
        }
        LOG.error("Falha ao atender {}", requisicao.getRequestURI(), falha);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO",
                "Não foi possível concluir a operação.", requisicao, Map.of());
    }

    private ResponseEntity<Erro> responder(HttpStatus status, String erro, String mensagem,
                                           HttpServletRequest requisicao, Map<String, String> campos) {
        return ResponseEntity.status(status).body(new Erro(status.value(), erro, mensagem,
                requisicao.getRequestURI(), Instant.now(), campos));
    }
}
