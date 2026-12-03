package com.vex.ecommerce.modelo;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Converter;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.regex.Pattern;

// Representa os dados de quem realiza uma compra no e-commerce.
@Entity
@Table(name = "clientes")
@AttributeOverride(name = "documento", column = @Column(name = "cpf", nullable = false, unique = true, length = 11))
@Convert(attributeName = "documento", converter = Cliente.CpfPersistido.class)
public class Cliente extends Pessoa {

    private static final Pattern FORMATO_EMAIL = Pattern.compile("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+");
    private static final Pattern FORMATO_CPF =
            Pattern.compile("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false)
    private String telefone;
    @Column(nullable = false)
    private String endereco;
    @Column(length = 8)
    private String cep;

    protected Cliente() {
    }

    public Cliente(String nome, String cpf, String email, String telefone, String endereco) {
        super(nome, validarCpf(cpf));
        setEmail(email);
        setTelefone(telefone);
        setEndereco(endereco);
    }

    public Long getId() {
        return id;
    }

    // Método de negócio exigido pelo roteiro
    @Override
    public String getIdentificacao() {
        return String.format("%s (CPF: %s)", getNome(), getDocumento());
    }

    @Override
    public String getResumo() {
        return super.getResumo() + " - " + email;
    }

    public String getCpf() {
        return getDocumento();
    }

    public static String normalizarCpf(String cpf) {
        return validarCpf(cpf).replace(".", "").replace("-", "");
    }

    @Converter
    public static class CpfPersistido implements AttributeConverter<String, String> {
        @Override
        public String convertToDatabaseColumn(String cpf) {
            return normalizarCpf(cpf);
        }

        @Override
        public String convertToEntityAttribute(String cpf) {
            return cpf;
        }
    }

    private static String validarCpf(String cpf) {
        String documento = cpf == null ? "" : cpf.strip();
        if (!FORMATO_CPF.matcher(documento).matches()) {
            throw new IllegalArgumentException("CPF inválido. Informe 11 dígitos ou use o formato 000.000.000-00.");
        }
        String digitos = documento.replace(".", "").replace("-", "");
        if (digitos.chars().allMatch(digito -> digito == digitos.charAt(0))
                || digitos.charAt(9) - '0' != calcularDigitoCpf(digitos, 9)
                || digitos.charAt(10) - '0' != calcularDigitoCpf(digitos, 10)) {
            throw new IllegalArgumentException("CPF inválido. Confira os dígitos verificadores.");
        }
        return documento;
    }

    private static int calcularDigitoCpf(String digitos, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (digitos.charAt(i) - '0') * (tamanho + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        String normalizado = email == null ? "" : email.strip();
        if (!FORMATO_EMAIL.matcher(normalizado).matches()) {
            throw new IllegalArgumentException("E-mail inválido. Informe um endereço no formato nome@dominio.com.");
        }
        this.email = normalizado;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            throw new IllegalArgumentException("Telefone é obrigatório");
        }
        this.telefone = telefone.trim();
    }

    public String getEndereco() {
        return endereco;
    }

    public String getCep() {
        return cep;
    }

    public void setCep(String cep) {
        this.cep = normalizarCep(cep);
    }

    public static String normalizarCep(String cep) {
        if (cep == null) {
            return null;
        }
        String texto = cep.strip();
        if (!texto.matches("[0-9]{5}-?[0-9]{3}")) {
            throw new IllegalArgumentException("Informe um CEP de oito dígitos.");
        }
        return texto.replace("-", "");
    }

    public void setEndereco(String endereco) {
        if (endereco == null || endereco.isBlank()) {
            throw new IllegalArgumentException("Endereço é obrigatório");
        }
        this.endereco = endereco.trim();
    }

    @Override
    public String toString() {
        return String.format("Cliente: %s | E-mail: %s", getIdentificacao(), email);
    }
}
