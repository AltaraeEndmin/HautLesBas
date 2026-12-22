package ca.hautlesbas.service;

import ca.hautlesbas.dao.ChaussetteDAO;
import ca.hautlesbas.model.Chaussette;

import java.sql.SQLException;
import java.util.List;

public class ChaussetteService {

    private final ChaussetteDAO dao;

    public ChaussetteService(ChaussetteDAO dao) {
        this.dao = dao;
    }

    public Chaussette ajouter(Chaussette chaussette)
            throws SQLException {

        valider(chaussette);
        return dao.ajouter(chaussette);
    }

    public Chaussette modifier(Chaussette chaussette)
            throws SQLException {

        valider(chaussette);
        return dao.modifier(chaussette);
    }

    public void supprimer(int id) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException("Invalid sock ID");
        }

        dao.supprimer(id);
    }

    public List<Chaussette> listerDisponibles()
            throws SQLException {

        return dao.listerDisponibles();
    }

    public List<Chaussette> rechercher(String couleur, String taille)
            throws SQLException {

        return dao.rechercher(couleur, taille);
    }

    private void valider(Chaussette chaussette) {

        if (chaussette == null) {
            throw new IllegalArgumentException("Sock cannot be null");
        }

        String taille = chaussette.getTaille();

        if (taille == null ||
                !List.of("petit", "medium", "grand")
                        .contains(taille.toLowerCase())) {

            throw new IllegalArgumentException("Invalid size");
        }

        if (chaussette.getCouleur() == null ||
                chaussette.getCouleur().isBlank()) {

            throw new IllegalArgumentException("Color cannot be empty");
        }

        if (chaussette.getTissu() == null ||
                chaussette.getTissu().isBlank()) {

            throw new IllegalArgumentException("Fabric cannot be empty");
        }

        if (!Double.isFinite(chaussette.getPrix()) ||
                chaussette.getPrix() <= 0) {

            throw new IllegalArgumentException("Price must be positive");
        }
    }
}
