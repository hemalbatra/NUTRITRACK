package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import model.*;
import service.*;
import exception.*;
import utility.Validator;

public class ApiHandler implements HttpHandler {
    private FoodService foodService;
    private MealService mealService;

    public ApiHandler(FoodService fs, MealService ms) {
        foodService = fs;
        mealService = ms;
    }

    public void handle(HttpExchange ex) throws IOException {

        try {
            String path = ex.getRequestURI().getPath();
            String method = ex.getRequestMethod();
            Map<String, String> params = parseParams(ex);
            String response;
            int status = 200;

            if ("/api/foods".equals(path) && "GET".equals(method)) {
                boolean favouritesOnly = "true".equalsIgnoreCase(value(params,"favourites","false"));
                response = Json.foods(foodService.search(value(params,"q",""),
                    value(params,"category","All"), value(params,"sort","name"), favouritesOnly), foodService);
            } else if ("/api/meals".equals(path) && "GET".equals(method)) {
                response = mealResponse();
            } else if ("/api/add".equals(path) && "POST".equals(method)) {
                int id = Validator.integer(value(params,"id",""), "Food ID");
                double servings = Validator.servings(value(params,"servings","1"), "Servings");
                String mealName = value(params,"meal","Breakfast");
                Meal meal = mealService.getMeal(mealName);
                if (meal == null) throw new InvalidInputException("Choose a valid meal.");
                meal.addFood(foodService.findById(id), servings);
                response = "{\"message\":\"Food added successfully.\"}";
            } else if ("/api/servings".equals(path) && "POST".equals(method)) {

                int id = Validator.integer(value(params,"id",""), "Food ID");
                double servings = Validator.servings(value(params,"servings",""), "Servings");
                Meal meal = mealService.getMeal(value(params,"meal","Breakfast"));
                if (meal == null) throw new InvalidInputException("Choose a valid meal.");
                meal.updateServings(id, servings);
                response = "{\"message\":\"Servings updated.\"}";
            } else if ("/api/favourites".equals(path) && "GET".equals(method)) {
                response = Json.foods(foodService.getFavourites(), foodService);
            } else if ("/api/favourites/add".equals(path) && "POST".equals(method)) {
                foodService.addFavourite(Validator.integer(value(params,"id",""), "Food ID"));
                response = "{\"message\":\"Added to favourites.\"}";
            } else if ("/api/favourites/remove".equals(path) && "POST".equals(method)) {
                int id = Validator.integer(value(params,"id",""), "Food ID");
                if (!foodService.removeFavourite(id)) throw new InvalidInputException("That food is not in your favourites.");
                response = "{\"message\":\"Removed from favourites.\"}";
            } else if ("/api/report".equals(path) && "GET".equals(method)) {
                response = reportResponse();
            } else if ("/api/remove".equals(path) && "POST".equals(method)) {
                int id = Validator.integer(value(params,"id",""), "Food ID");
                String mealName = value(params,"meal","Breakfast");
                Meal meal = mealService.getMeal(mealName);
                if (meal == null || !meal.removeFood(id)) throw new InvalidInputException("Food entry was not found in that meal.");
                response = "{\"message\":\"Food removed.\"}";
            } else if ("/api/clear".equals(path) && "POST".equals(method)) {
                String mealName = value(params,"meal","Breakfast");
                Meal meal = mealService.getMeal(mealName);
                if (meal == null) throw new InvalidInputException("Choose a valid meal.");
                meal.clear();
                response = "{\"message\":\"Meal cleared.\"}";
            } else if ("/api/goal".equals(path) && "POST".equals(method)) {
                double goal = Validator.number(value(params,"goal",""), "Calorie goal");
                mealService.setGoal(goal);
                response = "{\"message\":\"Daily goal updated.\"}";
            } else if ("/api/custom/delete".equals(path) && "POST".equals(method)) {
                int id = Validator.integer(value(params,"id",""), "Food ID");
                if (!foodService.deleteCustom(id)) throw new InvalidInputException("Only existing custom foods can be deleted.");

                int removed = mealService.removeFoodEverywhere(id);
                response = "{\"message\":\"Custom food deleted." +
                    (removed > 0 ? " It was also removed from " + removed + " meal(s)." : "") + "\"}";
            } else if ("/api/custom".equals(path) && "POST".equals(method)) {
                String name = value(params,"name","").trim();
                if (name.length() < 2 || name.length() > 60)
                    throw new InvalidInputException("Food name must contain 2 to 60 characters.");
                if (foodService.nameExists(name))
                    throw new InvalidInputException("A food named \"" + name + "\" already exists.");
                String serving = value(params,"serving","1 serving").trim();
                if (serving.length() == 0) serving = "1 serving";
                if (serving.length() > 40) throw new InvalidInputException("Serving description must be 40 characters or fewer.");
                double cal = nonNegative(params,"calories");
                double protein = nonNegative(params,"protein");
                double carbs = nonNegative(params,"carbs");
                double fat = nonNegative(params,"fat");
                double fibre = nonNegative(params,"fibre");
                String category = value(params,"category","Protein Foods");
                if (!"Fruits".equals(category) && !"Vegetables".equals(category) &&
                    !"Grains".equals(category) && !"Protein Foods".equals(category) &&
                    !"Dairy".equals(category)) {
                    throw new InvalidInputException("Choose a valid food category.");
                }
                Food f = foodService.addCustom(name, category, serving,
                    cal, protein, carbs, fat, fibre);
                response = "{\"message\":\"Custom food added.\",\"food\":" + Json.food(f, foodService) + "}";
            } else if ("/api/compare".equals(path) && "GET".equals(method)) {
                Food a = foodService.findById(Validator.integer(value(params,"a",""),"First food ID"));
                Food b = foodService.findById(Validator.integer(value(params,"b",""),"Second food ID"));
                response = "{\"first\":" + Json.food(a, foodService) + ",\"second\":" + Json.food(b, foodService) + "}";
            } else if ("/api/recommendations".equals(path) && "GET".equals(method)) {
                response = Json.foods(foodService.getTopProtein(5), foodService);
            } else if ("/api/searches".equals(path) && "GET".equals(method)) {
                response = Json.stringArray(foodService.getRecentSearches());
            } else if ("/api/history".equals(path) && "POST".equals(method)) {
                String date = value(params,"date",java.time.LocalDate.now().toString());
                try {
                    java.time.LocalDate.parse(date);
                } catch (java.time.format.DateTimeParseException dateError) {
                    throw new InvalidInputException("Date must use YYYY-MM-DD format.");
                }
                mealService.saveDay(date);
                response = "{\"message\":\"Today's summary saved in session history.\"}";
            } else if ("/api/history".equals(path) && "GET".equals(method)) {
                response = historyResponse();
            } else {
                status = 404;
                response = "{\"error\":\"Endpoint not found.\"}";
            }
            send(ex,status,response);
        } catch (FoodNotFoundException | InvalidInputException | InvalidGoalException ex2) {

            send(ex,400,"{\"error\":" + Json.quote(ex2.getMessage()) + "}");
        } catch (Exception ex2) {

            send(ex,500,"{\"error\":" + Json.quote("Unexpected server error. Please try again.") + "}");
        } finally {
            ex.close();
        }
    }

