// My Bookings: saved lesson bookings, board rentals and event registrations from Java, with the
// supported changes (cancel a lesson, return a board) and the notices the school has sent.
// There are no customer accounts, so it lists every saved reservation.

const activeList = document.querySelector("[data-active]");
const pastList = document.querySelector("[data-past]");
const noticeList = document.querySelector("[data-notices]");

const STAMP = {
  CONFIRMED: "Confirmed", CANCELLED: "Cancelled", COMPLETED: "Completed",
  RENTED: "Rented", RETURNED: "Returned", RETURNED_FOR_REPAIR: "In repair", REGISTERED: "Registered"
};

async function loadBookings() {
  try {
    const { lessons, rentals, registrations, notices } = await TidebreakerApi.get("bookings");
    const tickets = [
      ...lessons.map(lessonTicket),
      ...rentals.map(rentalTicket),
      ...registrations.map(registrationTicket)
    ];
    fill(activeList, tickets.filter(ticket => ticket.active).map(ticket => ticket.element),
      "No active reservations. Book a lesson, rent a board or register for an event.");
    fill(pastList, tickets.filter(ticket => !ticket.active).map(ticket => ticket.element),
      "No past reservations yet.");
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

function ticket({ id, kind, title, meta, status, details, action }) {
  const element = el("article", { class: "ticket" },
    el("div", { class: "ticket-main" },
      el("p", { class: "eyebrow" }, `Reservation / ${id} `, el("span", { text: kind })),
      el("h3", { text: title }),
      el("p", { class: "meta", text: meta }),
      el("button", { class: "button text-button", type: "button", "aria-label": `View details for ${id}`,
        onclick: event => openDialog({ label: `${kind} · ${STAMP[status]}`, title: `${id} · ${title}`,
          body: details.filter(Boolean).map(text => el("p", { text })) }, event.currentTarget) }, "View details")),
    el("div", { class: "ticket-stub" },
      el("p", { class: "status-stamp", text: STAMP[status] }),
      action || null));
  return element;
}

function lessonTicket(booking) {
  const active = booking.status === "CONFIRMED";
  return { active, element: ticket({
    id: booking.id, kind: "Lesson", title: booking.lesson, status: booking.status,
    meta: `${formatDateTime(booking.dateTime)} · ${booking.beach}`,
    details: [
      `${booking.customer} · ${titleCase(booking.level)} · Instructor ${booking.instructor}`,
      `Board ${booking.board}. Lesson kit total ${money(booking.kitTotal)}.`,
      `Confirmation by ${booking.channel === "APP" ? "app notification" : booking.channel.toLowerCase()}. Booked ${formatDateTime(booking.bookedAt)}.`,
      booking.statusNote
    ],
    action: active ? actionButton(`Cancel booking ${booking.id}`, "Cancel booking",
      `Cancel ${booking.lesson} on ${formatDateTime(booking.dateTime)}? The place and board are released.`,
      () => TidebreakerApi.post(`bookings/${booking.id}/cancel`)) : null
  }) };
}

function rentalTicket(rental) {
  const active = rental.status === "RENTED";
  return { active, element: ticket({
    id: rental.id, kind: "Rental", title: rental.model, status: rental.status,
    meta: `${rental.period} · Board ${rental.boardId}`,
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
    id: registration.id, kind: "Event", title: registration.event, status: "REGISTERED",
    meta: formatDay(registration.date),
    details: [`${registration.participant} · registered ${formatDateTime(registration.registeredAt)}`,
      "Registrations cannot be changed online. Contact the beach desk to withdraw."]
  }) };
}

function actionButton(label, text, question, request) {
  return el("button", { class: "button text-button", type: "button", "aria-label": label,
    onclick: event => confirmAction(text, question, request, event.currentTarget) }, text);
}

function confirmAction(text, question, request, trigger) {
  const feedback = el("div", { "aria-live": "polite" });
  const form = el("form", { class: "booking-form" }, el("button", { class: "button", type: "submit" }, text), feedback);
  form.addEventListener("submit", event => {
    event.preventDefault();
    submitWith(form, feedback, async () => {
      await request();
      form.replaceChildren(stateMessage("Done. Your reservations have been updated.", "success"));
      await loadBookings();
    });
  });
  openDialog({ label: "Manage reservation", title: text, body: [el("p", { text: question }), form] }, trigger);
}

function renderNotices(notices) {
  if (!notices.length) {
    noticeList.replaceChildren(el("p", { text: "No notices yet. Booking confirmations and weather alerts appear here." }));
    return;
  }
  noticeList.replaceChildren(el("ul", { class: "notice-list" }, ...notices.slice(0, 5).map(notice =>
    el("li", {},
      el("strong", { text: notice.subject }),
      el("span", { class: "meta", text: ` · ${notice.channel} to ${notice.customer}` }),
      el("details", {}, el("summary", { text: "Show message" }), el("pre", { text: notice.body }))))));
}

loadBookings();
