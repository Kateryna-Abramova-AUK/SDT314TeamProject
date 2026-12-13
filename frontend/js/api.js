// Talks to the Tidebreaker Java server. Prices, availability and booking decisions all come from Java;
// this file only sends requests and returns the JSON answers.
// The Java server serves both the pages and the API, so requests go to the same origin.
const TidebreakerApi = (() => {
  async function request(path, options = {}) {
    let response;
    try {
      response = await fetch(`/api/${path}`, {
        ...options,
        headers: { Accept: "application/json", ...(options.body ? { "Content-Type": "application/json" } : {}) }
      });
    } catch {
      throw new Error("The Tidebreaker server is not reachable. Start the Java server and reload this page.");
    }
    let data = null;
    try {
      data = await response.json();
    } catch {
      // not a JSON answer: handled below
    }
    if (!response.ok || data === null) {
      if (data && data.error) throw new Error(data.error);
      throw new Error(response.status === 404
        ? "The Tidebreaker API was not found. Open the site through the Tidebreaker Java server."
        : `The server could not complete the request (HTTP ${response.status}).`);
    }
    return data;
  }

  return {
    get: (path, params) => request(params ? `${path}?${new URLSearchParams(params)}` : path),
    post: (path, body = {}) => request(path, { method: "POST", body: JSON.stringify(body) })
  };
})();
