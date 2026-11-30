const API = "/api";
const $ = id => document.getElementById(id);
const MEALS = ["Breakfast", "Lunch", "Dinner", "Snacks"];
const SERVING_STEP = 0.25;
let foods = [];
let allFoods = [];
let favouritesOnly = false;
let toastTimer = null;

function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}
function toast(message, isError) {
  const box = $("toast");
  box.textContent = message;
  box.classList.toggle("error", !!isError);
  box.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => box.classList.remove("show"), isError ? 3600 : 2400);
}
function showError(e) { toast(e.message, true); }
async function request(path, options = {}) {
  const response = await fetch(API + path, options);
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || "Request failed.");
  return data;
}
function post(path, values) {
  return request(path, {method: "POST", headers: {"Content-Type": "application/x-www-form-urlencoded"},
    body: new URLSearchParams(values)});
}

function number(value) { return String(Math.round(Number(value || 0) * 10 + 1e-9) / 10); }

function servingText(value) { return String(Math.round(Number(value || 0) * 100 + 1e-9) / 100); }
function percentOf(value, total) { return total > 0 ? value / total * 100 : 0; }

function showView(name) {
  if (!$("view-" + name)) name = "dashboard";
  document.querySelectorAll(".view").forEach(v => v.classList.toggle("active", v.id === "view-" + name));
  document.querySelectorAll(".tab").forEach(t => t.classList.toggle("active", t.dataset.view === name));
  if (location.hash !== "#" + name) history.replaceState(null, "", "#" + name);
  window.scrollTo(0, 0);
}
document.querySelectorAll(".tab").forEach(tab => tab.addEventListener("click", () => showView(tab.dataset.view)));

async function loadFoods() {
  const q = encodeURIComponent($("searchInput").value);
  const category = encodeURIComponent($("categorySelect").value);
  const sort = encodeURIComponent($("sortSelect").value);
  foods = await request(`/foods?q=${q}&category=${category}&sort=${sort}&favourites=${favouritesOnly}`);
  $("foodCount").textContent = `${foods.length} food${foods.length === 1 ? "" : "s"}`;
  renderFoods();
  allFoods = await request("/foods?sort=name");
  fillCompare();
  await loadSearches();
}
async function loadSearches() {
  const words = await request("/searches");
  const box = $("recentSearches");
  box.innerHTML = "";
  if (!words.length) return;
  box.append(el("small", "", "Recent:"));
  words.forEach(word => {
    const chip = el("button", "chip", word);
    chip.type = "button";
    chip.onclick = () => { $("searchInput").value = word; loadFoods().catch(showError); };
    box.append(chip);
  });
}
async function deleteCustomFood(food) {
  if (!confirm(`Delete custom food "${food.name}"?\nIt will also be removed from any meals and favourites that contain it.`)) return;
  try {
    const data = await post("/custom/delete", {id: food.id});
    toast(data.message);
    await refreshEverything();
  } catch (e) { showError(e); }
}
async function toggleFavourite(food) {
  try {
    await post(food.favourite ? "/favourites/remove" : "/favourites/add", {id: food.id});
    toast(food.favourite ? `${food.name} removed from favourites.` : `${food.name} added to favourites.`);
    await loadFoods();
    await loadFavourites();
  } catch (e) { showError(e); }
}

