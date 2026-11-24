package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Responsável por abrir conexões JDBC com o banco de dados PostgreSQL
public class ConnectionFactory {

    // Endereço JDBC local apontando para o banco 'poupatempo' na porta padrão 5432
    private static final String URL =
            "jdbc:postgresql://localhost:5432/poupatempo";
    private static final String USER = "postgres";
    private static final String PASSWORD = "postgres";

    public static Connection getConnection() throws SQLException {
        try {
            // Garante que a classe do driver JDBC do PostgreSQL seja carregada na JVM
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver do PostgreSQL não encontrado.", e);
        }
        // Abre e retorna uma nova conexão ativa com o banco
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}