    private double nonNegative(Map<String, String> p, String key) throws InvalidInputException {
        double v = Validator.number(value(p,key,""), key);
        if (v < 0 || v > 10000) throw new InvalidInputException("Enter a valid non-negative value for " + key + " (0 to 10000).");
        return v;
    }

    private String mealResponse() {
        StringBuilder b = new StringBuilder();
        b.append("{\"meals\":").append(Json.meals(mealService.getMeals(), foodService));
        b.append(",\"goal\":").append(Json.num(mealService.getGoal()));
        b.append(",\"calories\":").append(Json.num(mealService.total(NutritionInfo.CALORIES)));
        b.append(",\"protein\":").append(Json.num(mealService.total(NutritionInfo.PROTEIN)));
        b.append(",\"carbs\":").append(Json.num(mealService.total(NutritionInfo.CARBS)));
        b.append(",\"fat\":").append(Json.num(mealService.total(NutritionInfo.FAT)));
        b.append(",\"fibre\":").append(Json.num(mealService.total(NutritionInfo.FIBRE)));
        b.append(",\"status\":").append(Json.quote(mealService.goalStatus()));
        b.append(",\"targets\":{\"protein\":").append(Json.num(mealService.target(NutritionInfo.PROTEIN)));
        b.append(",\"carbs\":").append(Json.num(mealService.target(NutritionInfo.CARBS)));
        b.append(",\"fat\":").append(Json.num(mealService.target(NutritionInfo.FAT)));
        b.append(",\"fibre\":").append(Json.num(mealService.target(NutritionInfo.FIBRE))).append("}");
        b.append(",\"mealPercent\":{");
        Iterator<String> it = mealService.getMeals().keySet().iterator();
        boolean first = true;
        while (it.hasNext()) {
            String name = it.next();
            if (!first) b.append(",");
            first = false;
            b.append(Json.quote(name)).append(":").append(Json.num(mealService.mealPercent(name)));
        }
        return b.append("}}").toString();
    }

