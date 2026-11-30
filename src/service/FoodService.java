package service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.PriorityQueue;
import model.*;
import exception.FoodNotFoundException;
import utility.CalorieComparator;
import utility.ProteinComparator;

public class FoodService {

    public static final int FIRST_CUSTOM_ID = 100;

    private ArrayList<Food> foods = new ArrayList<Food>();
    private HashMap<Integer, Food> byId = new HashMap<Integer, Food>();
    private LinkedList<String> recentSearches = new LinkedList<String>();
    private HashSet<Food> favourites = new HashSet<Food>();
    private int nextId = FIRST_CUSTOM_ID;

    public FoodService() {
        String[][] data = FoodData.DATA;
        for (int i = 0; i < data.length; i++) {
            int id = i + 1;
            String name = data[i][0];
            String category = data[i][1];
            String serving = data[i][2];
            double c = Double.parseDouble(data[i][3]);
            double p = Double.parseDouble(data[i][4]);
            double carbs = Double.parseDouble(data[i][5]);
            double fat = Double.parseDouble(data[i][6]);
            double fibre = Double.parseDouble(data[i][7]);
            Food food;
            if (category.equals("Fruit")) food = new Fruit(id,name,serving,c,p,carbs,fat,fibre);
            else if (category.equals("Vegetable")) food = new Vegetable(id,name,serving,c,p,carbs,fat,fibre);
            else if (category.equals("Grain")) food = new Grain(id,name,serving,c,p,carbs,fat,fibre);
            else if (category.equals("Dairy")) food = new DairyFood(id,name,serving,c,p,carbs,fat,fibre);
            else food = new ProteinFood(id,name,serving,c,p,carbs,fat,fibre);
            foods.add(food);
            byId.put(Integer.valueOf(id), food);
        }
    }

    public ArrayList<Food> getAll() { return new ArrayList<Food>(foods); }

    public Food findById(int id) throws FoodNotFoundException {
        Food food = byId.get(Integer.valueOf(id));
        if (food == null) throw new FoodNotFoundException("Food ID " + id + " was not found.");
        return food;
    }

    public ArrayList<Food> search(String query, String category, String sort, boolean favouritesOnly) {
        ArrayList<Food> result = new ArrayList<Food>();
        String q = query == null ? "" : query.trim().toLowerCase();
        for (int i = 0; i < foods.size(); i++) {
            Food food = foods.get(i);
            boolean nameMatch = food.getName().toLowerCase().contains(q);
            boolean categoryMatch = category == null || category.length() == 0 ||
                category.equalsIgnoreCase("All") || food.getCategory().equalsIgnoreCase(category);
            boolean favouriteMatch = !favouritesOnly || favourites.contains(food);
            if (nameMatch && categoryMatch && favouriteMatch) result.add(food);
        }
        if (q.length() > 0) rememberSearch(q);

        if ("calories".equals(sort)) Collections.sort(result, new CalorieComparator());
        else if ("protein".equals(sort)) Collections.sort(result, new ProteinComparator());
        else Collections.sort(result);
        return result;
    }

    public void addFavourite(int id) throws FoodNotFoundException {
        favourites.add(findById(id));
    }

    public boolean removeFavourite(int id) {
        Food food = byId.get(Integer.valueOf(id));
        return food != null && favourites.remove(food);
    }

    public boolean isFavourite(Food food) { return favourites.contains(food); }

    public ArrayList<Food> getFavourites() {
        ArrayList<Food> result = new ArrayList<Food>(favourites);
        Collections.sort(result);
        return result;
    }

    private void rememberSearch(String q) {
        recentSearches.remove(q);
        recentSearches.addFirst(q);
        while (recentSearches.size() > 5) recentSearches.removeLast();
    }

    public ArrayList<Food> getTopProtein(int count) {
        PriorityQueue<Food> queue = new PriorityQueue<Food>(11, new ProteinComparator());
        queue.addAll(foods);
        ArrayList<Food> result = new ArrayList<Food>();
        while (!queue.isEmpty() && result.size() < count) result.add(queue.poll());
        return result;
    }

    public ArrayList<String> getRecentSearches() {
        return new ArrayList<String>(recentSearches);
    }

    public boolean nameExists(String name) {
        for (int i = 0; i < foods.size(); i++) {
            Food food = foods.get(i);
            if (food.getName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public Food addCustom(String name, String category, String serving, double cal,
                          double protein, double carbs, double fat, double fibre) {
        int id = nextId++;
        Food food;
        if ("Fruits".equalsIgnoreCase(category))
            food = new Fruit(id, name, serving, cal, protein, carbs, fat, fibre);
        else if ("Vegetables".equalsIgnoreCase(category))
            food = new Vegetable(id, name, serving, cal, protein, carbs, fat, fibre);
        else if ("Grains".equalsIgnoreCase(category))
            food = new Grain(id, name, serving, cal, protein, carbs, fat, fibre);
        else if ("Dairy".equalsIgnoreCase(category))
            food = new DairyFood(id, name, serving, cal, protein, carbs, fat, fibre);
        else
            food = new ProteinFood(id, name, serving, cal, protein, carbs, fat, fibre);
        foods.add(food);
        byId.put(Integer.valueOf(food.getId()), food);
        return food;
    }

    public static boolean isCustomId(int id) { return id >= FIRST_CUSTOM_ID; }

    public boolean deleteCustom(int id) {
        Food food = byId.get(Integer.valueOf(id));
        if (food == null || !isCustomId(id)) return false;
        byId.remove(Integer.valueOf(id));
        favourites.remove(food);
        return foods.remove(food);
    }
}
