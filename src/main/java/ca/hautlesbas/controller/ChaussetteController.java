package ca.hautlesbas.controller;

import ca.hautlesbas.model.Chaussette;
import ca.hautlesbas.service.ChaussetteService;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class ChaussetteController implements HttpHandler {

    private final ChaussetteService service;
    private final ObjectMapper mapper = new ObjectMapper();

    public ChaussetteController(ChaussetteService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            String remaining = path.substring("/chaussettes".length());

            if (remaining.isEmpty() || remaining.equals("/")) {

                switch (method) {

                    case "GET" -> {
                        Map<String, String> params =
                                lireParametres(exchange);

                        Object resultat;

                        if (params.containsKey("couleur") ||
                                params.containsKey("taille")) {

                            resultat = service.rechercher(
                                    params.get("couleur"),
                                    params.get("taille"));
                        } else {
                            resultat = service.listerDisponibles();
                        }

                        envoyer(exchange, 200, resultat);
                    }

                    case "POST" -> {
                        Chaussette chaussette = mapper.readValue(
                                exchange.getRequestBody(),
                                Chaussette.class);

                        envoyer(exchange, 201,
                                service.ajouter(chaussette));
                    }

                    default -> envoyerErreur(exchange, 405,
                            "Method not allowed");
                }

            } else {

                int id;

                try {
                    id = Integer.parseInt(remaining.substring(1));
                } catch (Exception e) {
                    throw new IllegalArgumentException("Invalid sock ID");
                }

                switch (method) {

                    case "PUT" -> {
                        Chaussette chaussette = mapper.readValue(
                                exchange.getRequestBody(),
                                Chaussette.class);

                        chaussette.setId(id);

                        envoyer(exchange, 200,
                                service.modifier(chaussette));
                    }

                    case "DELETE" -> {
                        service.supprimer(id);
                        envoyerVide(exchange, 200);
                    }

                    default -> envoyerErreur(exchange, 405,
                            "Method not allowed");
                }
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
