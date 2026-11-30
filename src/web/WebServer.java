package web;

import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.net.InetSocketAddress;
import service.FoodService;
import service.MealService;

public class WebServer {
    public static void start(FoodService foods, MealService meals) throws Exception {
        int port = Integer.getInteger("nutri.port", 8080).intValue();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", new ApiHandler(foods, meals));

        server.createContext("/", new StaticFileHandler(new File("frontend")));

        server.start();
        System.out.println("Food Nutrition Calculator running at http://localhost:" + port);
        System.out.println("Keep this terminal open while using the application.");
    }
}
