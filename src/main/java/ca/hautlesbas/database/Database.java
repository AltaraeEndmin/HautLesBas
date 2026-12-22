package ca.hautlesbas.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;

public class Database {

    private static HikariDataSource dataSource;

    public static void initialize() throws Exception {

        Files.createDirectories(Path.of("data"));

        HikariConfig config = new HikariConfig();

        config.setJdbcUrl("jdbc:h2:file:./data/hautlesbas");
        config.setUsername("sa");
        config.setPassword("");

        config.setMaximumPoolSize(10);

        dataSource = new HikariDataSource(config);

        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute("""
                CREATE TABLE IF NOT EXISTS chaussette (
                    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                    taille VARCHAR(50) NOT NULL,
                    couleur VARCHAR(100) NOT NULL,
                    tissu VARCHAR(100) NOT NULL,
                    prix DOUBLE NOT NULL CHECK (prix > 0)
                )
            """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS vente (
                    id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                    date DATE NOT NULL,
                    client VARCHAR(100) NOT NULL
                )
            """);

            statement.execute("""
                CREATE TABLE IF NOT EXISTS vente_chaussette (
                    vente_id INTEGER NOT NULL,
                    chaussette_id INTEGER NOT NULL,
                    PRIMARY KEY (vente_id, chaussette_id),
                    FOREIGN KEY (vente_id) REFERENCES vente(id) ON DELETE CASCADE,
                    FOREIGN KEY (chaussette_id) REFERENCES chaussette(id)
                )
            """);
        }
    }

    public static DataSource getDataSource() {
        if (dataSource == null) {
            throw new IllegalStateException("Database not initialized");
        }

        return dataSource;
    }

    public static void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}
