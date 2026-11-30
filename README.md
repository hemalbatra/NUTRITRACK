# NutriTrack — Food Nutrition Calculator and Management System

A second-year Core Java project: **Java 17 (standard library only), HTML, CSS and vanilla JavaScript.**
The Java program hosts both the API and the web page, so you only run one thing.
No database, no framework, no Stream API, no lambdas, no multithreading code in Java.

> **Data is stored in memory only.** Meals, goal, history, custom foods and favourites are lost when the server stops.

## Features
**Original features (all kept)**
- 40 predefined foods in five categories; search with recent-search chips, category filter, sorting.
- Serving-based nutrition; Breakfast / Lunch / Dinner / Snacks planner; daily calorie goal.
- Custom foods (create / delete), food comparison, rule-based protein picks, session meal history.

**Newer features**
1. **Nutrition analytics dashboard** — calories, goal, remaining; protein / carbs / fat / fibre progress bars; meal-wise calorie distribution (CSS donut + bars). Updates automatically after every add, remove or serving change.
2. **Edit serving quantity** — `−` / `+` buttons (0.25 steps) and direct typing for every meal item; everything recalculates; zero, negative, non-numeric and over-limit values are rejected with a message.
3. **Favourite foods** — ☆/★ on every food card, "Favourites only" filter, separate Favourites tab (stored in a `HashSet<Food>`).
4. **Detailed daily nutrition report** — totals, per-meal summaries, most consumed food, highest-protein meal, goal status; **Print report** button uses the browser's print dialog (no libraries).

Nutrition values are approximate and educational, not medical advice.

## Requirements
JDK 17 or newer, and a browser. Nothing to download.

## Quick start (Windows)
Double-click `RUN.bat`. It compiles the code, starts the server and you open **http://localhost:8080**.

## Windows PowerShell — compile and run
Open PowerShell **inside the `FoodNutritionCalculator` folder** (the one that contains `src` and `frontend`):
```powershell
New-Item -ItemType Directory -Force out
javac --release 17 -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
java -cp out main.Main
```
Open **http://localhost:8080**. Keep the terminal open; press Ctrl+C to stop.
Port busy? `java -Dnutri.port=8081 -cp out main.Main` and open http://localhost:8081.
The server must be started from the project folder because it serves the `frontend` folder by relative path.

## Using the app
| Tab | What it is for |
|---|---|
| Dashboard | Calories, goal, nutrient progress bars, meal-wise calorie distribution, goal update |
| Planner | Food library (search / filter / sort / favourites) and **My meals** with serving editing |
| Favourites | Your favourite foods with quick "Add to meal" |
| Report | Detailed daily report + **Print report** |
| Tools | Protein picks, compare two foods, custom foods, meal history |

**Printing:** open the Report tab → *Print report*. In the browser's print dialog choose a printer or "Save as PDF". Only the report is printed.

## Project structure
| Package | Contents |
|---|---|
| `model` | `NutritionInfo` (interface), abstract `Food` + 5 subclasses, `MealItem`, `Meal` |
| `service` | `FoodService` (catalogue, search, favourites, recommendations), `MealService` (meals, goal, targets, report helpers, history), `FoodData` |
| `exception` | `FoodNotFoundException`, `InvalidInputException` (checked), `InvalidGoalException` (unchecked) |
| `utility` | `Validator`, `CalorieComparator`, `ProteinComparator` |
| `web` | `WebServer`, `ApiHandler`, `Json`, `StaticFileHandler` |
| `main` | `Main` |
| `frontend` | `index.html`, `style.css`, `script.js` |

## Collections with Generics (viva notes)
Every collection states its element type, e.g. `HashSet<Food> favourites = new HashSet<Food>();`, so the compiler guarantees only `Food` objects go in and **no casts are needed**.

| Where | Declaration | Meaning |
|---|---|---|
| `FoodService` | `ArrayList<Food> foods` | all foods |
| `FoodService` | `HashMap<Integer, Food> byId` | food ID -> Food |
| `FoodService` | `LinkedList<String> recentSearches` | last 5 search words |
| `FoodService` | **`HashSet<Food> favourites`** | favourite foods, no duplicates (uses `Food.equals`/`hashCode`) |
| `FoodService.getTopProtein` | `PriorityQueue<Food>` | highest protein first |
| `Meal` | `ArrayList<MealItem> items` | entries of one meal |
| `MealService` | `LinkedHashMap<String, Meal> meals` | meal name -> Meal (keeps order) |
| `MealService` | **`LinkedHashMap<String, Double> servingsByFood()`** | food name -> total servings (report's "most consumed") |
| `MealService` | `TreeMap<String, String> history` | date -> summary (sorted by date) |
| `Food` | `Comparable<Food>` | natural order by name |
| `CalorieComparator`, `ProteinComparator` | `Comparator<Food>` | custom orders |

Also used: `Iterator`, `Collections.sort`, multi-catch, custom checked/unchecked exceptions, `StringBuilder`, wrapper classes (`Integer`, `Double`). No lambdas, streams or method references in Java.

## API
Base path `/api`. GET uses a query string, POST uses form parameters. Responses are JSON. Errors are `{"error":"message"}` with status 400 (invalid input), 404 (unknown endpoint) or 500 (unexpected error).

| Method | Route | Parameters |
|---|---|---|
| GET | `/api/foods` | `q`, `category`, `sort` (name/calories/protein), `favourites` (true/false) |
| GET | `/api/compare` | `a`, `b` (food IDs) |
| GET | `/api/recommendations` | none (top 5 protein foods) |
| GET | `/api/searches` | none (last 5 search words) |
| POST | `/api/custom` | `name`, `serving`, `category`, `calories`, `protein`, `carbs`, `fat`, `fibre` |
| POST | `/api/custom/delete` | `id` |
| GET | `/api/favourites` | none |
| POST | `/api/favourites/add` | `id` |
| POST | `/api/favourites/remove` | `id` |
| GET | `/api/meals` | none (meals, totals, goal, status, targets, mealPercent) |
| POST | `/api/add` | `id`, `meal`, `servings` (0.1 to 20) |
| POST | `/api/servings` | `id`, `meal`, `servings` (0.1 to 20) |
| POST | `/api/remove` | `id`, `meal` |
| POST | `/api/clear` | `meal` |
| POST | `/api/goal` | `goal` (500 to 10000) |
| GET | `/api/report` | none (daily report) |
| POST | `/api/history` | `date` (YYYY-MM-DD) |
| GET | `/api/history` | none |

## Data storage and limitations
- In-memory only; everything resets when the server stops. No database or files.
- `com.sun.net.httpserver.HttpServer` is a standard-library component, not a syllabus topic.
- Google Fonts load if online; offline the page falls back to a system font.
- Nutrient targets on the dashboard are a simple rule of thumb from the calorie goal, not personalised or medical advice.
- Single user, no login.
