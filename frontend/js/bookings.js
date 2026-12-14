// My Bookings: saved lesson bookings, board rentals and event registrations from Java, with the
// supported changes (cancel a lesson, return a board) and the notices the school has sent.
// There are no customer accounts, so it lists every saved reservation.

const activeList = document.querySelector("[data-active]");
const pastList = document.querySelector("[data-past]");
const noticeList = document.querySelector("[data-notices]");

const STAMP = {
  CONFIRMED: "Confirmed", CANCELLED: "Cancelled", COMPLETED: "Completed",
  RENTED: "Rented", RETURNED: "Returned", RETURNED_FOR_REPAIR: "In repair", REGISTERED: "Registered",
  PURCHASED: "Purchased"
};
const TICKET_KIND = {
  lesson: "Surf lesson", rental: "Board hire", event: "Beach event", package: "Surf package"
};

async function loadBookings() {
  try {
    const { lessons, rentals, registrations, packagePurchases = [], notices } = await TidebreakerApi.get("bookings");
    const tickets = [
      ...lessons.map(lessonTicket),
      ...rentals.map(rentalTicket),
      ...registrations.map(registrationTicket),
      ...packagePurchases.map(packageTicket)
    ];
    fill(activeList, tickets.filter(ticket => ticket.active).map(ticket => ticket.element),
      "Your lessons, rentals, event tickets and packages will appear here.");
    fill(pastList, tickets.filter(ticket => !ticket.active).map(ticket => ticket.element),
      "Completed or cancelled lessons and returned boards appear here.");
    renderNotices(notices);
  } catch (error) {
    showState(activeList, error.message, "error");
    pastList.replaceChildren();
    noticeList.replaceChildren(el("p", { text: "Notices are unavailable." }));
  }
}

function fill(list, elements, emptyText) {
  if (elements.length) list.replaceChildren(...elements);
  else showState(list, emptyText, "empty");
}

function ticket({ id, kind, title, facts, total, status, details, action }) {
  const type = TICKET_KIND[kind];
  const element = el("article", { class: "ticket", dataset: { kind, status } },
    el("div", { class: "ticket-band", "aria-hidden": "true" },
      el("img", { src: `assets/icons/ticket-${kind}.svg`, alt: "", width: "48", height: "48" })),
    el("div", { class: "ticket-main" },
      el("div", { class: "ticket-heading" },
        el("p", { class: "eyebrow", text: type }),
        el("h3", { text: title })),
      el("dl", { class: "ticket-facts" }, ...facts.map(([label, value]) =>
        el("div", {}, el("dt", { text: label }), el("dd", { text: value })))),
      el("button", { class: "ticket-info", type: "button", "aria-label": `View details for ${id}`,
        title: "View details", "aria-haspopup": "dialog",
        onclick: event => openDialog({ label: `${type} · ${STAMP[status]}`, title: `${id} · ${title}`,
          body: details.filter(Boolean).map(text => el("p", { text })) }, event.currentTarget) },
      el("span", { "aria-hidden": "true", text: "i" })),
      el("div", { class: "ticket-summary" },
        el("dl", { class: "ticket-total" }, el("dt", { text: total[0] }), el("dd", { text: total[1] })),
        action ? el("div", { class: "ticket-actions" }, action) : null)),
    el("div", { class: "ticket-stub" },
      el("p", { class: "status-stamp", dataset: { status }, text: STAMP[status] }),
      el("p", { class: "ticket-serial eyebrow", "aria-label": `Reservation ${id}`, text: id })));
  return element;
}

