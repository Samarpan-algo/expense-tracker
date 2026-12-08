// Already logged in? Go straight to the dashboard.
if (Api.isLoggedIn()) window.location.href = "dashboard.html";

const loginForm = document.getElementById("login-form");
const signupForm = document.getElementById("signup-form");
const message = document.getElementById("message");

// Switch between the "Log in" and "Sign up" tabs
document.querySelectorAll(".tab").forEach((tab) => {
  tab.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("active", t === tab));
    loginForm.classList.toggle("hidden", tab.dataset.tab !== "login");
    signupForm.classList.toggle("hidden", tab.dataset.tab !== "signup");
    message.textContent = "";
  });
});

// Shared submit handler: send the form fields as JSON, then open the dashboard.
function handleSubmit(form, apiCall) {
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = form.querySelector("button");
    button.disabled = true;
    message.textContent = "";
    try {
      await apiCall(Object.fromEntries(new FormData(form)));
      window.location.href = "dashboard.html";
    } catch (err) {
      message.textContent = err.message;
    } finally {
      button.disabled = false;
    }
  });
}

handleSubmit(loginForm, Api.login);
handleSubmit(signupForm, Api.signup);
