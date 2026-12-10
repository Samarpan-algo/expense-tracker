if (!Api.isLoggedIn()) window.location.href = "index.html";

// Same order as the Category enum in the backend. One fixed colour per category.
const CATEGORIES = {
  FOOD: "#e8833a", TRAVEL: "#3a86e8", SHOPPING: "#a05ad8", BILLS: "#d8b23a",
  ENTERTAINMENT: "#e0507a", HEALTH: "#2fae7a", OTHER: "#8a94a6",
};

const $ = (id) => document.getElementById(id);
const money = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" });
const today = () => new Date().toLocaleDateString("en-CA"); // yyyy-MM-dd in local time

let chart = null;
let editingId = null; // null = the form adds; a number = the form edits that expense

// ---------- setup ----------
$("hello").textContent = `Hi, ${Api.username()}`;
$("month").value = today().slice(0, 7); // current month, yyyy-MM

document.querySelectorAll(".category-select").forEach((select) => {
  Object.keys(CATEGORIES).forEach((c) => select.add(new Option(label(c), c)));
});
resetForm();

$("logout").addEventListener("click", () => Api.logout());
$("month").addEventListener("change", loadAll);
$("filter").addEventListener("change", loadExpenses);
$("expense-form").addEventListener("submit", saveExpense);
$("cancel-edit").addEventListener("click", resetForm);
$("sms-form").addEventListener("submit", addFromSms);
$("budget-form").addEventListener("submit", saveBudget);

loadAll();

// ---------- loading ----------
function loadAll() {
  return Promise.all([loadSummary(), loadExpenses(), loadBudgets()]).catch(showError);
}

// budget-service learns about expense changes through Kafka, a moment AFTER the save.
// So after adding/editing/deleting an expense, reload the budgets card about 1 second later.
function refreshBudgetsSoon() {
  setTimeout(loadBudgets, 1000);
}

// budget-service may be down while the rest works. So a budgets error never throws:
// it is shown inside the Budgets card only, and never replaces the top message.
async function loadBudgets() {
  try {
    const budgets = await Api.get(`/api/budgets?month=${$("month").value}`);
    renderBudgets(budgets);
  } catch (err) {
    showBudgetsError("Budgets unavailable right now");
  }
}

function showBudgetsError(text) {
  $("budgets").replaceChildren();
  $("budgets-empty").classList.add("hidden");
  $("budgets-error").textContent = text;
  $("budgets-error").classList.remove("hidden");
}

async function loadSummary() {
  const summary = await Api.get(`/api/expenses/summary?month=${$("month").value}`);
  $("total").textContent = money.format(summary.total);
  drawChart(summary.byCategory);
}

async function loadExpenses() {
  const params = new URLSearchParams({ month: $("month").value });
  if ($("filter").value) params.set("category", $("filter").value);
  const expenses = await Api.get(`/api/expenses?${params}`);
  renderRows(expenses);
}

// ---------- rendering ----------
function drawChart(byCategory) {
  const names = Object.keys(byCategory);
  $("chart-empty").classList.toggle("hidden", names.length > 0);
  $("chart").classList.toggle("hidden", names.length === 0);

  const data = {
    labels: names.map(label),
    datasets: [{ data: names.map((n) => byCategory[n]), backgroundColor: names.map((n) => CATEGORIES[n]), borderWidth: 2 }],
  };
  if (chart) {
    chart.data = data;
    chart.update();
  } else {
    chart = new Chart($("chart"), {
      type: "pie",
      data,
      options: {
        plugins: {
          legend: { position: "bottom" },
          tooltip: { callbacks: { label: (ctx) => ` ${ctx.label}: ${money.format(ctx.parsed)}` } },
        },
      },
    });
  }
}

// One line per budget: "Food  ₹1,100.00 / ₹1,000.00", a progress bar, red when exceeded.
function renderBudgets(budgets) {
  const list = $("budgets");
  list.replaceChildren();
  $("budgets-error").classList.add("hidden");
  $("budgets-empty").classList.toggle("hidden", budgets.length > 0);

  for (const b of budgets) {
    const li = document.createElement("li");
    li.classList.toggle("exceeded", b.exceeded);

    const head = document.createElement("div");
    head.className = "budget-head";
    const text = document.createElement("span");
    text.textContent = `${label(b.category)}  ${money.format(b.spent)} / ${money.format(b.monthlyLimit)}`
      + (b.exceeded ? "  (over budget)" : "");
    head.append(text, button("Remove", () => deleteBudget(b.category)));

    const bar = document.createElement("div");
    bar.className = "budget-bar";
    const fill = document.createElement("div");
    fill.className = "budget-fill";
    fill.style.width = `${Math.min(100, (b.spent / b.monthlyLimit) * 100)}%`;
    bar.append(fill);

    li.append(head, bar);
    list.append(li);
  }
}