    private String reportResponse() {
        StringBuilder b = new StringBuilder();
        double calories = mealService.total(NutritionInfo.CALORIES);
        b.append("{\"date\":").append(Json.quote(java.time.LocalDate.now().toString()));
        b.append(",\"goal\":").append(Json.num(mealService.getGoal()));
        b.append(",\"calories\":").append(Json.num(calories));
        b.append(",\"protein\":").append(Json.num(mealService.total(NutritionInfo.PROTEIN)));
        b.append(",\"carbs\":").append(Json.num(mealService.total(NutritionInfo.CARBS)));
        b.append(",\"fat\":").append(Json.num(mealService.total(NutritionInfo.FAT)));
        b.append(",\"fibre\":").append(Json.num(mealService.total(NutritionInfo.FIBRE)));
        b.append(",\"status\":").append(Json.quote(mealService.goalStatus()));
        b.append(",\"statusDetail\":").append(Json.quote(mealService.goalStatusDetail()));
        b.append(",\"meals\":").append(Json.meals(mealService.getMeals(), foodService));
        String most = mealService.mostConsumedFood();
        if (most == null) {
            b.append(",\"mostConsumed\":null");
        } else {
            b.append(",\"mostConsumed\":{\"name\":").append(Json.quote(most))
                .append(",\"servings\":").append(Json.num(mealService.servingsByFood().get(most).doubleValue())).append("}");
        }
        Meal best = mealService.highestProteinMeal();
        if (best == null) {
            b.append(",\"highestProteinMeal\":null");
        } else {
            b.append(",\"highestProteinMeal\":{\"name\":").append(Json.quote(best.getName()))
                .append(",\"protein\":").append(Json.num(best.getProtein())).append("}");
        }
        return b.append("}").toString();
    }

    private String historyResponse() {
        StringBuilder b = new StringBuilder("[");
        Iterator<Map.Entry<String, String>> it = mealService.getHistory().entrySet().iterator();
        boolean first = true;
        while (it.hasNext()) {
            Map.Entry<String, String> e = it.next();
            if (!first) b.append(",");
            first = false;
            b.append("{\"date\":").append(Json.quote(e.getKey()))
                .append(",\"summary\":").append(Json.quote(e.getValue())).append("}");
        }
        return b.append("]").toString();
    }

    private Map<String, String> parseParams(HttpExchange ex) throws IOException {
        Map<String, String> map = new HashMap<String, String>();
        String raw = ex.getRequestURI().getRawQuery();
        if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
            InputStream in = ex.getRequestBody();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer,0,n);
            String body = new String(out.toByteArray(), StandardCharsets.UTF_8);
            if (body.length() > 0) raw = body;
        }
        if (raw != null) {
            String[] pairs = raw.split("&");
            for (int i = 0; i < pairs.length; i++) {
                String[] parts = pairs[i].split("=",2);
                String key = URLDecoder.decode(parts[0], "UTF-8");
                String val = parts.length > 1 ? URLDecoder.decode(parts[1], "UTF-8") : "";
                map.put(key,val);
            }
        }
        return map;
    }

    private String value(Map<String, String> map, String key, String fallback) {
        String v = map.get(key);
        return v == null ? fallback : v;
    }

    private void send(HttpExchange ex, int status, String response) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type","application/json; charset=UTF-8");
        ex.sendResponseHeaders(status,bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }
}
