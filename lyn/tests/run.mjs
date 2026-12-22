// Tests for the Lyn-compiled Lyndex core modules.
import {
  accountFromJson,
  postFromJson,
  timelinePageFromJson,
  conversationFromJson,
  messageFromJson,
} from "../../preview/lyn-dist/models.mjs";
import {
  normalizeHandle,
  extractMentions,
  extractHashtags,
  actorUrl,
  activityPubNoteToPost,
} from "../../preview/lyn-dist/activitypub.mjs";
import {
  buildUrl,
  buildHeaders,
  parseLinkHeader,
  classifyStatus,
  isRetryable,
  buildTimelineRequest,
} from "../../preview/lyn-dist/api_client.mjs";
import { cacheKey, createTimelineCache } from "../../preview/lyn-dist/cache.mjs";
import {
  conversationTitle,
  messagePreview,
  sortConversations,
  filterFolder,
  unreadTotal,
  mergeMessage,
} from "../../preview/lyn-dist/direct_messages.mjs";

let passed = 0;
let failed = 0;

function eq(actual, expected, label) {
  const a = JSON.stringify(actual);
  const b = JSON.stringify(expected);
  if (a === b) {
    passed += 1;
    console.log(`  ok   ${label}`);
  } else {
    failed += 1;
    console.error(`  FAIL ${label}\n       expected ${b}\n       actual   ${a}`);
  }
}

function truthy(value, label) {
  eq(Boolean(value), true, label);
}

console.log("models");
const rawPost = {
  id: "42",
  created_at: "2026-12-22T10:00:00Z",
  content: "<p>Hello <strong>Fediverse</strong><br>second line</p>",
  account: {
    id: "7",
    username: "nova",
    display_name: "Nova",
    avatar: "https://example.test/a.png",
    note: "<p>Artist &amp; photographer</p>",
    followers_count: 1234,
    following_count: 12,
    bot: false,
  },
  media_attachments: [
    { id: "m1", type: "image", url: "https://example.test/p.jpg", description: "A photo" },
  ],
  favourites_count: 9,
  reblogs_count: 2,
  replies_count: 1,
  sensitive: false,
  url: "https://example.test/p/42",
  visibility: "public",
  application: { name: "Lyndex" },
};
const post = postFromJson(rawPost);
eq(post.id, "42", "post id");
eq(post.content, "Hello Fediverse\nsecond line", "html stripped from content");
eq(post.account.displayName, "Nova", "account display name");
eq(post.account.note, "Artist & photographer", "html entities decoded");
eq(post.media.length, 1, "media count");
eq(post.media[0].description, "A photo", "media description");
eq(post.application, "Lyndex", "application name");
eq(accountFromJson({}).username, "", "missing account is safe");
const page = timelinePageFromJson([rawPost]);
eq(page.posts.length, 1, "timeline page maps posts");
const conversation = conversationFromJson({
  id: "c1",
  unread: true,
  accounts: [rawPost.account],
  last_status: { content: "<p>See you soon</p>", created_at: "2026-12-22T11:00:00Z" },
});
eq(conversation.lastMessage, "See you soon", "conversation last message");
eq(conversation.unread, true, "conversation unread");
const message = messageFromJson({ id: "msg1", content: "<p>Hi!</p>", account: { id: "7" } });
eq(message.content, "Hi!", "message content");
eq(message.accountId, "7", "message account");

console.log("activitypub");
eq(normalizeHandle("  @Nova@Example.Test "), "nova@example.test", "normalize handle");
eq(extractMentions("hey @alice and @bob@server.test, cc @alice"), ["alice", "bob@server.test"], "mentions unique");
eq(extractHashtags("shot on #film and #Film #photo"), ["film", "photo"], "hashtags unique");
eq(actorUrl("https://example.test/", "@nova"), "https://example.test/users/nova", "actor url");
const note = activityPubNoteToPost({
  type: "Note",
  id: "https://example.test/notes/1",
  published: "2026-12-22T09:00:00Z",
  content: "<p>A <em>note</em></p>",
  attributedTo: "https://example.test/users/nova",
  attachment: [{ url: "https://example.test/n.jpg" }],
  summary: "alt",
  sensitive: true,
});
eq(note.content, "A note", "activitypub content");
eq(note.account.username, "nova", "activitypub actor");
eq(note.media.length, 1, "activitypub attachment");
eq(note.sensitive, true, "activitypub sensitive");

console.log("api_client");
eq(
  buildUrl("https://example.test/", "/api/v1/timelines/home", { limit: 20, max_id: "x y" }),
  "https://example.test/api/v1/timelines/home?limit=20&max_id=x%20y",
  "build url with encoded params"
);
eq(buildHeaders("tok", "application/json").Authorization, "Bearer tok", "auth header");
eq(buildHeaders("", "").Authorization, undefined, "no auth header without token");
const links = parseLinkHeader('<https://example.test/next>; rel="next", <https://example.test/prev>; rel="prev"');
eq(links.next, "https://example.test/next", "parse next link");
eq(links.prev, "https://example.test/prev", "parse prev link");
eq(classifyStatus(200), "ok", "status 200");
eq(classifyStatus(401), "auth", "status 401");
eq(classifyStatus(429), "rate-limit", "status 429");
eq(classifyStatus(503), "server", "status 503");
eq(isRetryable(429), true, "retryable 429");
eq(isRetryable(404), false, "not retryable 404");
eq(
  buildTimelineRequest("https://example.test", "local", "tok", 10).url,
  "https://example.test/api/v1/timelines/public?local=true&limit=10",
  "timeline request url"
);

console.log("cache");
eq(cacheKey("home", { limit: 20 }), cacheKey("home", { limit: 20 }), "cache key deterministic");
truthy(cacheKey("home", { limit: 20 }) !== cacheKey("home", { limit: 21 }), "cache key differs");
const cache = createTimelineCache(2);
cache.put("a", [1]);
cache.put("b", [2]);
eq(cache.get("a"), [1], "cache get");
cache.put("c", [3]);
eq(cache.get("b"), null, "lru eviction");
eq(cache.size(), 2, "cache size limit");
cache.invalidate("a");
eq(cache.get("a"), null, "cache invalidate");
cache.clear();
eq(cache.size(), 0, "cache clear");

console.log("direct_messages");
const conversations = [
  { id: "1", unread: true, folder: "primary", updatedAt: "2026-12-22T10:00:00Z", accounts: [{ displayName: "Nova" }], lastMessage: "hi" },
  { id: "2", unread: false, folder: "requests", updatedAt: "2026-12-22T12:00:00Z", accounts: [{ username: "kai" }], lastMessage: "x".repeat(100) },
];
eq(conversationTitle(conversations[0]), "Nova", "conversation title");
eq(conversationTitle({ accounts: [{ username: "kai" }] }), "kai", "conversation fallback title");
truthy(messagePreview(conversations[1]).endsWith("..."), "preview truncates");
eq(sortConversations(conversations)[0].id, "2", "conversations sorted desc");
eq(filterFolder(conversations, "requests").length, 1, "filter folder");
eq(unreadTotal(conversations), 1, "unread total");
const merged = mergeMessage(conversations[0], { content: "new", createdAt: "2026-12-22T13:00:00Z" });
eq(merged.lastMessage, "new", "merge message content");
eq(merged.unread, false, "merge clears unread");

console.log(`\n${passed} passed, ${failed} failed`);
if (failed > 0) process.exit(1);
