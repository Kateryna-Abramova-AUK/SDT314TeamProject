// Rental: board models and live availability from Java. Totals are quoted by the Java rental builder
// and pricing strategy; this page never calculates a price itself.

const rentalForm = document.querySelector("#rental-form");
const showroom = rentalForm.querySelector("[data-boards]");
const totalText = rentalForm.querySelector("[data-rental-total]");
const rentalFeedback = rentalForm.querySelector("[data-feedback]");
const reserveButton = rentalForm.querySelector("[type='submit']");
let models = [];
let quoteRequest = 0;

async function loadEquipment(keepSelection) {
  const selected = keepSelection ? rentalForm.querySelector("[name='modelId']:checked")?.value : undefined;
  try {
    const equipment = await TidebreakerApi.get("equipment");
    models = equipment.models;
    renderBoards(selected);
    renderOptions(equipment);
    await updateQuote();
  } catch (error) {
    showroom.querySelector(".state-message")?.remove();
    showroom.append(stateMessage(error.message, "error"));
    totalText.textContent = "Unavailable";
    reserveButton.disabled = true;
  }
}

function renderBoards(selected) {
  const firstFree = models.find(model => model.available > 0) || models[0];
  const checkedId = selected || firstFree?.id;
  const legend = showroom.querySelector("legend");
  showroom.replaceChildren(legend, ...models.map(model => el("label", { class: "board" },
    el("input", { type: "radio", name: "modelId", value: model.id, checked: model.id === checkedId }),
    el("img", { src: `assets/illustrations/${model.illustration}`, alt: "", width: "120", height: "315" }),
    el("strong", { text: model.name }),
    el("span", { class: "meta", text: `${titleCase(model.level)} · ${model.available} of ${model.boards} available` }),
    el("span", { class: "board-spec", text: spec(model) }),
    el("span", { class: "button secondary" },
      el("span", { class: "choose-board", text: model.available ? "Select board" : "Fully booked" }),
      el("span", { class: "selected-board", text: "Selected" })))));
}

function renderOptions({ rates, options }) {
  const period = rentalForm.querySelector("[name='tier']");
  const current = period.value;
  period.replaceChildren(...rates.map(rate => el("option", { value: rate.id, text: rate.label, selected: rate.id === current })));
  const pricing = rentalForm.querySelector("[name='pricing']");
  if (options.offPeak && pricing.options.length === 1) {
    pricing.append(el("option", { value: "offPeak", text: `Off-peak (${options.offPeakDiscountPercent}% off)` }));
  }
  rentalForm.querySelector("[data-insurance-option]").hidden = !options.insurance;
}

function spec(model) {
  return `${model.lengthFt.toFixed(1)} ft / ${model.volumeLitres} L / ${model.material}`;
}

function rentalRequest() {
  const data = new FormData(rentalForm);
  return {
    modelId: data.get("modelId"),
    tier: data.get("tier"),
    insurance: data.has("insurance"),
    wetsuitAndLeash: data.has("wetsuitAndLeash"),
    offPeak: data.get("pricing") === "offPeak"
  };
}

async function updateQuote() {
  const request = rentalRequest();
  const model = models.find(entry => entry.id === request.modelId);
  if (!model) return;
  rentalForm.querySelector("[data-rental-name]").textContent = model.name;
  rentalForm.querySelector("[data-rental-spec]").textContent = spec(model);
  reserveButton.disabled = model.available === 0;
  const ticket = ++quoteRequest;
  totalText.textContent = "Calculating…";
  try {
    const quote = await TidebreakerApi.get("rentals/quote", request);
    if (ticket === quoteRequest) {
      totalText.textContent = model.available ? money(quote.total) : `${money(quote.total)} · none free`;
    }
  } catch (error) {
    if (ticket === quoteRequest) totalText.textContent = error.message;
  }
}

rentalForm.addEventListener("change", event => {
  if (event.target.name !== "name") updateQuote();
});

rentalForm.addEventListener("submit", event => {
  event.preventDefault();
  const body = { ...rentalRequest(), name: rentalForm.querySelector("[name='name']").value };
  submitWith(rentalForm, rentalFeedback, async () => {
    const rental = await TidebreakerApi.post("rentals", body);
    rentalFeedback.replaceChildren();
    openDialog({ label: "Rental reserved", title: `${rental.id} · ${rental.model}`, body: [
      el("p", { text: `Board ${rental.boardId} for ${rental.period}. Total ${money(rental.total)}.` }),
      el("ul", { class: "receipt" }, ...rental.lines.map(line => el("li", { text: line.trim() }))),
      el("p", { text: "Return the board from My Bookings when you bring it back." }),
      el("a", { class: "button secondary", href: "bookings.html" }, "Go to My Bookings")
    ] }, reserveButton);
    await loadEquipment(true);
  }).then(updateQuote);           // re-applies "fully booked" after the button is re-enabled
});

loadEquipment(false);
