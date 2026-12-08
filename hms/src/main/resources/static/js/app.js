document.querySelectorAll("[data-menu]").forEach(button => {
  button.addEventListener("click", () => document.querySelector(".sidebar")?.classList.toggle("open"));
});
document.querySelectorAll("[data-fill]").forEach(button => {
  button.addEventListener("click", () => {
    const user = document.querySelector("input[name=username]");
    const pass = document.querySelector("input[name=password]");
    if (user) user.value = button.dataset.fill;
    if (pass) pass.value = "Northstar#1";
  });
});
document.querySelectorAll("form[data-confirm]").forEach(form => {
  form.addEventListener("submit", event => {
    if (!confirm(form.dataset.confirm)) event.preventDefault();
  });
});
