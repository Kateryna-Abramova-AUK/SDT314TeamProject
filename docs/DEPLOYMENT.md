# Deploying Tidebreaker on Railway

The whole application runs as **one Railway service**. One Java application JAR serves the `frontend/`
pages and the JSON API from the same address. The server keeps its JSON data on a persistent volume.

| Part | What it does |
| --- | --- |
| Railway's **Railpack** builder | Builds the app directly from GitHub. No Dockerfile is needed. |
| [`railpack.json`](../railpack.json) | Tells Railpack how to build this repository (see below). |
| [`.github/workflows/java-ci.yml`](../.github/workflows/java-ci.yml) | Builds and tests on every push to `main` and every pull request into `main`. It does not deploy. |
| Railway's GitHub integration | Deploys `main` automatically. |

**Why `railpack.json` is needed.** Railpack recognises a Java project only when `pom.xml` is at the
repository root. Ours is in `tidebreaker-app/`. Railpack's Java defaults would also skip the tests and
start the console demo. The file sets exactly four things:

- **Packages:** Java 17 and Maven 3.
- **Build:** `mvn -B -f tidebreaker-app/pom.xml package`. This runs every test, so a failing test stops
  the deploy.
- **Start** (run from the repository root, `/app`):

  ```
  exec java -cp tidebreaker-app/target/tidebreaker-app-1.0.0.jar com.tidebreaker.api.http.TidebreakerServer --data /data --frontend frontend
  ```

- **What the running app contains:** Java, the jar (with the seed catalogue inside), its Gson
  dependency in `tidebreaker-app/target/dependency/`, and the `frontend/` pages. Source code and documents
  are not part of the deployed app.

To build and run the app on your own computer, see [Run the application](../README.md#run-the-application).

Leave the **Custom Build Command** and **Custom Start Command** fields in Railway empty so that
`railpack.json` is used. Railway's `PORT` variable makes the server listen on all network interfaces at
that port.

| Environment variable | Set by | Purpose |
| --- | --- | --- |
| `TIDEBREAKER_DEMO_PASSWORD` | You, in Railway's **Variables** (optional) | Shared demo password for every page and API call. When it is not set, or is blank, the site is open to anyone with the address. |
| `PORT` | Railway | Port to listen on. Its presence switches the server from localhost-only to all network interfaces. |

| Railway setting | Value |
| --- | --- |
| Builder | Railpack (the default) |
| Root directory | `/` (the repository root, so both `tidebreaker-app/` and `frontend/` are available) |
| Build and start commands | Empty: they come from `railpack.json` |
| Volume mount path | `/data` |
| Replicas | 1 |
| Healthcheck path | `/health` |
| Restart policy | On failure |

## One-time setup

1. **Create the service.** In Railway, create a project, choose **Deploy from GitHub repo**, and select this
   repository. Under **Settings → Build**, check that the builder is **Railpack** and leave the
   root directory and the custom build and start commands empty.
2. **Set the deploy branch.** Under **Settings → Source**, keep the branch as `main` with automatic deploys
   on. If the option is available, turn on **Wait for CI**, so a commit is deployed only after the Java CI
   workflow has passed.
3. **Add a volume.** Mount a volume at `/data` (right-click the service → **Attach volume**). All bookings,
   rentals and registrations live there and survive restarts and redeploys.
4. **Set the variables (optional).** To protect the site, add `TIDEBREAKER_DEMO_PASSWORD` under **Variables**
   with the shared demo password. Without it the site is open to anyone with the address. Railway sets `PORT`
   itself.
5. **Configure health and restarts.** Under **Settings → Deploy**, set:
   - **Healthcheck path:** `/health`. It needs no password and returns no data.
   - **Replicas:** 1. The lock file allows only one server per data folder.
   - **Restart policy:** On failure. If a change cannot be saved, the server stops on purpose, and a restart
     brings back the last saved state.
6. **Open the site.** Under **Settings → Networking**, generate a public domain and open it. If a demo
   password is set, the browser asks for it; any user name works.
7. **Disable GitHub Pages.** The site is no longer published there. Open **Settings → Pages** in the GitHub
   repository and set **Source** to **None**, or unpublish the site, so that no broken copy of the
   pages stays online. This is a manual step: no workflow does it.

## Day-to-day

- **Deploying:** merge or push to `main`. CI runs the tests, and Railway builds the app (running the tests
  again) and replaces the running deployment. Expect a short pause in service during a redeploy, because the
  volume is attached to one deployment at a time.
- **Data on redeploy:** saved data is kept. Changes to `seed/catalog.json` do **not** reach an existing
  deployment, because the saved state keeps its own copy of the catalogue. They take effect only after a
  reset.
- **Reset to the seed catalogue:** this discards every booking, rental and registration. Set Railway's
  **Custom Start Command** once to the start command above with `--reset-data` added, deploy, then clear
  the field again. **Never leave `--reset-data` in place, and never add it to `railpack.json`:** it would
  erase the data on every deploy.
- **Size limit:** after 2,000 saved changes, new changes are refused with a message asking for a reset. The
  pages keep working.

## Checking a deployment

1. `https://<your-domain>/health` returns `{"status":"ok"}` without a password.
2. The home page shows the current locally simulated surf conditions (after asking for the password, if one is set).
3. Book a lesson, rent a board, register for an event, and check My Bookings.
4. Redeploy (or restart the service), then confirm the same records are there. Cancel the lesson booking
   and return the rental to check that both actions still work after restart.

## Demo access

Share the site address, and the demo password if one is set, with the people who should try it, such as
the course team. With a password, the browser asks once per session: enter any user name and the password.
To add, change or remove the password, update the variable in Railway; the service restarts with the new
value.

To try the password prompt locally, set the variable before starting the server, for example in Git Bash:
`TIDEBREAKER_DEMO_PASSWORD=try-me java -cp tidebreaker-app/target/tidebreaker-app-1.0.0.jar com.tidebreaker.api.http.TidebreakerServer`.

## Security notes

- Without `TIDEBREAKER_DEMO_PASSWORD`, anyone who finds the address can use the site. Set the password if
  the address may reach people outside the course team.
- The password is shared by everyone in the demo. There are no customer accounts: anyone who can open the site
  sees every saved reservation (names only, never email addresses or phone numbers) and can cancel or
  return any of them. The forms ask visitors to enter fictional data only.
- Keep the password only in Railway's variables. Never commit it.
- Runtime data is never served as a web page: the server only serves files from `frontend/`.

## Limitations of the demonstration

The hosted site is an academic demonstration. Weather is simulated, and notices are recorded on My Bookings
instead of being sent. There is no payment. Packages can be priced but not booked. A board returned as
damaged stays out of service. The server handles one request at a time. The full list is in the
[app README](../tidebreaker-app/README.md#limitations).
