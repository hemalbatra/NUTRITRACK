package web;

import java.util.ArrayList;
import java.util.Map;
import java.util.Iterator;
import model.*;
import service.FoodService;

public class Json {
    public static String quote(String value) {
        if (value == null) return "null";
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\"') b.append("\\\"");
            else if (c == '\\') b.append("\\\\");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else if (c < 32) b.append(' ');
            else b.append(c);
        }
        b.append("\"");
        return b.toString();
    }

    public static String stringArray(ArrayList<String> list) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) b.append(",");
            b.append(quote(list.get(i)));
        }
        return b.append("]").toString();
    }

    public static double num(double value) {
        return Math.round(value * 100) / 100.0;
    }

    public static String food(Food f, FoodService foodService) {
        return "{\"id\":" + f.getId() + ",\"name\":" + quote(f.getName()) +
            ",\"category\":" + quote(f.getCategory()) + ",\"serving\":" + quote(f.getServing()) +
            ",\"calories\":" + f.getCalories() + ",\"protein\":" + f.getProtein() +
            ",\"carbs\":" + f.getCarbs() + ",\"fat\":" + f.getFat() +
            ",\"fibre\":" + f.getFibre() +
            ",\"custom\":" + FoodService.isCustomId(f.getId()) +
            ",\"favourite\":" + foodService.isFavourite(f) + "}";
    }

    public static String foods(ArrayList<Food> list, FoodService foodService) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) b.append(",");
            b.append(food(list.get(i), foodService));
        }
        return b.append("]").toString();
    }

    public static String meals(Map<String, Meal> meals, FoodService foodService) {
        StringBuilder b = new StringBuilder("{");
        Iterator<String> it = meals.keySet().iterator();
        boolean first = true;
        while (it.hasNext()) {
            String name = it.next();
            Meal m = meals.get(name);
            if (!first) b.append(",");
            first = false;
            b.append(quote(name)).append(":{\"items\":[");
            ArrayList<MealItem> items = m.getItems();
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) b.append(",");
                MealItem item = items.get(i);
                b.append("{\"food\":").append(food(item.getFood(), foodService))
                    .append(",\"servings\":").append(num(item.getServings()))
                    .append(",\"calories\":").append(num(item.getCalories()))
                    .append(",\"protein\":").append(num(item.getProtein()))
                    .append(",\"carbs\":").append(num(item.getCarbs()))
                    .append(",\"fat\":").append(num(item.getFat()))
                    .append(",\"fibre\":").append(num(item.getFibre())).append("}");
            }
            b.append("],\"calories\":").append(num(m.getCalories()))
                .append(",\"protein\":").append(num(m.getProtein()))
                .append(",\"carbs\":").append(num(m.getCarbs()))
                .append(",\"fat\":").append(num(m.getFat()))
                .append(",\"fibre\":").append(num(m.getFibre())).append("}");
        }
        return b.append("}").toString();
    }
}
