package ca.hautlesbas.dao;

import ca.hautlesbas.model.Chaussette;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ChaussetteDAO {

    private final DataSource dataSource;

    public ChaussetteDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Chaussette ajouter(Chaussette chaussette) throws SQLException {

        String sql = """
            INSERT INTO chaussette (taille, couleur, tissu, prix)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, chaussette.getTaille());
            statement.setString(2, chaussette.getCouleur());
            statement.setString(3, chaussette.getTissu());
            statement.setDouble(4, chaussette.getPrix());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    chaussette.setId(keys.getInt(1));
                }
            }
        }

        return chaussette;
    }

    public Chaussette modifier(Chaussette chaussette) throws SQLException {

        String sql = """
            UPDATE chaussette
            SET taille = ?, couleur = ?, tissu = ?, prix = ?
            WHERE id = ?
            AND NOT EXISTS (
                SELECT 1 FROM vente_chaussette
                WHERE chaussette_id = chaussette.id
            )
        """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, chaussette.getTaille());
            statement.setString(2, chaussette.getCouleur());
            statement.setString(3, chaussette.getTissu());
            statement.setDouble(4, chaussette.getPrix());
            statement.setInt(5, chaussette.getId());

            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException(
                        "Sock not found or already sold");
            }
        }

        return chaussette;
    }

    public void supprimer(int id) throws SQLException {

        String sql = """
            DELETE FROM chaussette
            WHERE id = ?
            AND NOT EXISTS (
                SELECT 1 FROM vente_chaussette
                WHERE chaussette_id = chaussette.id
            )
        """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException(
                        "Sock not found or already sold");
            }
        }
    }

    public List<Chaussette> listerDisponibles() throws SQLException {

        List<Chaussette> chaussettes = new ArrayList<>();

        String sql = """
            SELECT c.*
            FROM chaussette c
            WHERE NOT EXISTS (
                SELECT 1 FROM vente_chaussette vc
                WHERE vc.chaussette_id = c.id
            )
            ORDER BY c.id
        """;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                chaussettes.add(lireChaussette(result));
            }
        }

        return chaussettes;
    }

    public List<Chaussette> rechercher(String couleur, String taille)
            throws SQLException {

        List<Chaussette> chaussettes = new ArrayList<>();

        StringBuilder sql = new StringBuilder("""
            SELECT c.*
            FROM chaussette c
            WHERE NOT EXISTS (
                SELECT 1 FROM vente_chaussette vc
                WHERE vc.chaussette_id = c.id
            )
        """);

        if (couleur != null && !couleur.isBlank()) {
            sql.append(" AND LOWER(c.couleur) = LOWER(?)");
        }

        if (taille != null && !taille.isBlank()) {
            sql.append(" AND LOWER(c.taille) = LOWER(?)");
        }

        sql.append(" ORDER BY c.id");

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql.toString())) {

            int index = 1;

            if (couleur != null && !couleur.isBlank()) {
                statement.setString(index++, couleur);
            }

            if (taille != null && !taille.isBlank()) {
                statement.setString(index, taille);
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    chaussettes.add(lireChaussette(result));
                }
            }
        }

        return chaussettes;
    }

    public Chaussette trouverParId(int id) throws SQLException {

        String sql = "SELECT * FROM chaussette WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return lireChaussette(result);
                }
            }
        }

        return null;
    }

    private Chaussette lireChaussette(ResultSet result)
            throws SQLException {

        return new Chaussette(
                result.getInt("id"),
                result.getString("taille"),
                result.getString("couleur"),
                result.getString("tissu"),
                result.getDouble("prix")
        );
    }
}
