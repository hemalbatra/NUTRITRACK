package service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.TreeMap;
import model.*;
import exception.InvalidGoalException;

public class MealService {
    private LinkedHashMap<String, Meal> meals = new LinkedHashMap<String, Meal>();
    private double calorieGoal = 2000;
    private TreeMap<String, String> history = new TreeMap<String, String>();

    public MealService() {
        meals.put("Breakfast", new Meal("Breakfast"));
        meals.put("Lunch", new Meal("Lunch"));
        meals.put("Dinner", new Meal("Dinner"));
        meals.put("Snacks", new Meal("Snacks"));
    }

    public Meal getMeal(String name) {
        return meals.get(name);
    }
    public LinkedHashMap<String, Meal> getMeals() { return meals; }

    public void setGoal(double goal) {
        if (Double.isNaN(goal) || Double.isInfinite(goal) || goal < 500 || goal > 10000)
            throw new InvalidGoalException("Please enter a goal between 500 and 10000 kcal.");
        calorieGoal = goal;
    }
    public double getGoal() { return calorieGoal; }

    public double total(int type) {
        double sum = 0;
        Iterator<Meal> it = meals.values().iterator();
        while (it.hasNext()) {
            Meal m = it.next();
            if (type == NutritionInfo.CALORIES) sum += m.getCalories();
            else if (type == NutritionInfo.PROTEIN) sum += m.getProtein();
            else if (type == NutritionInfo.CARBS) sum += m.getCarbs();
            else if (type == NutritionInfo.FAT) sum += m.getFat();
            else sum += m.getFibre();
        }
        return sum;
    }

    public int removeFoodEverywhere(int foodId) {
        int removed = 0;
        Iterator<Meal> it = meals.values().iterator();
        while (it.hasNext()) {
            Meal m = it.next();
            if (m.removeFood(foodId)) removed++;
        }
        return removed;
    }

    public void saveDay(String date) {
        StringBuilder summary = new StringBuilder();
        Iterator<Meal> it = meals.values().iterator();
        while (it.hasNext()) {
            Meal m = it.next();
            summary.append(m.getName()).append(": ")
                .append(m.getItems().size()).append(" item(s), ")
                .append(Math.round(m.getCalories())).append(" kcal | ");
        }
        summary.append("Total: ").append(Math.round(total(NutritionInfo.CALORIES))).append(" kcal, ")
            .append(String.format("%.1f", total(NutritionInfo.PROTEIN))).append(" g protein, ")
            .append(String.format("%.1f", total(NutritionInfo.CARBS))).append(" g carbs, ")
            .append(String.format("%.1f", total(NutritionInfo.FAT))).append(" g fat, ")
            .append(String.format("%.1f", total(NutritionInfo.FIBRE))).append(" g fibre");
        history.put(date, summary.toString());
    }
    public TreeMap<String, String> getHistory() { return history; }

    public String goalStatus() {
        double consumed = total(NutritionInfo.CALORIES);
        if (consumed > calorieGoal) return "Goal exceeded";
        if (consumed >= calorieGoal) return "Goal reached";
        return "In progress";
    }

    public String goalStatusDetail() {
        double consumed = total(NutritionInfo.CALORIES);
        if (consumed == 0) return "Nothing logged yet: " + Math.round(calorieGoal) + " kcal remaining";
        if (consumed > calorieGoal) return "Over goal by " + Math.round(consumed - calorieGoal) + " kcal";
        if (consumed == calorieGoal) return "Goal reached exactly";
        return "Under goal: " + Math.round(calorieGoal - consumed) + " kcal remaining";
    }

    public double target(int type) {
        if (type == NutritionInfo.CALORIES) return calorieGoal;
        if (type == NutritionInfo.PROTEIN) return calorieGoal * 0.20 / 4;
        if (type == NutritionInfo.CARBS) return calorieGoal * 0.50 / 4;
        if (type == NutritionInfo.FAT) return calorieGoal * 0.30 / 9;
        return calorieGoal / 1000 * 14;
    }

    public double mealPercent(String mealName) {
        double all = total(NutritionInfo.CALORIES);
        Meal m = meals.get(mealName);
        if (m == null || all <= 0) return 0;
        return m.getCalories() / all * 100;
    }

    public LinkedHashMap<String, Double> servingsByFood() {
        LinkedHashMap<String, Double> totals = new LinkedHashMap<String, Double>();
        Iterator<Meal> it = meals.values().iterator();
        while (it.hasNext()) {
            ArrayList<MealItem> items = it.next().getItems();
            for (int i = 0; i < items.size(); i++) {
                MealItem item = items.get(i);
                String name = item.getFood().getName();
                Double old = totals.get(name);
                totals.put(name, Double.valueOf(old == null ? item.getServings() : old.doubleValue() + item.getServings()));
            }
        }
        return totals;
    }

    public String mostConsumedFood() {
        String best = null;
        double bestServings = 0;
        LinkedHashMap<String, Double> totals = servingsByFood();
        Iterator<String> it = totals.keySet().iterator();
        while (it.hasNext()) {
            String name = it.next();
            double s = totals.get(name).doubleValue();
            if (s > bestServings) {
                bestServings = s;
                best = name;
            }
        }
        return best;
    }

    public Meal highestProteinMeal() {
        Meal best = null;
        double bestProtein = 0;
        Iterator<Meal> it = meals.values().iterator();
        while (it.hasNext()) {
            Meal m = it.next();
            if (m.getProtein() > bestProtein) {
                bestProtein = m.getProtein();
                best = m;
            }
        }
        return best;
    }
}
