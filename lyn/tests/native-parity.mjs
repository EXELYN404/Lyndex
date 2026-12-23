import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";
import path from "node:path";

import * as lyn from "../../preview/lyn-dist/index.mjs";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../..");
const cli = path.join(root, "build", "native", "lyndex_cli");

function native(command, input, args = []) {
  return execFileSync(cli, [command, ...args], {
    input,
    encoding: "utf8",
  }).trim();
}

function nativeJson(command, value, args = []) {
  return JSON.parse(native(command, JSON.stringify(value), args));
}

let passed = 0;
let failed = 0;

function check(name, fn) {
  try {
    fn();
    passed += 1;
    console.log(`ok   ${name}`);
  } catch (error) {
    failed += 1;
    console.log(`FAIL ${name}`);
    console.log(`     ${error.message}`);
  }
}

const timelineFixture = {
  data: [
    {
      id: "p1",
      created_at: "2026-12-22T10:00:00Z",
      content:
        '<p>Hello <b>world</b> &amp; <a href="#">#Film</a><br>line</p>',
      account: {
        id: "a1",
        username: "nova",
        display_name: "Nova Hart",
        avatar: "https://cdn.example/a.png",
        note: "<p>Analogue photographer &amp; printer</p>",
        followers_count: 12,
        following_count: 3,
        bot: false,
      },
      media_attachments: [
        {
          id: "m1",
          type: "image",
          url: "https://cdn.example/m.jpg",
          preview_url: "https://cdn.example/mp.jpg",
          description: "ridge",
          meta: { original: { width: 1200, height: 800 } },
        },
      ],
      favourites_count: 5,
      reblogs_count: 2,
      replies_count: 1,
      sensitive: true,
      spoiler_text: "alt",
      url: "https://x.example/p1",
      visibility: "public",
      application: { name: "Lyndex" },
    },
  ],
  next: "https://x.example/next",
};

check("timeline: wrapped page", () => {
  assert.deepEqual(
    nativeJson("parse-timeline", timelineFixture),
    lyn.timelinePageFromJson(timelineFixture),
  );
});

check("timeline: bare array", () => {
  const raw = timelineFixture.data;
  assert.deepEqual(nativeJson("parse-timeline", raw), lyn.timelinePageFromJson(raw));
});

check("timeline: empty/invalid input", () => {
  assert.deepEqual(JSON.parse(native("parse-timeline", "")), {
    posts: [],
    next: "",
  });
});

check("cache key: object params", () => {
  const params = { limit: 20, local: true, query: "golden hour" };
  assert.equal(
    native("cache-key", JSON.stringify(params), ["home"]),
    lyn.cacheKey("home", params),
  );
});

check("cache key: empty params", () => {
  assert.equal(native("cache-key", "{}", ["dm"]), lyn.cacheKey("dm", {}));
});

check("cache key: null params", () => {
  assert.equal(native("cache-key", "null", ["dm"]), lyn.cacheKey("dm", null));
});

check("conversation title: display name", () => {
  const conversation = { accounts: [{ displayName: "Nova Hart", username: "nova" }] };
  assert.equal(
    native("conversation-title", JSON.stringify(conversation)),
    lyn.conversationTitle(conversation),
  );
});

check("conversation title: username fallback", () => {
  const conversation = { accounts: [{ username: "nova" }] };
  assert.equal(
    native("conversation-title", JSON.stringify(conversation)),
    lyn.conversationTitle(conversation),
  );
});

check("conversation title: empty", () => {
  assert.equal(native("conversation-title", "{}"), lyn.conversationTitle({}));
});

for (const body of [
  "Hi @Nova@Example.com, @nova and @Nova@Example.com #Film #film #Zine",
  "no handles or tags here",
  "@@double @foo@ @bar-baz.example",
  "punct (@one), #Hash_1 #hash_1",
]) {
  check(`mentions: ${body.slice(0, 28)}`, () => {
    assert.deepEqual(
      JSON.parse(native("mentions", body)),
      lyn.extractMentions(body),
    );
  });
  check(`hashtags: ${body.slice(0, 28)}`, () => {
    assert.deepEqual(
      JSON.parse(native("hashtags", body)),
      lyn.extractHashtags(body),
    );
  });
}

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed ? 1 : 0);
