package ca.hautlesbas.service;

import ca.hautlesbas.dao.VenteDAO;
import ca.hautlesbas.model.Vente;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class VenteService {

    private final VenteDAO dao;

    public VenteService(VenteDAO dao) {
        this.dao = dao;
    }

    public Vente ajouter(String client, Set<Integer> ids)
            throws SQLException {

        valider(client, ids);
        return dao.ajouter(client, ids);
    }

    public Vente ajouterChaussettes(int venteId, Set<Integer> ids)
            throws SQLException {

        if (venteId <= 0) {
            throw new IllegalArgumentException("Invalid sale ID");
        }

        validerIds(ids);

        return dao.ajouterChaussettes(venteId, ids);
    }

    public void supprimer(int id) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException("Invalid sale ID");
        }

        dao.supprimer(id);
    }

    public List<Vente> lister() throws SQLException {
        return dao.lister();
    }

    public List<Vente> rechercherParDates(LocalDate from, LocalDate to)
            throws SQLException {

        if (from == null || to == null) {
            throw new IllegalArgumentException(
                    "Both dates are required");
        }

        if (to.isBefore(from)) {
            throw new IllegalArgumentException(
                    "End date must be after or equal to start date");
        }

        return dao.lister(from, to);
    }

    private void valider(String client, Set<Integer> ids) {

        if (client == null || client.isBlank()) {
            throw new IllegalArgumentException(
                    "Client cannot be empty");
        }

        validerIds(ids);
    }

    private void validerIds(Set<Integer> ids) {

        if (ids == null) {
            throw new IllegalArgumentException(
                    "Sock IDs cannot be null");
        }

        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException(
                    "Invalid sock ID");
        }
    }
}
