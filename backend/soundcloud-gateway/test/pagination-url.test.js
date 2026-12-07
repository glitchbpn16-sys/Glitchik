import assert from "node:assert/strict";
import test from "node:test";
import worker from "../src/index.js";

const env = {
  SC_CLIENT_ID: "glitchik-test-client",
  SC_CLIENT_SECRET: "not-a-real-secret",
  SC_REDIRECT_URI: "com.glitchik.app://soundcloud/callback"
};

function request(path) {
  return new Request("https://glitchik.test" + path, {
    headers: { authorization: "Bearer user-token" }
  });
}

for (const collection of ["likes/tracks", "playlists"]) {
  test(`rejects malformed ${collection} pagination URLs without contacting SoundCloud`, async () => {
    let upstreamRequests = 0;
    const originalFetch = globalThis.fetch;

    globalThis.fetch = async () => {
      upstreamRequests += 1;
      return Response.json({});
    };

    try {
      const badHref = encodeURIComponent("not a valid absolute URL");
      const response = await worker.fetch(
        request(`/api/soundcloud/me/${collection}?next_href=${badHref}`),
        env
      );

      assert.equal(response.status, 400);
      assert.equal(upstreamRequests, 0);
    } finally {
      globalThis.fetch = originalFetch;
    }
  });
}
