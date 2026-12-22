package ca.hautlesbas.dao;

import ca.hautlesbas.model.Chaussette;
import ca.hautlesbas.model.Vente;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class VenteDAO {

    private final DataSource dataSource;

    public VenteDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Vente ajouter(String client, Set<Integer> ids)
            throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            connection.setAutoCommit(false);

            try {
                Set<Chaussette> chaussettes =
                        verifierDisponibilite(connection, ids);

                double total = calculerTotal(chaussettes);

                String sql = """
                    INSERT INTO vente (date, client)
                    VALUES (?, ?)
                """;

                int venteId;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     sql, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setDate(1, Date.valueOf(LocalDate.now()));
                    statement.setString(2, client);
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Unable to create sale");
                        }

                        venteId = keys.getInt(1);
                    }
                }

                associerChaussettes(connection, venteId, ids);

                connection.commit();

                return new Vente(
                        venteId,
                        LocalDate.now(),
                        client,
                        chaussettes,
                        total
                );

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public Vente ajouterChaussettes(int venteId, Set<Integer> ids)
            throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            connection.setAutoCommit(false);

            try {
                Vente vente = lireVente(connection, venteId);

                if (vente == null) {
                    throw new java.util.NoSuchElementException(
                            "Sale not found");
                }

                Set<Chaussette> nouvelles =
                        verifierDisponibilite(connection, ids);

                associerChaussettes(connection, venteId, ids);

                Set<Chaussette> toutes =
                        new LinkedHashSet<>(vente.getChaussettes());

                toutes.addAll(nouvelles);

                vente.setChaussettes(toutes);
                vente.setTotal(calculerTotal(toutes));

                connection.commit();

                return vente;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void supprimer(int id) throws SQLException {

        String sql = "DELETE FROM vente WHERE id = ?";

        try (Connection connection = dataSource.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setInt(1, id);

                    if (statement.executeUpdate() == 0) {
                        throw new java.util.NoSuchElementException(
                                "Sale not found");
                    }
                }

                connection.commit();

            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<Vente> lister() throws SQLException {
        return lister(null, null);
    }

    public List<Vente> lister(LocalDate from, LocalDate to)
            throws SQLException {

        List<Vente> ventes = new java.util.ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM vente WHERE 1=1");

        if (from != null) {
            sql.append(" AND date >= ?");
        }

        if (to != null) {
            sql.append(" AND date <= ?");
        }

        sql.append(" ORDER BY date, id");

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql.toString())) {

            int index = 1;

            if (from != null) {
                statement.setDate(index++, Date.valueOf(from));
            }

            if (to != null) {
                statement.setDate(index, Date.valueOf(to));
            }

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Vente vente = lireVente(connection,
                            result.getInt("id"));

                    ventes.add(vente);
                }
            }
        }

        return ventes;
    }

    public Vente trouverParId(int id) throws SQLException {

        try (Connection connection = dataSource.getConnection()) {
            return lireVente(connection, id);
        }
    }

    private Vente lireVente(Connection connection, int id)
            throws SQLException {

        String sql = "SELECT * FROM vente WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return null;
                }

                LocalDate date = result.getDate("date").toLocalDate();
                String client = result.getString("client");

                Set<Chaussette> chaussettes = new LinkedHashSet<>();

                String sockSql = """
                    SELECT c.*
                    FROM chaussette c
                    JOIN vente_chaussette vc
                    ON c.id = vc.chaussette_id
                    WHERE vc.vente_id = ?
                    ORDER BY c.id
                """;

                try (PreparedStatement sockStatement =
                             connection.prepareStatement(sockSql)) {

                    sockStatement.setInt(1, id);

                    try (ResultSet socks = sockStatement.executeQuery()) {
                        while (socks.next()) {
                            chaussettes.add(new Chaussette(
                                    socks.getInt("id"),
                                    socks.getString("taille"),
                                    socks.getString("couleur"),
                                    socks.getString("tissu"),
                                    socks.getDouble("prix")
                            ));
                        }
                    }
                }

                return new Vente(id, date, client, chaussettes,
                        calculerTotal(chaussettes));
            }
        }
    }

    private Set<Chaussette> verifierDisponibilite(
            Connection connection, Set<Integer> ids)
            throws SQLException {

        Set<Chaussette> chaussettes = new LinkedHashSet<>();

        for (int id : ids) {

            String sql = """
                SELECT c.*
                FROM chaussette c
                WHERE c.id = ?
                AND NOT EXISTS (
                    SELECT 1 FROM vente_chaussette vc
                    WHERE vc.chaussette_id = c.id
                )
                FOR UPDATE
            """;

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, id);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        throw new IllegalStateException(
                                "Sock " + id + " is unavailable");
                    }

                    chaussettes.add(new Chaussette(
                            result.getInt("id"),
                            result.getString("taille"),
                            result.getString("couleur"),
                            result.getString("tissu"),
                            result.getDouble("prix")
                    ));
                }
            }
        }

        return chaussettes;
    }

    private void associerChaussettes(
            Connection connection, int venteId, Set<Integer> ids)
            throws SQLException {

        String sql = """
            INSERT INTO vente_chaussette (vente_id, chaussette_id)
            VALUES (?, ?)
        """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (int id : ids) {
                statement.setInt(1, venteId);
                statement.setInt(2, id);
                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private double calculerTotal(Set<Chaussette> chaussettes) {

        return chaussettes.stream()
                .mapToDouble(Chaussette::getPrix)
                .sum();
    }
}
