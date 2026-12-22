package ca.hautlesbas;

import ca.hautlesbas.database.Database;
import ca.hautlesbas.dao.ChaussetteDAO;
import ca.hautlesbas.dao.VenteDAO;
import ca.hautlesbas.service.ChaussetteService;
import ca.hautlesbas.service.VenteService;
import ca.hautlesbas.controller.ChaussetteController;
import ca.hautlesbas.controller.VenteController;

import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;

public class Main {

    public static void main(String[] args) {

        try {
            Database.initialize();

            var dataSource = Database.getDataSource();

            ChaussetteDAO chaussetteDAO =
                    new ChaussetteDAO(dataSource);

            VenteDAO venteDAO =
                    new VenteDAO(dataSource);

            ChaussetteService chaussetteService =
                    new ChaussetteService(chaussetteDAO);

            VenteService venteService =
                    new VenteService(venteDAO);

            ChaussetteController chaussetteController =
                    new ChaussetteController(chaussetteService);

            VenteController venteController =
                    new VenteController(venteService);

            HttpServer server = HttpServer.create(
                    new InetSocketAddress(8000), 0);

            server.createContext("/chaussettes", chaussetteController);
            server.createContext("/ventes", venteController);

            server.setExecutor(null);
            server.start();

            System.out.println("HautLesBas server started!");
            System.out.println("http://localhost:8000/chaussettes");
            System.out.println("http://localhost:8000/ventes");

            Runtime.getRuntime().addShutdownHook(
                    new Thread(() -> {
                        server.stop(0);
                        Database.close();
                    })
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
