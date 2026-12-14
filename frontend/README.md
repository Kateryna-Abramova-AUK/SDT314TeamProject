# Tidebreaker Surf Collective

The pages get all their data from the Tidebreaker Java server, which also serves them. To run it locally, see
[Run the application](../README.md#run-the-application) in the root README.

Opened from disk or from another static server, the pages show a "server not reachable" message instead of data.

The frontend uses HTML, CSS, vanilla JavaScript and local SVGs. It has no installation step or build process. `js/api.js` sends every request; each page has its own script
(`home.js`, `lessons.js`, `rental.js`, `events.js`, `packages.js`, `bookings.js`) and `main.js` holds shared helpers.

## Pages and interactions

| Page | Layout | What it does |
| --- | --- | --- |
| [Home](index.html) | Engraved wave, beach calendar, surf report and illustrated service index | Upcoming events, surf conditions by beach and a control to publish a demo reading that triggers a weather review |
| [Lessons](lessons.html) | Illustrated school guide beside a ruled lesson list | Lesson catalogue, available places, level filters and online booking with weather warnings |
| [Rental](rental.html) | Vertical surfboard showroom with a dark rental panel | Board availability, rental period, off-peak pricing, insurance and gear, a Java-calculated total, and reservation |
| [Events](events.html) | Summer Open poster, beach calendar and results podium | Event details, registration and full competition standings |
| [Packages](packages.html) | Illustrated spreads for Beginner Camp and Surf & Yoga Weekend | Add private coaching or video analysis, see the calculated price and save a demo purchase |
| [My Bookings](bookings.html) | Perforated paper tickets with status stamps and ocean notices | Lessons, rentals, event registrations, package purchases, lesson cancellation, board returns and notices |

## Visual assets

- `assets/icons/` contains the wave emblem, club seal and reservation illustrations.
- `assets/fonts/` contains Fraunces (headings), Cabin (text) and Parisienne (handwritten notes), self-hosted under the SIL Open Font License.
- `assets/illustrations/` contains the engravings, six board models, service illustrations and competition art.
- `assets/textures/paper.svg` adds a subtle paper grain.

Earlier visual directions are recorded in the [design gallery](../design-preview/index.html). It is documentation only:
it does not use these assets and is not deployed.

## Data and limitations

Lessons, schedules, boards, prices, packages, events, results, conditions and reservations come from Java; the pages
never calculate a price or decide availability. Surf conditions are local demonstration readings, and notifications are
recorded on My Bookings instead of being sent. The hosted site can be protected by a shared demo password, but
there are no customer accounts or payments. Demo purchases save a package ticket without assigning lesson dates.
