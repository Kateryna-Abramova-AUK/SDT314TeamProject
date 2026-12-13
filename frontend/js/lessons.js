// Lessons: the lesson catalogue and schedule from Java, level filters, and real lesson bookings.

const lessonList = document.querySelector("[data-lessons]");
const lessonCount = document.querySelector("[data-lesson-count]");
const lessonFilters = document.querySelectorAll("[data-lesson-filter]");
let lessons = [];
let activeLevel = "all";

async function loadLessons() {
  try {
    lessons = await TidebreakerApi.get("lessons");
    renderLessons();
  } catch (error) {
    lessonList.replaceChildren(el("li", {}, stateMessage(error.message, "error")));
  }
}

function renderLessons() {
  const visible = lessons.filter(lesson => activeLevel === "all" || lesson.level.toLowerCase() === activeLevel);
  if (!visible.length) {
    lessonList.replaceChildren(el("li", {}, stateMessage("No lessons are offered at this level.", "empty")));
  } else {
    lessonList.replaceChildren(...visible.map((lesson, index) => {
      const beaches = [...new Set(lesson.slots.map(slot => slot.beach))].join(", ");
      const times = lesson.slots.map(slot => `${formatShort(slot.dateTime)} (${places(slot.remaining)})`).join(" / ");
      return el("li", { class: "lesson-row", dataset: { lessonLevel: lesson.level.toLowerCase() } },
        el("span", { class: "item-index", "aria-hidden": "true", text: String(index + 1).padStart(2, "0") }),
        el("div", {},
          el("h2", { text: lesson.name }),
          el("p", { class: "meta", text: `${beaches} · ${titleCase(lesson.level)}` }),
          el("p", { class: "lesson-time", text: times || "No times scheduled" })),
        el("button", { class: "button", type: "button", "aria-label": `Book ${lesson.name}`,
          onclick: event => openLesson(lesson.id, event.currentTarget) }, "Book lesson"));
    }));
  }
  lessonCount.textContent = `${visible.length} ${visible.length === 1 ? "lesson" : "lessons"} shown.`;
}

function places(count) {
  return count === 0 ? "full" : `${count} ${count === 1 ? "place" : "places"} left`;
}

for (const filter of lessonFilters) {
  filter.addEventListener("click", () => {
    for (const button of lessonFilters) button.setAttribute("aria-pressed", button === filter);
    activeLevel = filter.dataset.lessonFilter;
    renderLessons();
  });
}

function openLesson(lessonId, trigger) {
  const lesson = lessons.find(entry => entry.id === lessonId);
  const bookable = lesson.slots.filter(slot => slot.remaining > 0 && slot.conditionsOk);
  const slotOptions = lesson.slots.map(slot => {
    const reason = slot.remaining === 0 ? "full" : !slot.conditionsOk ? "conditions currently unsafe" : places(slot.remaining);
    return el("label", { class: "check-field" },
      el("input", { type: "radio", name: "slotId", value: slot.id, required: true,
        disabled: slot.remaining === 0 || !slot.conditionsOk, checked: slot === bookable[0] }),
      `${formatDateTime(slot.dateTime)} · ${slot.beach} · ${slot.instructor} · ${reason}`);
  });

  const channel = el("select", { name: "channel" },
    el("option", { value: "EMAIL", text: "Email" }), el("option", { value: "SMS", text: "SMS" }),
    el("option", { value: "APP", text: "App notification" }));
  const email = el("input", { type: "email", name: "email", autocomplete: "email", maxlength: "120", required: true });
  const phone = el("input", { type: "tel", name: "phone", autocomplete: "tel", maxlength: "30" });
  channel.addEventListener("change", () => {
    email.required = channel.value === "EMAIL";
    phone.required = channel.value === "SMS";
  });
  const feedback = el("div", { "aria-live": "polite" });
  const form = el("form", { class: "booking-form" },
    el("fieldset", {}, el("legend", { text: "Choose a time" }), ...slotOptions),
    field("Your name", el("input", { name: "name", autocomplete: "name", maxlength: "60", required: true })),
    field("Send confirmation by", channel),
    field("Email", email),
    field("Phone", phone),
    el("p", { class: "form-hint", text: "A board, wetsuit and leash for your level are reserved with the lesson." }),
    el("p", { class: "form-hint", text: DEMO_DATA_NOTE }),
    el("button", { class: "button", type: "submit", disabled: !bookable.length }, "Book lesson"),
    feedback);

  form.addEventListener("submit", event => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(form));
    submitWith(form, feedback, async () => {
      const booking = await TidebreakerApi.post("bookings", data);
      openDialog({ label: "Booking confirmed", title: `${booking.id} · ${booking.lesson}`, body: [
        el("p", { text: `${formatDateTime(booking.dateTime)} · ${booking.beach} · Instructor ${booking.instructor}` }),
        el("p", { text: `Board ${booking.board}. Lesson kit total ${money(booking.kitTotal)}.` }),
        el("p", { text: "Your confirmation is in the notices on My Bookings (delivery is simulated)." }),
        el("a", { class: "button secondary", href: "bookings.html" }, "Go to My Bookings")
      ] });
      await loadLessons();
    });
  });

  openDialog({ label: titleCase(lesson.level), title: lesson.name, body: [
    el("p", { text: lesson.description }),
    bookable.length ? null : stateMessage("No time can be booked right now: every slot is full or the conditions are unsafe.", "empty"),
    form
  ] }, trigger);
}

loadLessons();