// Rows are built with textContent (never innerHTML), so text from an SMS cannot inject HTML.
function renderRows(expenses) {
  const tbody = $("rows");
  tbody.replaceChildren();
  $("rows-empty").classList.toggle("hidden", expenses.length > 0);

  for (const e of expenses) {
    const tr = document.createElement("tr");
    const cells = [e.expenseDate, e.merchant, null, money.format(e.amount)];
    cells.forEach((text, i) => {
      const td = document.createElement("td");
      if (i === 2) {
        const badge = document.createElement("span");
        badge.className = "badge";
        badge.style.setProperty("--c", CATEGORIES[e.category]);
        badge.textContent = label(e.category);
        td.append(badge);
        if (e.source === "SMS") td.append(" ", smsTag());
      } else {
        td.textContent = text;
      }
      if (i === 3) td.className = "num";
      tr.append(td);
    });

    const actions = document.createElement("td");
    actions.className = "actions";
    actions.append(button("Edit", () => startEdit(e)), button("Delete", () => deleteExpense(e)));
    tr.append(actions);
    tbody.append(tr);
  }
}

// ---------- actions ----------
async function saveBudget(event) {
  event.preventDefault();
  const form = $("budget-form");
  try {
    await Api.put(`/api/budgets/${form.category.value}`, { monthlyLimit: Number(form.monthlyLimit.value) });
    flash(`Budget set for ${label(form.category.value)}`);
    form.monthlyLimit.value = "";
    await loadBudgets();
  } catch (err) {
    showBudgetsError(`Could not save the budget: ${err.message}`);
  }
}

async function deleteBudget(category) {
  try {
    await Api.del(`/api/budgets/${category}`);
    flash(`Budget removed for ${label(category)}`);
    await loadBudgets();
  } catch (err) {
    showBudgetsError(`Could not remove the budget: ${err.message}`);
  }
}

async function saveExpense(event) {
  event.preventDefault();
  const form = new FormData($("expense-form"));
  const body = {
    amount: Number(form.get("amount")),
    merchant: form.get("merchant"),
    category: form.get("category"),
    expenseDate: form.get("expenseDate"),
    note: form.get("note") || null,
  };
  try {
    if (editingId) {
      await Api.put(`/api/expenses/${editingId}`, body);
      flash("Expense updated");
    } else {
      await Api.post("/api/expenses", body);
      flash("Expense added");
    }
    resetForm();
    await loadAll();
    refreshBudgetsSoon();
  } catch (err) {
    showError(err);
  }
}

async function deleteExpense(e) {
  if (!confirm(`Delete ${money.format(e.amount)} at ${e.merchant}?`)) return;
  try {
    await Api.del(`/api/expenses/${e.id}`);
    flash("Expense deleted");
    if (editingId === e.id) resetForm();
    await loadAll();
    refreshBudgetsSoon();
  } catch (err) {
    showError(err);
  }
}

async function addFromSms(event) {
  event.preventDefault();
  try {
    const e = await Api.post("/api/expenses/from-sms", { message: $("sms").value });
    $("sms").value = "";
    $("month").value = e.expenseDate.slice(0, 7); // jump to the month of the new expense
    flash(`Added ${money.format(e.amount)} at ${e.merchant} (${label(e.category)})`);
    await loadAll();
    refreshBudgetsSoon();
  } catch (err) {
    showError(err);
  }
}

function startEdit(e) {
  editingId = e.id;
  const form = $("expense-form");
  form.amount.value = e.amount;
  form.expenseDate.value = e.expenseDate;
  form.merchant.value = e.merchant;
  form.category.value = e.category;
  form.note.value = e.note || "";
  $("form-title").textContent = "Edit expense";
  $("save-btn").textContent = "Save changes";
  $("cancel-edit").classList.remove("hidden");
  form.scrollIntoView({ behavior: "smooth", block: "center" });
}

function resetForm() {
  editingId = null;
  const form = $("expense-form");
  form.reset();
  form.expenseDate.value = today();
  form.expenseDate.max = today(); // backend rejects future dates
  $("form-title").textContent = "Add expense";
  $("save-btn").textContent = "Add";
  $("cancel-edit").classList.add("hidden");
}

// ---------- small helpers ----------
function label(category) {
  return category.charAt(0) + category.slice(1).toLowerCase();
}

function button(text, onClick) {
  const b = document.createElement("button");
  b.className = "btn small ghost";
  b.textContent = text;
  b.addEventListener("click", onClick);
  return b;
}

function smsTag() {
  const s = document.createElement("span");
  s.className = "tag";
  s.textContent = "SMS";
  return s;
}

let flashTimer;
function flash(text, isError = false) {
  const el = $("flash");
  el.textContent = text;
  el.classList.toggle("error", isError);
  clearTimeout(flashTimer);
  flashTimer = setTimeout(() => (el.textContent = ""), 4000);
}

function showError(err) {
  flash(err.message, true);
}
