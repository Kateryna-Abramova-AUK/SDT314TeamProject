// Packages: compositions and prices come from the Java course composite (bundles of lessons and
// nested bundles); optional extras are priced by the Java decorators. Nothing is calculated here.

const packageList = document.querySelector("[data-packages]");
async function loadPackages() {
  try {
    const { packages, extras } = await TidebreakerApi.get("packages");
    if (!packages.length) {
      showState(packageList, "The beach desk hasn’t listed any camps or surf weekends yet.", "empty");
      return;
    }
    const extraNames = extras.map(extra => extra.name).join(" and ");
    packageList.replaceChildren(...packages.map(item => el("article", { class: "experience" },
      el("div", { class: "experience-art" }, el("img", { src: `assets/illustrations/${item.illustration}`, alt: "", width: "236", height: "182" })),
      el("div", { class: "experience-copy" },
        el("p", { class: "eyebrow", text: `${item.hours} hours of instruction` }),
        el("h2", { text: item.name }),
        el("p", { class: "meta", text: item.description }),
        el("div", { class: "experience-itinerary" },
          el("strong", { text: "On the itinerary" }),
          el("ol", {}, ...item.includes.map(activity => el("li", { text: activity })))),
        extraNames ? el("p", {}, el("strong", { text: "Add-ons" }), `${extraNames}.`) : null),
      el("div", { class: "experience-action" },
        el("p", { class: "club-badge seal", text: `Save ${item.discountPercent}%` }),
        el("p", { class: "experience-price" }, el("strong", { text: money(item.price) }),
          el("span", { text: "Bundle price" })),
        el("button", { class: "button", type: "button", "aria-label": `Buy package: ${item.name}`,
          onclick: event => openPackage(item, event.currentTarget) }, "Buy package")))));
  } catch (error) {
    showState(packageList, error.message, "error");
  }
}

function openPackage(item, trigger) {
  const sessions = el("select", { name: "privateSessions" },
    ...[0, 1, 2, 3, 4, 5].map(count => el("option", { value: count, text: count ? `${count} × 1-on-1 coaching` : "None" })));
  const video = el("input", { type: "checkbox", name: "videoAnalysis" });
  const name = el("input", { name: "name", autocomplete: "name", maxlength: "60", required: true });
  const priceLine = el("p", { class: "package-price", "aria-live": "polite" });
  const outline = el("ul", { class: "receipt" });
  const buy = el("button", { class: "button", type: "submit", disabled: true }, "Confirm purchase");
  const feedback = el("div");
  const options = el("fieldset", {},
    field("Private coaching", sessions),
    el("label", { class: "check-field" }, video, "Add video analysis of your surf session"),
    field("Name on the package", name));
  const form = el("form", { class: "booking-form" },
    options, priceLine, outline,
    buy, feedback);

  const selectedExtras = () => ({ privateSessions: sessions.value, videoAnalysis: video.checked });

  let ticket = 0;
  async function quote() {
    const current = ++ticket;
    buy.disabled = true;
    outline.replaceChildren();
    priceLine.textContent = "Updating your package quote…";
    try {
      const result = await TidebreakerApi.get(`packages/${item.id}/quote`, selectedExtras());
      if (current !== ticket) return;
      priceLine.textContent = `${money(result.price)} for ${result.hours} hours`;
      outline.replaceChildren(...result.outline.map(line => el("li", { text: line.trim() })));
      buy.disabled = false;
    } catch (error) {
      if (current === ticket) priceLine.replaceChildren(stateMessage(error.message, "error"));
    }
  }
  sessions.addEventListener("change", quote);
  video.addEventListener("change", quote);
  form.addEventListener("submit", event => {
    event.preventDefault();
    if (buy.disabled) return;
    const order = { name: name.value, ...selectedExtras() };
    options.disabled = true;
    submitWith(form, feedback, "Saving your package purchase…", async () => {
      const purchase = await TidebreakerApi.post(`packages/${item.id}/purchase`, order);
      if (!form.closest("dialog")?.open) return;
      const ticketLink = el("a", { class: "button secondary", href: "bookings.html" }, "View package ticket");
      openDialog({ label: "Purchase confirmed", title: `${purchase.id} · ${purchase.packageName}`, body: [
        el("p", { text: `${purchase.customer} · ${purchase.quote.hours} hours · ${money(purchase.quote.price)}` }),
        el("p", { text: "Your package ticket and extras are saved in My Bookings." }),
        ticketLink
      ] });
      ticketLink.focus();
    }).finally(() => { options.disabled = false; });
  });

  openDialog({ label: "Course package", title: item.name, body: [el("p", { text: item.description }), form] }, trigger);
  quote();
}

loadPackages();
