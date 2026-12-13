// Events: the event catalogue, registrations and competition results, all from Java.

const eventList = document.querySelector("[data-events]");
const resultsButton = document.querySelector("[data-results]");
const resultsNote = document.querySelector("[data-results-note]");
let events = [];

const KIND = { COMPETITION: "Competition", COMMUNITY: "Community event" };

async function loadEvents() {
  try {
    events = (await TidebreakerApi.get("events")).sort((a, b) => a.date.localeCompare(b.date));
    renderEvents();
  } catch (error) {
    eventList.replaceChildren(el("li", {}, stateMessage(error.message, "error")));
    resultsNote.textContent = error.message;
  }
}

function renderEvents() {
  if (!events.length) {
    eventList.replaceChildren(el("li", {}, stateMessage("No events are scheduled.", "empty")));
  } else {
    eventList.replaceChildren(...events.map(event => el("li", { id: event.id, class: "event-row" },
      el("time", { datetime: event.date, text: formatDay(event.date) }),
      el("div", {}, el("h3", { text: event.name }), el("p", { class: "meta", text: `${KIND[event.kind]} · ${event.beach}` })),
      el("button", { class: "button secondary", type: "button", "aria-label": `View ${event.name} details`,
        onclick: click => openEvent(event.id, click.currentTarget) }, "Details"))));
    if (location.hash) document.getElementById(location.hash.slice(1))?.scrollIntoView();
  }

  const featured = events.find(event => event.kind === "COMPETITION");
  if (featured) {
    const [first, ...rest] = featured.name.split(" ");
    document.querySelector("[data-poster-title]").replaceChildren(first, ...(rest.length ? [el("br"), rest.join(" ")] : []));
    document.querySelector("[data-poster-date]").textContent = `${featured.beach} · ${formatDay(featured.date)}`;
  }
  const scored = events.find(event => event.hasResults);
  resultsNote.textContent = scored ? `${scored.name} heat standings` : "No competition has results yet.";
  resultsButton.hidden = !scored;
  resultsButton.onclick = scored ? () => openResults(scored, resultsButton) : null;
}

function openEvent(eventId, trigger) {
  const event = events.find(entry => entry.id === eventId);
  const facts = event.kind === "COMPETITION" ? [
    `${event.heats} heats · judges ${event.judges.join(", ")}`,
    `Prize pool ${money(event.prizePool)} · sponsors ${event.sponsors.join(", ")}`,
    `Permit ${event.permit} · ${event.volunteers} volunteers needed`
  ] : [];
  const feedback = el("div", { "aria-live": "polite" });
  const form = el("form", { class: "booking-form" },
    field("Your name", el("input", { name: "name", autocomplete: "name", maxlength: "60", required: true })),
    el("p", { class: "form-hint", text: DEMO_DATA_NOTE }),
    el("button", { class: "button", type: "submit" }, event.kind === "COMPETITION" ? "Register to compete" : "Sign up"),
    feedback);
  form.addEventListener("submit", submit => {
    submit.preventDefault();
    submitWith(form, feedback, async () => {
      const registration = await TidebreakerApi.post(`events/${event.id}/register`, Object.fromEntries(new FormData(form)));
      form.reset();
      feedback.replaceChildren(stateMessage(`${registration.participant} is registered (${registration.id}). It is listed on My Bookings.`, "success"));
      await loadEvents();
    });
  });
  openDialog({ label: KIND[event.kind], title: event.name, body: [
    el("p", { text: `${formatDay(event.date)} · ${event.beach}` }),
    el("p", { text: event.description }),
    ...facts.map(text => el("p", { class: "meta", text })),
    el("p", { text: `${event.registrations} registered so far.` }),
    form
  ] }, trigger);
}

async function openResults(event, trigger) {
  const body = openDialog({ label: "Competition results", title: event.name, body: stateMessage("Loading results…") }, trigger);
  try {
    const { standings } = await TidebreakerApi.get(`events/${event.id}/results`);
    const table = el("table", { "aria-label": `${event.name} standings` },
      el("thead", {}, el("tr", {}, ...["Rank", "Surfer", "Best score"].map(label => el("th", { scope: "col", text: label })))),
      el("tbody", {}, ...standings.map(row => el("tr", {},
        el("td", { text: row.rank }), el("td", { text: row.participant }), el("td", { text: row.score.toFixed(1) })))));
    body.replaceChildren(el("p", { text: "Each surfer's best judged ride counts." }), table);
  } catch (error) {
    body.replaceChildren(stateMessage(error.message, "error"));
  }
}

loadEvents();
