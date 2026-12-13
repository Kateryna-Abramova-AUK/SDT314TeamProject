# Tidebreaker Surf Collective

The pages get all their data from the Tidebreaker Java server, which also serves them. To run it locally, see
[Run the application](../README.md#run-the-application) in the root README.

Opened from disk or from another static server, the pages show a "server not reachable" message instead of data.

The frontend uses HTML, CSS, vanilla JavaScript and local SVGs. It has no installation step or build process. `js/api.js` sends every request; each page has its own script
(`home.js`, `lessons.js`, `rental.js`, `events.js`, `packages.js`, `bookings.js`) and `main.js` holds shared helpers.

## Pages and interactions

| Page | Layout | What it does |
| --- | --- | --- |
| [Home](index.html) | Coastal journal with an illustrated chart, service index and condition strip | Local surf report per beach, next event, and a control to publish a local weather reading (Java then reviews and cancels unsafe lessons) |
| [Lessons](lessons.html) | Illustrated school guide beside a ruled lesson list | Lesson catalogue and schedule with remaining places, level filters, and lesson booking |
| [Rental](rental.html) | Vertical surfboard showroom with a dark rental panel | Board availability, rental period, off-peak pricing, insurance and gear, a Java-calculated total, and reservation |
| [Events](events.html) | Summer Open poster, event notices and results panel | Event details, registration and competition standings |
| [Packages](packages.html) | Illustrated spreads for Beginner Camp and Surf & Yoga Weekend | Package composition and price, priced again with private coaching and video analysis |
| [My Bookings](bookings.html) | Perforated paper tickets with status stamps and ocean notices | Active and past lessons, rentals and registrations, cancellation, board returns, and the notices sent |

## Visual assets

- `assets/icons/` contains the wave emblem, reusable compass rose and reservation stamp frame.
- `assets/illustrations/` contains the coastal map, engraved waves, three board models, competition poster waves and two experience illustrations.
- `assets/textures/paper.svg` adds a subtle paper grain.

## Data and limitations

Lessons, schedules, boards, prices, packages, events, results, conditions and reservations come from Java; the pages
never calculate a price or decide availability. Surf conditions are local demonstration readings, and notifications are
recorded on My Bookings instead of being sent. Access to the hosted site is protected by a shared demo password, but
there are no customer accounts and no payment, and packages are priced but not booked online.
