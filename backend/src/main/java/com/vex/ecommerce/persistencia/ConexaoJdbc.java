package com.vex.ecommerce.persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class ConexaoJdbc {
    private final String url;
    private final Properties propriedades = new Properties();

    public ConexaoJdbc(String url, String usuario, String senha) {
        if (url == null || !url.startsWith("jdbc:postgresql:")) {
            throw new IllegalArgumentException("Informe uma URL PostgreSQL em VEX_DB_URL.");
        }
        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException("Informe o usuário em VEX_DB_USUARIO.");
        }
        if (senha == null) {
            throw new IllegalArgumentException("Defina VEX_DB_SENHA.");
        }
        this.url = url;
        propriedades.setProperty("user", usuario);
        propriedades.setProperty("password", senha);
        propriedades.setProperty("connectTimeout", "5");
    }

    public static ConexaoJdbc doAmbiente() {
        return new ConexaoJdbc(System.getenv("VEX_DB_URL"), System.getenv("VEX_DB_USUARIO"),
                System.getenv("VEX_DB_SENHA"));
    }

    public Connection abrir() {
        try {
            return DriverManager.getConnection(url, propriedades);
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível conectar ao banco de dados.", causa);
        }
    }
}