function buildFoodCard(food) {
  const card = el("article", "food-card");
  const top = el("div", "food-card-top");
  const titles = el("div", "food-titles");
  titles.append(el("strong", "", food.name), el("small", "", food.custom ? food.category + " · Custom" : food.category));
  const star = el("button", "fav-btn" + (food.favourite ? " on" : ""), food.favourite ? "★" : "☆");
  star.type = "button";
  star.title = food.favourite ? "Remove from favourites" : "Add to favourites";
  star.setAttribute("aria-label", star.title + ": " + food.name);
  star.setAttribute("aria-pressed", String(food.favourite));
  star.onclick = () => toggleFavourite(food);
  top.append(titles, star);

  const meta = el("div", "food-meta", `${number(food.calories)} kcal · ${number(food.protein)} g protein`);
  const macros = el("small", "", `Carbs ${number(food.carbs)} g · Fat ${number(food.fat)} g · Fibre ${number(food.fibre)} g`);
  const serving = el("small", "", `Serving: ${food.serving}`);

  const row = el("div", "add-row");
  const meal = el("select");
  meal.setAttribute("aria-label", "Meal for " + food.name);
  MEALS.forEach(m => { const o = el("option", "", m); o.value = m; meal.append(o); });
  const qty = el("input");
  qty.type = "number"; qty.min = "0.1"; qty.max = "20"; qty.step = "0.25"; qty.value = "1";
  qty.setAttribute("aria-label", "Servings of " + food.name);
  const btn = el("button", "button button-dark", "Add");
  btn.onclick = async () => {
    try {
      await post("/add", {id: food.id, meal: meal.value, servings: qty.value});
      toast(`${food.name} added to ${meal.value}.`);
      await loadMeals();
    } catch (e) { showError(e); }
  };
  row.append(meal, qty, btn);
  card.append(top, meta, macros, serving, row);
  if (food.custom) {
    const del = el("button", "delete-food", "Delete custom food");
    del.onclick = () => deleteCustomFood(food);
    card.append(del);
  }
  return card;
}
function renderFoods() {
  const list = $("foodList");
  list.innerHTML = "";
  if (!foods.length) {
    list.append(el("div", "empty-note", favouritesOnly && !$("searchInput").value && $("categorySelect").value === "All"
      ? "No favourites yet. Tap the ☆ on a food to add it." : "No foods match your search."));
  }
  foods.forEach(food => list.append(buildFoodCard(food)));
}
function setFavouritesOnly(value) {
  favouritesOnly = value;
  $("showAll").classList.toggle("active", !value);
  $("showFav").classList.toggle("active", value);
  loadFoods().catch(showError);
}

async function loadFavourites() {
  const favs = await request("/favourites");
  $("favCount").textContent = `${favs.length} food${favs.length === 1 ? "" : "s"}`;
  $("favTabCount").textContent = favs.length;
  const list = $("favouriteList");
  list.innerHTML = "";
  if (!favs.length) list.append(el("div", "empty-note", "No favourites yet. Open the Planner and tap the ☆ on a food."));
  favs.forEach(food => list.append(buildFoodCard(food)));
}

async function loadMeals() {
  const data = await request("/meals");
  renderDashboard(data);
  renderMeals(data);
  await loadReport();
}

function renderDashboard(data) {
  const remaining = data.goal - data.calories;
  const percent = percentOf(data.calories, data.goal);
  $("calories").textContent = number(data.calories);
  $("goalValue").textContent = number(data.goal);
  $("goalOf").textContent = number(data.goal);
  $("goalConsumed").textContent = number(data.calories);
  $("goalPercent").textContent = Math.round(percent) + "%";
  $("goalStatus").textContent = data.status;
  $("goalStatus").classList.toggle("over", data.status === "Goal exceeded");
  $("remainingLabel").textContent = remaining >= 0 ? "Remaining" : "Over goal by";
  $("remainingValue").textContent = number(Math.abs(remaining));
  const remainingText = remaining >= 0 ? `${number(remaining)} kcal remaining` : `${number(Math.abs(remaining))} kcal over goal`;
  $("remaining").textContent = remainingText;
  $("progressBar").style.width = Math.min(100, percent) + "%";
  $("progressBar").classList.toggle("over", percent > 100);
  $("goalTrack").setAttribute("aria-valuenow", String(Math.min(100, Math.round(percent))));

  $("miniCalories").textContent = number(data.calories);
  $("miniGoal").textContent = number(data.goal);
  $("miniBar").style.width = Math.min(100, percent) + "%";
  $("miniBar").classList.toggle("over", percent > 100);
  $("miniRemaining").textContent = remainingText;
  $("fibre").textContent = number(data.fibre) + " g";

  renderNutrientBars(data);
  renderMealDistribution(data);
}

function renderNutrientBars(data) {
  const rows = [
    {key: "protein", label: "Protein"},
    {key: "carbs", label: "Carbohydrates"},
    {key: "fat", label: "Fat"},
    {key: "fibre", label: "Fibre"}
  ];
  const box = $("nutrientBars");
  box.innerHTML = "";
  rows.forEach(r => {
    const intake = data[r.key], target = data.targets[r.key];
    const percent = percentOf(intake, target);
    const item = el("div", "nutrient");
    const head = el("div", "nutrient-head");
    head.append(el("span", "", r.label), el("b", "", `${number(intake)} / ${number(target)} g`));
    const track = el("div", "progress-track thin");
    track.setAttribute("role", "progressbar");
    track.setAttribute("aria-label", r.label + " progress");
    track.setAttribute("aria-valuemin", "0"); track.setAttribute("aria-valuemax", "100");
    track.setAttribute("aria-valuenow", String(Math.min(100, Math.round(percent))));
    const fill = el("div", "progress-fill" + (percent > 100 ? " over" : ""));
    fill.style.width = Math.min(100, percent) + "%";
    track.append(fill);
    const note = el("small", "muted", percent > 100 ? `${Math.round(percent)}% of target (above target)` : `${Math.round(percent)}% of target`);
    item.append(head, track, note);
    box.append(item);
  });
}

