// Packages: compositions and prices come from the Java course composite (bundles of lessons and
// nested bundles); optional extras are priced by the Java decorators. Nothing is calculated here.

const packageList = document.querySelector("[data-packages]");
let catalogue;

async function loadPackages() {
  try {
    catalogue = await TidebreakerApi.get("packages");
    if (!catalogue.packages.length) {
      showState(packageList, "No packages are offered at the moment.", "empty");
      return;
    }
    const extras = catalogue.extras.map(extra => extra.name).join(" and ");
    packageList.replaceChildren(...catalogue.packages.map((item, index) => el("article", { class: "experience" },
      el("div", { class: "experience-art" }, el("img", { src: `assets/illustrations/${item.illustration}`, alt: "", width: "236", height: "182" })),
      el("div", { class: "experience-copy" },
        el("p", { class: "eyebrow", text: `Experience ${String(index + 1).padStart(2, "0")}` }),
        el("h2", { text: item.name }),
        el("p", { class: "meta", text: item.description }),
        el("p", {}, el("strong", { text: "Included" }), `${item.includes.join(", ")}. ${item.hours} hours in total.`),
        el("p", {}, el("strong", { text: "Optional" }), `${extras}.`)),
      el("div", { class: "experience-action" },
        el("p", { class: "meta", text: `${money(item.price)} · ${item.discountPercent}% bundle saving` }),
        el("button", { class: "button", type: "button", "aria-label": `Explore ${item.name}`,
          onclick: event => openPackage(item, event.currentTarget) }, "Explore package")))));
  } catch (error) {
    showState(packageList, error.message, "error");
  }
}

function openPackage(item, trigger) {
  const sessions = el("select", { name: "privateSessions" },
    ...[0, 1, 2, 3, 4, 5].map(count => el("option", { value: count, text: count ? `${count} × 1-on-1 coaching` : "None" })));
  const video = el("input", { type: "checkbox", name: "videoAnalysis" });
  const priceLine = el("p", { class: "package-price", "aria-live": "polite" });
  const outline = el("ul", { class: "receipt" });
  const form = el("form", { class: "booking-form" },
    field("Private coaching", sessions),
    el("label", { class: "check-field" }, video, "Video analysis"),
    priceLine, outline,
    el("p", { class: "form-hint", text: "Prices are calculated by the school system. Online package reservations are not available yet: book a package at the beach desk." }));

  let ticket = 0;
  async function quote() {
    const current = ++ticket;
    priceLine.textContent = "Calculating…";
    try {
      const result = await TidebreakerApi.get(`packages/${item.id}/quote`,
        { privateSessions: sessions.value, videoAnalysis: video.checked });
      if (current !== ticket) return;
      priceLine.textContent = `${money(result.price)} for ${result.hours} hours`;
      outline.replaceChildren(...result.outline.map(line => el("li", { text: line.trim() })));
    } catch (error) {
      if (current === ticket) priceLine.replaceChildren(stateMessage(error.message, "error"));
    }
  }
  form.addEventListener("change", quote);
  form.addEventListener("submit", event => event.preventDefault());

  openDialog({ label: "Course package", title: item.name, body: [el("p", { text: item.description }), form] }, trigger);
  quote();
}

loadPackages();
