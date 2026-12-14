// Shared page helpers: building elements, the details dialog, status messages and formatting.

function el(tag, props = {}, ...children) {
  const element = document.createElement(tag);
  for (const [key, value] of Object.entries(props)) {
    if (value === undefined || value === null || value === false) continue;
    if (key === "class") element.className = value;
    else if (key === "text") element.textContent = value;
    else if (key === "dataset") Object.assign(element.dataset, value);
    else if (key.startsWith("on")) element.addEventListener(key.slice(2), value);
    else element.setAttribute(key, value === true ? "" : value);
  }
  element.append(...children.flat().filter(child => child !== null && child !== undefined && child !== false));
  return element;
}

function stateMessage(text, kind = "info") {
  return el("p", { class: "state-message", dataset: { kind }, role: kind === "error" ? "alert" : "status", text });
}

function showState(container, text, kind) {
  container.replaceChildren(stateMessage(text, kind));
}

function money(amount) {
  return `$${Number(amount).toFixed(2)}`;
}

function formatDay(date) {
  return new Date(`${date}T00:00`).toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" });
}

function formatDateTime(dateTime) {
  const value = new Date(dateTime);
  return `${value.toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" })}, `
    + value.toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
}

function formatShort(dateTime) {
  const value = new Date(dateTime);
  return `${value.toLocaleDateString("en-GB", { day: "numeric", month: "short" })} `
    + value.toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
}

function titleCase(word) {
  return word.charAt(0) + word.slice(1).toLowerCase();
}

// --- Details dialog -----------------------------------------------------------------------------
const dialog = document.querySelector(".preview-dialog");
let dialogTrigger;

/** Opens the page's dialog. The body is filled by the caller and can be replaced while it is open. */
function openDialog({ label, title, body }, trigger) {
  if (trigger || !dialog.open) dialogTrigger = trigger;
  dialog.querySelector("[data-preview-label]").textContent = label;
  dialog.querySelector("#preview-title").textContent = title;
  const container = dialog.querySelector("[data-preview-body]");
  container.replaceChildren(...[].concat(body).filter(item => item != null));
  if (!dialog.open) dialog.showModal();
}

dialog?.addEventListener("close", () => {
  if (dialogTrigger?.isConnected) {
    dialogTrigger.focus();
    return;
  }
  const label = dialogTrigger?.getAttribute("aria-label");
  const replacement = label && document.querySelector(`button[aria-label="${CSS.escape(label)}"]`);
  (replacement || document.querySelector("[data-booking-filter][aria-pressed='true']"))?.focus();
});

/** Runs an action for a submitted form, disabling its button and showing errors from Java in place. */
async function submitWith(form, feedback, pendingText, action) {
  const button = form.querySelector("[type='submit']");
  button.disabled = true;
  feedback.replaceChildren(stateMessage(pendingText));
  try {
    await action();
  } catch (error) {
    feedback.replaceChildren(stateMessage(error.message, "error"));
  } finally {
    button.disabled = false;
  }
}

function field(label, input) {
  return el("label", { class: "form-field" }, el("span", { text: label }), input);
}

// --- My Bookings tabs (static markup) --------------------------------------------------------------
const bookingFilters = document.querySelectorAll("[data-booking-filter]");
for (const filter of bookingFilters) {
  filter.addEventListener("click", () => {
    for (const button of bookingFilters) {
      const selected = button === filter;
      button.setAttribute("aria-pressed", selected);
      document.getElementById(button.getAttribute("aria-controls")).hidden = !selected;
    }
  });
}