function renderMealDistribution(data) {
  const colours = ["var(--m1)", "var(--m2)", "var(--m3)", "var(--m4)"];
  const total = data.calories;
  let start = 0;
  const stops = [];
  MEALS.forEach((name, i) => {
    const share = data.mealPercent[name] || 0;
    if (share > 0) { stops.push(`${colours[i]} ${start}% ${start + share}%`); start += share; }
  });
  $("mealDonut").style.background = total > 0 ? `conic-gradient(${stops.join(",")})` : "var(--track)";
  $("donutTotal").textContent = number(total);

  const box = $("mealBars");
  box.innerHTML = "";
  MEALS.forEach((name, i) => {
    const meal = data.meals[name];
    const share = data.mealPercent[name] || 0;
    const row = el("div", "meal-bar");
    const head = el("div", "meal-bar-head");
    const label = el("span", "legend-label");
    const dot = el("i", "dot"); dot.style.background = colours[i];
    label.append(dot, document.createTextNode(name));
    head.append(label, el("b", "", `${number(meal.calories)} kcal · ${Math.round(share)}%`));
    const track = el("div", "progress-track thin");
    const fill = el("div", "progress-fill"); fill.style.width = share + "%"; fill.style.background = colours[i];
    track.append(fill);
    row.append(head, track);
    box.append(row);
  });
  if (!(total > 0)) box.append(el("p", "muted", "No meals logged yet. Add foods in the Planner."));
}

async function changeServings(mealName, foodId, newServings) {
  try {
    await post("/servings", {meal: mealName, id: foodId, servings: newServings});
    await loadMeals();
  } catch (e) {
    showError(e);
    await loadMeals();
  }
}
function renderMeals(data) {
  const container = $("mealSections");
  container.innerHTML = "";
  Object.keys(data.meals).forEach(name => {
    const meal = data.meals[name];
    const block = el("div", "meal-block");
    const title = el("div", "meal-title");
    title.append(el("span", "", name), el("small", "", number(meal.calories) + " kcal"));
    block.append(title);

    meal.items.forEach(entry => {
      const line = el("div", "meal-entry");
      const info = el("div", "entry-info");
      info.append(el("strong", "", entry.food.name),
        el("small", "", `${number(entry.calories)} kcal · P ${number(entry.protein)} g · C ${number(entry.carbs)} g · F ${number(entry.fat)} g · Fibre ${number(entry.fibre)} g`));

      const stepper = el("div", "stepper");
      const minus = el("button", "", "−"); minus.type = "button";
      minus.title = "Decrease servings"; minus.setAttribute("aria-label", "Decrease servings of " + entry.food.name);
      const input = el("input"); input.type = "number"; input.step = "0.25"; input.min = "0.1"; input.max = "20";
      input.value = servingText(entry.servings);
      input.setAttribute("aria-label", "Servings of " + entry.food.name);
      const plus = el("button", "", "+"); plus.type = "button";
      plus.title = "Increase servings"; plus.setAttribute("aria-label", "Increase servings of " + entry.food.name);
      minus.onclick = () => changeServings(name, entry.food.id, Number((entry.servings - SERVING_STEP).toFixed(2)));
      plus.onclick = () => changeServings(name, entry.food.id, Number((entry.servings + SERVING_STEP).toFixed(2)));
      input.onchange = () => changeServings(name, entry.food.id, input.value.trim());
      input.onkeydown = ev => { if (ev.key === "Enter") input.blur(); };
      stepper.append(minus, input, plus);

      const remove = el("button", "remove-btn", "Remove"); remove.type = "button";
      remove.onclick = async () => {
        try { await post("/remove", {meal: name, id: entry.food.id}); await loadMeals(); } catch (e) { showError(e); }
      };
      line.append(info, stepper, remove);
      block.append(line);
    });
    if (!meal.items.length) block.append(el("div", "meal-entry muted", "No foods added yet."));

    const clear = el("button", "button button-light clear-btn", "Clear meal");
    clear.onclick = async () => {
      try { await post("/clear", {meal: name}); toast(name + " cleared."); await loadMeals(); } catch (e) { showError(e); }
    };
    block.append(clear);
    container.append(block);
  });
}

