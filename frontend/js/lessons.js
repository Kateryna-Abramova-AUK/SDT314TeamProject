// Lessons: the lesson catalogue and schedule from Java, level filters, and real lesson bookings.

const lessonList = document.querySelector("[data-lessons]");
const lessonCount = document.querySelector("[data-lesson-count]");
const lessonFilters = document.querySelectorAll("[data-lesson-filter]");
let lessons = [];
let activeLevel = "all";
const weatherWarning = "Weather warning: Current surf conditions are outside the limits for this lesson. The school may cancel the session after a conditions review.";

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
    lessonList.replaceChildren(el("li", {}, stateMessage("No lessons at this level. Try All levels to see the full schedule.", "empty")));
  } else {
    lessonList.replaceChildren(...visible.map(lesson => {
      const beaches = [...new Set(lesson.slots.map(slot => slot.beach))].join(", ");
      const times = lesson.slots.map(slot => `${formatShort(slot.dateTime)} (${places(slot.remaining)})`).join(" / ");
      return el("li", { class: "lesson-row" },
        el("span", { class: "item-index", "aria-hidden": "true", text: String(lessons.indexOf(lesson) + 1).padStart(2, "0") }),
        el("span", { class: "lesson-technique", dataset: { lesson: lesson.id }, "aria-hidden": "true" }),
        el("div", {},
          el("h2", { text: lesson.name }),
          el("p", { class: "meta" }, el("span", { class: "lesson-level", text: titleCase(lesson.level) }), ` · ${beaches}`),
          el("p", { class: "lesson-time", text: times || "The school hasn’t posted a time for this lesson yet." })),
        el("button", { class: "button secondary", type: "button", "aria-label": `See session times for ${lesson.name}`,
          onclick: event => openLesson(lesson.id, event.currentTarget) }, "See session times"));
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
  const bookable = lesson.slots.filter(slot => slot.remaining > 0);
  const initialSlot = bookable.find(slot => slot.conditionsOk) ?? bookable[0];
  const slotOptions = lesson.slots.map(slot => {
    const availability = places(slot.remaining);
    const warning = slot.remaining > 0 && !slot.conditionsOk ? " · weather warning" : "";
    return el("label", { class: "check-field" },
      el("input", { type: "radio", name: "slotId", value: slot.id, required: true,
        disabled: slot.remaining === 0, checked: slot === initialSlot }),
      `${formatDateTime(slot.dateTime)} · ${slot.beach} · ${slot.instructor} · ${availability}${warning}`);
  });
  const warning = el("div", { "aria-live": "polite", hidden: true });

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
    warning,
    field("Your name", el("input", { name: "name", autocomplete: "name", maxlength: "60", required: true })),
    field("Confirmation channel", channel),
    field("Email", email),
    field("Phone", phone),
    el("p", { class: "form-hint", text: "We’ll set aside a board, wetsuit and leash for your lesson." }),
    el("button", { class: "button", type: "submit", disabled: !bookable.length }, "Book lesson"),
    feedback);

  const updateWarning = slot => {
    warning.hidden = slot?.conditionsOk !== false;
    if (warning.hidden) warning.replaceChildren();
    else showState(warning, weatherWarning, "warning");
  };
  updateWarning(initialSlot);
  form.querySelector("fieldset").addEventListener("change", event => {
    updateWarning(bookable.find(slot => slot.id === event.target.value));
  });

  form.addEventListener("submit", event => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(form));
    submitWith(form, feedback, "Checking the session and setting aside your kit…", async () => {
      const booking = await TidebreakerApi.post("bookings", data);
      if (form.closest("dialog")?.open) {
        openDialog({ label: "Booking confirmed", title: `${booking.id} · ${booking.lesson}`, body: [
          el("p", { text: `${formatDateTime(booking.dateTime)} · ${booking.beach} · Instructor ${booking.instructor}` }),
          el("p", { text: `Board ${booking.board}. Lesson kit total ${money(booking.kitTotal)}.` }),
          booking.conditionsOk === false ? stateMessage(weatherWarning, "warning") : null,
          el("p", { text: "Find the confirmation under notices in My Bookings." }),
          el("a", { class: "button secondary", href: "bookings.html" }, "View booking ticket")
        ] });
      }
      await loadLessons();
    });
  });

  openDialog({ label: titleCase(lesson.level), title: lesson.name, body: [
    el("p", { text: lesson.description }),
    bookable.length ? null : stateMessage("There are no available places for this lesson.", "empty"),
    form
  ] }, trigger);
}

loadLessons();