function lessonTicket(booking) {
  const active = booking.status === "CONFIRMED";
  const channel = booking.channel === "APP" ? "App" : booking.channel === "EMAIL" ? "Email" : "SMS";
  return { active, element: ticket({
    id: booking.id, kind: "lesson", title: booking.lesson, status: booking.status,
    facts: [["Beach", booking.beach], ["Session", formatDateTime(booking.dateTime)], ["Channel", channel]],
    total: ["Lesson kit", money(booking.kitTotal)],
    details: [
      `${booking.customer} · ${titleCase(booking.level)} · Instructor ${booking.instructor}`,
      `Board ${booking.board}. Lesson kit total ${money(booking.kitTotal)}.`,
      `Confirmation by ${booking.channel === "APP" ? "app notification" : booking.channel.toLowerCase()}. Booked ${formatDateTime(booking.bookedAt)}.`,
      booking.statusNote
    ],
    action: active ? actionButton(`Cancel lesson ${booking.id}`, "Cancel lesson",
      `Cancel ${booking.lesson} on ${formatDateTime(booking.dateTime)}? The place and board are released.`,
      () => TidebreakerApi.post(`bookings/${booking.id}/cancel`)) : null
  }) };
}

function rentalTicket(rental) {
  const active = rental.status === "RENTED";
  return { active, element: ticket({
    id: rental.id, kind: "rental", title: rental.model, status: rental.status,
    facts: [["Period", rental.period], ["Board", rental.boardId], ["Pricing", rental.offPeak ? "Off-peak" : "Standard"]],
    total: ["Total", money(rental.total)],
    details: [
      `${rental.customer} · rented ${formatDateTime(rental.rentedAt)}`,
      ...rental.lines.map(line => line.trim()),
      rental.offPeak ? "Off-peak pricing applied." : null,
      rental.returnedAt ? `Returned ${formatDateTime(rental.returnedAt)}.` : null
    ],
    action: active ? actionButton(`Return board for ${rental.id}`, "Return board",
      `Return board ${rental.boardId}? It becomes available to other customers.`,
      () => TidebreakerApi.post(`rentals/${rental.id}/return`, { conditionOk: true })) : null
  }) };
}

function registrationTicket(registration) {
  return { active: true, element: ticket({
    id: registration.id, kind: "event", title: registration.event, status: "REGISTERED",
    facts: [["Event date", formatDay(registration.date)]],
    total: ["Entry", "Free"],
    details: [`${registration.participant} · registered ${formatDateTime(registration.registeredAt)}`,
      "To withdraw from the event, contact the beach desk."]
  }) };
}

function packageTicket(purchase) {
  return { active: true, element: ticket({
    id: purchase.id, kind: "package", title: purchase.packageName, status: "PURCHASED",
    facts: [["Duration", `${purchase.quote.hours} hours`], ["Purchased", formatDateTime(purchase.purchasedAt)]],
    total: ["Total", money(purchase.quote.price)],
    details: [
      `Name on the package: ${purchase.customer}`,
      ...purchase.quote.outline.map(line => line.trim())
    ]
  }) };
}

function actionButton(label, text, question, request) {
  return el("button", { class: "button secondary ticket-action", type: "button", "aria-label": label,
    onclick: event => confirmAction(text, question, request, event.currentTarget) }, text);
}

function confirmAction(text, question, request, trigger) {
  const feedback = el("div", { "aria-live": "polite" });
  const form = el("form", { class: "booking-form" },
    el("button", { class: "button secondary ticket-action", type: "submit" }, text), feedback);
  form.addEventListener("submit", event => {
    event.preventDefault();
    submitWith(form, feedback, "Updating your ticket…", async () => {
      await request();
      form.replaceChildren(stateMessage("Ticket updated. You’ll find it under Past reservations.", "success"));
      await loadBookings();
    });
  });
  openDialog({ label: "Manage reservation", title: text, body: [el("p", { text: question }), form] }, trigger);
}

function renderNotices(notices) {
  if (!notices.length) {
    noticeList.replaceChildren(el("p", { text: "Lesson confirmations and weather cancellations appear here." }));
    return;
  }
  noticeList.replaceChildren(el("ul", { class: "notice-list" }, ...notices.slice(0, 5).map(notice =>
    el("li", {},
      el("strong", { text: notice.subject }),
      el("span", { class: "meta", text: ` · ${notice.channel} to ${notice.customer}` }),
      el("p", { class: "notice-message", dataset: { channel: notice.channel }, text: notice.body })))));
}

loadBookings();
