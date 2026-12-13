// Home: local surf conditions, the next event, and the local weather control used to demonstrate
// the weather review (unsafe lessons are cancelled by Java and customers get a weather notice).

const conditionsBox = document.querySelector("[data-conditions]");
const upNext = document.querySelector("[data-up-next]");
const weatherForm = document.querySelector("#weather-form");

async function loadConditions() {
  try {
    const { beaches, source } = await TidebreakerApi.get("conditions");
    const [main, ...others] = beaches;
    conditionsBox.replaceChildren(
      el("h2", { class: "eyebrow", text: `${main.name} · Local surf report` }),
      el("dl", { class: "conditions" },
        el("div", {}, el("dt", { text: "Wave height" }), el("dd", { text: `${main.waveHeightMeters} m` })),
        el("div", {}, el("dt", { text: "Wind speed" }), el("dd", { text: `${main.windKmh} km/h` }))),
      el("p", { class: "conditions-note", text: safety(main) }),
      ...others.map(beach => el("p", { class: "conditions-note",
        text: `${beach.name}: ${beach.waveHeightMeters} m, ${beach.windKmh} km/h. ${safety(beach)}` })),
      el("p", { class: "conditions-note", text: source }));
    const select = weatherForm.querySelector("[name='beachId']");
    if (!select.options.length) {
      select.append(...beaches.map(beach => el("option", { value: beach.id, text: beach.name })));
    }
  } catch (error) {
    showState(conditionsBox, error.message, "error");
  }
}

function safety(beach) {
  if (beach.safeForBeginners) return "Safe for all lessons.";
  return beach.safeForAdvanced ? "Advanced surfers only." : "No lessons: conditions are unsafe.";
}

async function loadNextEvent() {
  try {
    const events = await TidebreakerApi.get("events");
    const next = [...events].sort((a, b) => a.date.localeCompare(b.date))[0];
    if (!next) {
      showState(upNext, "No events are scheduled.", "empty");
      return;
    }
    upNext.replaceChildren(
      el("h2", { class: "eyebrow", text: "Up next" }),
      el("a", { href: `events.html#${next.id}` }, `${next.name} `, el("span", { class: "arrow", "aria-hidden": "true", text: "↗" })),
      el("p", { text: `${formatDay(next.date)} · ${next.beach}` }));
  } catch (error) {
    showState(upNext, error.message, "error");
  }
}

weatherForm.addEventListener("submit", event => {
  event.preventDefault();
  const feedback = weatherForm.querySelector("[data-feedback]");
  const data = new FormData(weatherForm);
  submitWith(weatherForm, feedback, async () => {
    const result = await TidebreakerApi.post("conditions", {
      beachId: data.get("beachId"), waveFeet: data.get("waveFeet"), windKnots: data.get("windKnots")
    });
    const cancelled = result.cancelledBookings;
    feedback.replaceChildren(stateMessage(`${result.conditions.name} updated. ` + (cancelled.length
      ? `Weather review cancelled ${cancelled.join(", ")} and sent weather notices.`
      : "Weather review: every booked lesson can go ahead."), "success"));
    await loadConditions();
  });
});

loadConditions();
loadNextEvent();
