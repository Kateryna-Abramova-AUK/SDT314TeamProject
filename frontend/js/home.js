// Home: local surf conditions, the next event, and the local weather control used to demonstrate
// the weather review (unsafe lessons are cancelled by Java and customers get a weather notice).

const conditionsBox = document.querySelector("[data-conditions]");
const upNext = document.querySelector("[data-up-next]");
const weatherDialog = document.querySelector("#weather-dialog");
const weatherForm = document.querySelector("#weather-form");
const weatherTrigger = document.querySelector("[data-weather-open]");

weatherTrigger.addEventListener("click", () => weatherDialog.showModal());
document.querySelector("[data-weather-close]").addEventListener("click", () => weatherDialog.close());
weatherDialog.addEventListener("close", () => weatherTrigger.focus());

async function loadConditions() {
  try {
    const { beaches } = await TidebreakerApi.get("conditions");
    const [main, ...others] = beaches;
    conditionsBox.replaceChildren(
      el("h2", { class: "eyebrow", text: `${main.name} · Local surf report` }),
      el("dl", { class: "conditions" },
        el("div", {}, el("dt", { text: "Wave height" }), el("dd", { text: `${main.waveHeightMeters} m` }),
          el("img", { class: "weather-wave", src: "assets/icons/wave-emblem.svg", alt: "", width: 30, height: 19 })),
        el("div", {}, el("dt", { text: "Wind speed" }), el("dd", { text: `${main.windKmh} km/h` }),
          el("span", { class: "weather-scale", "aria-hidden": "true", style: `--wind-fill: ${Math.min(main.windKmh / 60, 1) * 100}%` }))),
      el("p", { class: "conditions-note", text: safety(main) }),
      ...others.map(beach => el("p", { class: "conditions-note",
        text: `${beach.name}: ${beach.waveHeightMeters} m, ${beach.windKmh} km/h. ${safety(beach)}` })));
    const select = weatherForm.querySelector("[name='beachId']");
    if (!select.options.length) {
      select.append(...beaches.map(beach => el("option", { value: beach.id, text: beach.name })));
    }
  } catch (error) {
    showState(conditionsBox, error.message, "error");
  }
}

function safety(beach) {
  if (beach.safeForBeginners) return "Current conditions suit beginner and advanced surfers.";
  return beach.safeForAdvanced
    ? "Current conditions suit advanced surfers only."
    : "Current conditions are outside the limits for both levels.";
}

async function loadNextEvent() {
  try {
    const events = await TidebreakerApi.get("events");
    const upcoming = [...events].sort((a, b) => a.date.localeCompare(b.date)).slice(0, 3);
    if (!upcoming.length) {
      showState(upNext, "There are no dates on the beach calendar yet.", "empty");
      return;
    }
    upNext.replaceChildren(
      el("h2", { class: "eyebrow", text: "Coming up on the beach" }),
      el("ul", { class: "up-next-list" }, ...upcoming.map(event => el("li", {},
        el("time", { datetime: event.date, text: formatDay(event.date) }),
        el("a", { href: `events.html#${event.id}`, text: event.name }),
        el("span", { class: "up-next-place", text: event.beach })))));
  } catch (error) {
    showState(upNext, error.message, "error");
  }
}

weatherForm.addEventListener("submit", event => {
  event.preventDefault();
  const feedback = weatherForm.querySelector("[data-feedback]");
  const data = new FormData(weatherForm);
  submitWith(weatherForm, feedback, "Saving the reading and checking lessons…", async () => {
    const result = await TidebreakerApi.post("conditions", {
      beachId: data.get("beachId"), waveFeet: data.get("waveFeet"), windKnots: data.get("windKnots")
    });
    const cancelled = result.cancelledBookings;
    const outcome = cancelled.length
      ? `Cancelled ${cancelled.length === 1 ? "booking" : "bookings"} ${cancelled.join(", ")}. Weather notices are in My Bookings.`
      : "No lesson bookings needed to be cancelled.";
    showState(feedback, `Surf reading saved for ${result.conditions.name}. ${outcome}`, "success");
    await loadConditions();
  });
});

loadConditions();
loadNextEvent();
