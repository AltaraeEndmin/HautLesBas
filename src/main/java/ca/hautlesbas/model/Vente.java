package ca.hautlesbas.model;

import java.time.LocalDate;
import java.util.Set;

public class Vente {

    private int id;
    private LocalDate date;
    private String client;
    private Set<Chaussette> chaussettes;
    private double total;

    public Vente() {
    }

    public Vente(int id, LocalDate date, String client,
                 Set<Chaussette> chaussettes, double total) {
        this.id = id;
        this.date = date;
        this.client = client;
        this.chaussettes = chaussettes;
        this.total = total;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getClient() {
        return client;
    }

    public void setClient(String client) {
        this.client = client;
    }

    public Set<Chaussette> getChaussettes() {
        return chaussettes;
    }

    public void setChaussettes(Set<Chaussette> chaussettes) {
        this.chaussettes = chaussettes;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }
}

