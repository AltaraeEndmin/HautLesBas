
package ca.hautlesbas.controller;

import ca.hautlesbas.model.Vente;
import ca.hautlesbas.service.VenteService;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class VenteController implements HttpHandler {

    private final VenteService service;
    private final ObjectMapper mapper;

    public VenteController(VenteService service) {
        this.service = service;

        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public static class IdRequest {
        public int id;
    }

    public static class VenteRequest {
        public String client;
        public Set<IdRequest> chaussettes;
    }

    public static class ChaussettesRequest {
        public Set<IdRequest> chaussettes;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            String remaining = path.substring("/ventes".length());

            if (remaining.isEmpty() || remaining.equals("/")) {

                if (method.equals("POST")) {

                    VenteRequest request = mapper.readValue(
                            exchange.getRequestBody(),
                            VenteRequest.class);

                    if (request == null) {
                        throw new IllegalArgumentException("Invalid sale");
                    }

                    Vente vente = service.ajouter(
                            request.client,
                            convertirIds(request.chaussettes));

                    envoyer(exchange, 201, vente);
                    return;
                }

                if (method.equals("GET")) {

                    Map<String, String> params = lireParametres(exchange);

                    if (params.containsKey("from") || params.containsKey("to")) {

                        if (params.get("from") == null || params.get("to") == null) {
                            throw new IllegalArgumentException(
                                    "Both from and to dates are required");
                        }

                        LocalDate from = LocalDate.parse(params.get("from"));
                        LocalDate to = LocalDate.parse(params.get("to"));

                        envoyer(exchange, 200,
                                service.rechercherParDates(from, to));

                    } else {
                        envoyer(exchange, 200, service.lister());
                    }

                    return;
                }

                envoyerErreur(exchange, 405, "Method not allowed");
                return;
            }

            int id;

            try {
                id = Integer.parseInt(remaining.substring(1));
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid sale ID");
            }

            switch (method) {

                case "PATCH" -> {
                    ChaussettesRequest request = mapper.readValue(
                            exchange.getRequestBody(),
                            ChaussettesRequest.class);

                    if (request == null) {
                        throw new IllegalArgumentException("Invalid request");
                    }

                    Set<Integer> ids = convertirIds(request.chaussettes);

                    Vente vente = service.ajouterChaussettes(id, ids);

                    envoyer(exchange, 200, vente);
                }

                case "DELETE" -> {
                    service.supprimer(id);
                    envoyerVide(exchange, 200);
                }

                default -> envoyerErreur(exchange, 405,
                        "Method not allowed");
            }

        } catch (Exception e) {
            gererErreur(exchange, e);
        }
    }

    private Map<String, String> lireParametres(HttpExchange exchange) {

        Map<String, String> params = new HashMap<>();

        String query = exchange.getRequestURI().getRawQuery();

        if (query != null) {
            for (String param : query.split("&")) {

                String[] parties = param.split("=", 2);

                String cle = URLDecoder.decode(
                        parties[0], StandardCharsets.UTF_8);

                String valeur = parties.length > 1
                        ? URLDecoder.decode(
                        parties[1], StandardCharsets.UTF_8)
                        : "";

                params.put(cle, valeur);
            }
        }

        return params;
    }

    private Set<Integer> convertirIds(Set<IdRequest> demandes) {

        if (demandes == null) {
            throw new IllegalArgumentException(
                    "Sock list cannot be null");
        }

        Set<Integer> ids = new HashSet<>();

        for (IdRequest demande : demandes) {
            if (demande == null) {
                throw new IllegalArgumentException("Invalid sock");
            }

            ids.add(demande.id);
        }

        return ids;
    }

    private void envoyer(HttpExchange exchange, int status, Object objet)
            throws IOException {

        byte[] json = mapper.writeValueAsBytes(objet);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(status, json.length);

        try (var output = exchange.getResponseBody()) {
            output.write(json);
        }
    }

    private void envoyerVide(HttpExchange exchange, int status)
            throws IOException {

        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }

    private void envoyerErreur(HttpExchange exchange, int status, String message)
            throws IOException {

        envoyer(exchange, status, Map.of("error", message));
    }

    private void gererErreur(HttpExchange exchange, Exception e)
            throws IOException {

        int status;

        if (e instanceof IllegalArgumentException ||
                e instanceof java.time.DateTimeException ||
                e instanceof com.fasterxml.jackson.core.JsonProcessingException) {
            status = 400;
        } else if (e instanceof java.util.NoSuchElementException) {
            status = 404;
        } else if (e instanceof IllegalStateException) {
            status = 409;
        } else {
            status = 500;
            e.printStackTrace();
        }

        envoyerErreur(exchange, status,
                e.getMessage() == null ? "Unexpected error" : e.getMessage());
    }
}
