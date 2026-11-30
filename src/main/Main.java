package main;

import service.FoodService;
import service.MealService;
import web.WebServer;

public class Main {
    public static void main(String[] args) {
        try {
            FoodService foodService = new FoodService();
            MealService mealService = new MealService();
            WebServer.start(foodService, mealService);
        } catch (Exception e) {
            System.out.println("Could not start the application: " + e.getMessage());
            System.out.println("Check that the selected port is available and Java 17 is installed.");
            System.out.println("To use another port, start with -Dnutri.port=8081.");
        }
    }
}