async function loadReport() {
  renderReport(await request("/report"));
}
function renderReport(r) {
  const sheet = $("reportSheet");
  sheet.innerHTML = "";

  const head = el("header", "report-head");
  const titles = el("div");
  titles.append(el("p", "eyebrow", "NUTRITRACK"), el("h1", "", "Daily Nutrition Report"));
  const when = el("div", "report-date");
  when.append(el("strong", "", r.date), el("small", "", "Generated from today's meal plan"));
  head.append(titles, when);
  sheet.append(head);

  const goalBox = el("div", "report-goal" + (r.status === "Goal exceeded" ? " over" : ""));
  goalBox.append(el("span", "pill", r.status), el("strong", "", `${number(r.calories)} of ${number(r.goal)} kcal`), el("span", "muted", r.statusDetail));
  sheet.append(goalBox);

  sheet.append(el("h3", "", "Daily totals"));
  const totals = el("div", "report-totals");
  [["Calories", number(r.calories) + " kcal"], ["Protein", number(r.protein) + " g"], ["Carbohydrates", number(r.carbs) + " g"],
   ["Fats", number(r.fat) + " g"], ["Fibre", number(r.fibre) + " g"]].forEach(pair => {
    const box = el("div", "report-total");
    box.append(el("small", "", pair[0]), el("strong", "", pair[1]));
    totals.append(box);
  });
  sheet.append(totals);

  sheet.append(el("h3", "", "Highlights"));
  const hl = el("div", "report-highlights");
  const most = el("div", "highlight");
  most.append(el("small", "", "Most consumed food"),
    el("strong", "", r.mostConsumed ? r.mostConsumed.name : "None yet"),
    el("span", "muted", r.mostConsumed ? `${servingText(r.mostConsumed.servings)} serving(s) across all meals` : "Add foods to see this"));
  const best = el("div", "highlight");
  best.append(el("small", "", "Highest-protein meal"),
    el("strong", "", r.highestProteinMeal ? r.highestProteinMeal.name : "None yet"),
    el("span", "muted", r.highestProteinMeal ? `${number(r.highestProteinMeal.protein)} g protein` : "Add foods to see this"));
  hl.append(most, best);
  sheet.append(hl);

  sheet.append(el("h3", "", "Meal-by-meal summary"));
  const table = el("table", "report-table");
  const headRow = el("tr");
  ["Meal", "Items", "Calories", "Protein", "Carbs", "Fat", "Fibre"].forEach(t => headRow.append(el("th", "", t)));
  table.append(headRow);
  MEALS.forEach(name => {
    const m = r.meals[name];
    const row = el("tr");
    [name, String(m.items.length), number(m.calories) + " kcal", number(m.protein) + " g", number(m.carbs) + " g",
     number(m.fat) + " g", number(m.fibre) + " g"].forEach((t, i) => row.append(el(i === 0 ? "th" : "td", "", t)));
    table.append(row);
  });
  const totalRow = el("tr", "total-row");
  const itemCount = MEALS.reduce((sum, n) => sum + r.meals[n].items.length, 0);
  ["Total", String(itemCount), number(r.calories) + " kcal", number(r.protein) + " g", number(r.carbs) + " g",
   number(r.fat) + " g", number(r.fibre) + " g"].forEach((t, i) => totalRow.append(el(i === 0 ? "th" : "td", "", t)));
  table.append(totalRow);
  const tableWrap = el("div", "table-wrap"); tableWrap.append(table);
  sheet.append(tableWrap);

  const detail = el("div", "report-meals");
  MEALS.forEach(name => {
    const m = r.meals[name];
    const box = el("div", "report-meal");
    box.append(el("h4", "", `${name} · ${number(m.calories)} kcal`));
    if (!m.items.length) box.append(el("p", "muted", "Nothing logged."));
    const ul = el("ul");
    m.items.forEach(item => ul.append(el("li", "", `${item.food.name} × ${servingText(item.servings)} (${number(item.calories)} kcal, ${number(item.protein)} g protein)`)));
    box.append(ul);
    detail.append(box);
  });
  sheet.append(detail);

  sheet.append(el("p", "tiny-note", "Nutrition values are approximate educational estimates, not medical advice. This report is built from in-memory data that resets when the server stops."));
}

function printReport() {
  showView("report");
  document.body.classList.add("print-report");
  window.print();
}
window.addEventListener("afterprint", () => document.body.classList.remove("print-report"));

async function loadRecommendations() {
  const items = await request("/recommendations");
  $("recommendations").innerHTML = "";
  items.forEach(f => {
    const row = el("div", "recommend-item");
    row.append(el("span", "", f.name), el("b", "", number(f.protein) + " g protein"));
    $("recommendations").append(row);
  });
}
function fillCompare() {
  ["compareA", "compareB"].forEach(id => {
    const select = $(id);
    const old = select.value;
    select.innerHTML = "";
    allFoods.forEach(f => { const o = el("option", "", f.name); o.value = f.id; select.append(o); });
    if (old) select.value = old;
  });
  if ($("compareA").value === $("compareB").value && allFoods.length > 1) $("compareB").selectedIndex = 1;
}
async function compareFoods() {
  try {
    if ($("compareA").value === $("compareB").value) throw new Error("Choose two different foods to compare.");
    const data = await request(`/compare?a=${$("compareA").value}&b=${$("compareB").value}`);
    const metrics = ["calories", "protein", "carbs", "fat", "fibre"];
    const labels = {calories: "Calories (kcal)", protein: "Protein (g)", carbs: "Carbohydrates (g)", fat: "Fat (g)", fibre: "Fibre (g)"};
    const table = el("table", "compare-table");
    const header = el("tr");
    ["Nutrient", data.first.name, data.second.name].forEach(value => header.append(el("th", "", value)));
    table.append(header);
    metrics.forEach(k => {
      const row = el("tr");
      [labels[k], number(data.first[k]), number(data.second[k])].forEach(value => row.append(el("td", "", value)));
      table.append(row);
    });
    $("compareResult").replaceChildren(table);
  } catch (e) { showError(e); }
}
async function loadHistory() {
  const history = await request("/history");
  $("historyList").innerHTML = "";
  if (!history.length) { $("historyList").textContent = "No saved days yet."; return; }
  history.forEach(h => $("historyList").append(el("div", "history-entry", h.date + " — " + h.summary)));
}

async function refreshEverything() {
  await loadFoods();
  await loadFavourites();
  await loadMeals();
  await loadRecommendations();
}
async function init() {
  try {
    await loadFoods(); await loadFavourites(); await loadMeals(); await loadRecommendations(); await loadHistory();
    $("serverStatus").textContent = "● Java server connected"; $("serverStatus").classList.add("ok");
  } catch (e) {
    $("serverStatus").textContent = "Java server unavailable — start Main.java first";
    toast("Start the Java server before using NutriTrack.", true);
  }
}
$("searchInput").addEventListener("input", () => { clearTimeout(window.searchTimer); window.searchTimer = setTimeout(() => loadFoods().catch(showError), 250); });
$("categorySelect").addEventListener("change", () => loadFoods().catch(showError));
$("sortSelect").addEventListener("change", () => loadFoods().catch(showError));
$("showAll").addEventListener("click", () => setFavouritesOnly(false));
$("showFav").addEventListener("click", () => setFavouritesOnly(true));
$("goalForm").addEventListener("submit", async e => {
  e.preventDefault();
  try { await post("/goal", {goal: $("goalInput").value}); toast("Calorie goal updated."); $("goalInput").value = ""; await loadMeals(); } catch (err) { showError(err); }
});
$("customForm").addEventListener("submit", async e => {
  e.preventDefault();
  const values = Object.fromEntries(new FormData(e.target).entries());
  try {
    await post("/custom", values);
    toast("Custom food added.");
    e.target.reset();
    await loadFoods();
    await loadRecommendations();
  } catch (err) { showError(err); }
});
$("compareButton").addEventListener("click", compareFoods);
$("printReport").addEventListener("click", printReport);
$("refreshReport").addEventListener("click", () => loadReport().then(() => toast("Report refreshed.")).catch(showError));
$("saveHistory").addEventListener("click", async () => {
  const d = new Date();
  const date = d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
  try { await post("/history", {date: date}); await loadHistory(); toast("Daily summary saved."); } catch (e) { showError(e); }
});
showView(location.hash.replace("#", "") || "dashboard");
init();
