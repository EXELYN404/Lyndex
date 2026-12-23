import { LyndexCore as C } from "./lyn-bridge.js";

/* ------------------------------------------------------------------ icons */
const ICONS = {
  home: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  mail: '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="m4 7 8 6 8-6"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-6 8-6s8 2 8 6"/>',
  settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>',
  heart: '<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.6l-1-1a5.5 5.5 0 0 0-7.8 7.8l1 1L12 21l7.8-7.6 1-1a5.5 5.5 0 0 0 0-7.8z"/>',
  heartFilled: '<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.6l-1-1a5.5 5.5 0 0 0-7.8 7.8l1 1L12 21l7.8-7.6 1-1a5.5 5.5 0 0 0 0-7.8z" fill="currentColor" stroke="none"/>',
  comment: '<path d="M21 12a8 8 0 0 1-8 8H7l-4 3V12a8 8 0 0 1 8-8h2a8 8 0 0 1 8 8z"/>',
  share: '<path d="M4 12v7a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7"/><path d="M12 3v13M8 7l4-4 4 4"/>',
  bookmark: '<path d="M6 3h12a1 1 0 0 1 1 1v17l-7-4-7 4V4a1 1 0 0 1 1-1z"/>',
  bookmarkFilled: '<path d="M6 3h12a1 1 0 0 1 1 1v17l-7-4-7 4V4a1 1 0 0 1 1-1z" fill="currentColor" stroke="none"/>',
  more: '<circle cx="5" cy="12" r="1.7" fill="currentColor" stroke="none"/><circle cx="12" cy="12" r="1.7" fill="currentColor" stroke="none"/><circle cx="19" cy="12" r="1.7" fill="currentColor" stroke="none"/>',
  chevron: '<path d="m9 6 6 6-6 6"/>',
  back: '<path d="m15 6-6 6 6 6"/>',
  verified: '<path d="m12 2 2.2 2 3-.3.8 2.9 2.6 1.6-1.3 2.8 1.3 2.8-2.6 1.6-.8 2.9-3-.3L12 22l-2.2-2-3 .3-.8-2.9-2.6-1.6 1.3-2.8L3.4 10l2.6-1.6.8-2.9 3 .3z" fill="currentColor" stroke="none"/><path d="m8.6 12 2.2 2.2 4.6-4.5" stroke="var(--bg)" stroke-width="1.8" fill="none"/>',
  image: '<rect x="3" y="4" width="18" height="16" rx="3"/><circle cx="9" cy="10" r="2"/><path d="m4 18 5-5 4 4 3-3 4 4"/>',
  pin: '<path d="M12 21s7-6.2 7-11a7 7 0 1 0-14 0c0 4.8 7 11 7 11z"/><circle cx="12" cy="10" r="2.5"/>',
  lock: '<rect x="4" y="10" width="16" height="11" rx="3"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
  bell: '<path d="M18 8a6 6 0 1 0-12 0c0 7-3 8-3 8h18s-3-1-3-8"/><path d="M10 21a2 2 0 0 0 4 0"/>',
  code: '<path d="m8 6-6 6 6 6M16 6l6 6-6 6"/>',
  shield: '<path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z"/><path d="m9 12 2 2 4-4"/>',
  send: '<path d="m22 2-7 20-4-9-9-4z"/><path d="M22 2 11 13"/>',
  gamepad: '<path d="M7 7h10c3 0 5.1 2.4 4.6 5.4l-1 5c-.4 2-2.9 2.5-4.3.8l-1.8-2.2H9.5l-1.8 2.2c-1.4 1.7-3.9 1.2-4.3-.8l-1-5C1.9 9.4 4 7 7 7z" fill="currentColor"/><path d="M7.4 10v4M5.4 12h4" stroke="var(--gp-cut, var(--fill))" stroke-width="1.9" stroke-linecap="round"/><circle cx="17" cy="11" r="1.2" fill="var(--gp-cut, var(--fill))" stroke="none"/><circle cx="19.2" cy="13.2" r="1.2" fill="var(--gp-cut, var(--fill))" stroke="none"/>',
  camera: '<path d="M4 7h3l2-3h6l2 3h3a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V8a1 1 0 0 1 1-1z"/><circle cx="12" cy="13" r="4"/>',
  x: '<path d="M6 6l12 12M18 6 6 18"/>',
  moon: '<path d="M21 12.8A9 9 0 1 1 11.2 3 7 7 0 0 0 21 12.8z"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.5 1.5M17.5 17.5 19 19M19 5l-1.5 1.5M6.5 17.5 5 19"/>',
  palette: '<circle cx="12" cy="12" r="9"/><circle cx="8" cy="9" r="1.2" fill="currentColor" stroke="none"/><circle cx="12" cy="7" r="1.2" fill="currentColor" stroke="none"/><circle cx="16" cy="9" r="1.2" fill="currentColor" stroke="none"/><path d="M12 21c-1.5-2 .5-4 2.5-4H18a3 3 0 0 0 3-3"/>',
  type: '<path d="M4 6h16M9 6v14M15 6v14"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.5 3 2.5 15 0 18M12 3c-2.5 3-2.5 15 0 18"/>',
  check: '<path d="m5 12 5 5L20 7"/>',
  checkDouble: '<path d="M2 12.5 5.9 16.4 14.2 7"/><path d="M9 12.5 12.8 16.4 21 7"/>',
  clock: '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3.2 2"/>',
  error: '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V13M12 16.5v.1"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5M21 12H9"/>',
};

function icon(name) {
  return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONS[name] || ""}</svg>`;
}

/* ------------------------------------------------------------------- data */
const now = Date.now();
const ago = (minutes) => new Date(now - minutes * 60000).toISOString();

const ACCOUNTS = {
  nova: { id: "a1", username: "nova", avatar: "assets/avatars/nova.webp", display_name: "Nova Hart", note: "", followers_count: 4821, following_count: 312, bot: false },
  kai: { id: "a2", username: "kai", avatar: "assets/avatars/kai.webp", display_name: "Kai Moreno", note: "", followers_count: 2190, following_count: 180, bot: false },
  mira: { id: "a3", username: "mira", avatar: "assets/avatars/mira.webp", display_name: "Mira Sol", note: "", followers_count: 8904, following_count: 421, bot: false },
  theo: { id: "a4", username: "theo", avatar: "assets/avatars/theo.webp", display_name: "Theo Lind", note: "", followers_count: 1560, following_count: 96, bot: false },
  june: { id: "a5", username: "shiho997", avatar: "assets/avatars/june.webp", display_name: "Shiho", note: "", followers_count: 3320, following_count: 240, bot: false },
};

const RAW_ME = {
  id: "me",
  username: "exelyn404",
  display_name: "Exelyn Research",
  avatar: "assets/avatars/aria.webp",
  note: "Building Lyndex at Exelyn Research. #film #design #landscape",
  followers_count: 1284,
  following_count: 231,
  bot: false,
};

const RAW_POSTS = [
  { id: "p0", created_at: ago(18), content: "Lyndex 0.1.13 is taking shape: quieter chats, photo-first messages and a verified developer account. #lyndex #build", account: RAW_ME, media_attachments: [{ id: "m0", type: "image", url: "assets/media/10.webp", description: "Lyndex preview" }], favourites_count: 96, reblogs_count: 7, replies_count: 3, sensitive: false, url: "", visibility: "public", application: { name: "Lyndex" } },
  { id: "p1", created_at: ago(38), content: "Golden hour on the ridge. Portra 400, pushed one stop. #film #landscape", account: ACCOUNTS.nova, media_attachments: [
    { id: "m1a", type: "image", url: "assets/media/01.webp", description: "Ridge at golden hour" },
    { id: "m1b", type: "image", url: "assets/media/02.webp", description: "Pine shadow" },
    { id: "m1c", type: "image", url: "assets/media/03.webp", description: "Valley haze" },
  ], favourites_count: 248, reblogs_count: 18, replies_count: 12, sensitive: false, url: "", visibility: "public", application: { name: "Lyndex" } },
  { id: "p2", created_at: ago(96), content: "The new zine is out — 24 pages of night photography and quiet streets. #photography #zine", account: ACCOUNTS.kai, media_attachments: [{ id: "m2", type: "image", url: "assets/media/04.webp", description: "Night street" }], favourites_count: 132, reblogs_count: 9, replies_count: 6, sensitive: false, url: "", visibility: "public", application: { name: "Lyndex" } },
  { id: "p3", created_at: ago(150), content: "Studio light tests with @theo. Which crop do you prefer? #portrait #studio", account: ACCOUNTS.mira, media_attachments: [
    { id: "m3a", type: "image", url: "assets/media/05.webp", description: "Studio portrait" },
    { id: "m3b", type: "image", url: "assets/media/06.webp", description: "Contact sheet" },
  ], favourites_count: 512, reblogs_count: 41, replies_count: 33, sensitive: false, url: "", visibility: "public", application: { name: "Lyndex" } },
  { id: "p4", created_at: ago(260), content: "Morning fog over the harbour. No edits, just a long exposure. #landscape #analog", account: ACCOUNTS.theo, media_attachments: [{ id: "m4", type: "image", url: "assets/media/07.webp", description: "Foggy harbour" }], favourites_count: 187, reblogs_count: 12, replies_count: 8, sensitive: false, url: "", visibility: "public", application: { name: "Lyndex" } },
  { id: "p5", created_at: ago(410), content: "Ceramics and cyanotypes from the weekend workshop. #cyanotype #handmade", account: ACCOUNTS.june, media_attachments: [
    { id: "m5a", type: "image", url: "assets/media/08.webp", description: "Cyanotype prints" },
    { id: "m5b", type: "image", url: "assets/media/09.webp", description: "Ceramics shelf" },
  ], favourites_count: 305, reblogs_count: 27, replies_count: 15, sensitive: false, url: "", visibility: "public", application: { name: "Lyndex" } },
];

const PLACES = { p1: "Ridge, Norway", p2: "Oslo", p3: "Studio 4", p4: "Harbour", p5: "Workshop" };

const RAW_COMMENTS = {
  p1: [
    { id: "cm1", account: ACCOUNTS.mira, content: "The grain here is unreal.", created_at: ago(20), likes: 8 },
    { id: "cm2", account: ACCOUNTS.kai, content: "That ridge light is worth the climb.", created_at: ago(16), likes: 3 },
    { id: "cm3", account: ACCOUNTS.june, content: "Portra always knows.", created_at: ago(9), likes: 2 },
  ],
  p2: [
    { id: "cm4", account: ACCOUNTS.nova, content: "Saving this for the next zine swap.", created_at: ago(70), likes: 5 },
    { id: "cm5", account: ACCOUNTS.theo, content: "The night tones are perfect.", created_at: ago(50), likes: 1 },
  ],
  p3: [
    { id: "cm6", account: ACCOUNTS.theo, content: "Second crop, without question.", created_at: ago(120), likes: 12 },
    { id: "cm7", account: ACCOUNTS.nova, content: "That falloff is beautiful.", created_at: ago(100), likes: 4 },
  ],
  p4: [
    { id: "cm8", account: ACCOUNTS.mira, content: "Long exposure was the right call.", created_at: ago(180), likes: 6 },
  ],
  p5: [
    { id: "cm9", account: ACCOUNTS.kai, content: "The cyanotype texture is so good.", created_at: ago(300), likes: 9 },
  ],
};

const COMMENTS = Object.fromEntries(Object.entries(RAW_COMMENTS).map(([key, list]) => [key, list.map((c) => ({ ...c, account: C.accountFromJson(c.account) }))]));

const NOTIFICATIONS = [
  { id: "n1", type: "like", account: ACCOUNTS.mira, text: "liked your photo.", time: ago(8), post: "p1", unread: true },
  { id: "n2", type: "comment", account: ACCOUNTS.kai, text: "commented: “That ridge light is worth the climb.”", time: ago(16), post: "p1", unread: true },
  { id: "n3", type: "follow", account: ACCOUNTS.june, text: "started following you.", time: ago(52), post: null, unread: true },
  { id: "n4", type: "like", account: ACCOUNTS.theo, text: "liked your photo.", time: ago(140), post: "p3", unread: false },
  { id: "n5", type: "mention", account: ACCOUNTS.nova, text: "mentioned you in a post.", time: ago(310), post: "p5", unread: false },
  { id: "n6", type: "like", account: ACCOUNTS.june, text: "and 12 others liked your photo.", time: ago(520), post: "p3", unread: false },
  { id: "n7", type: "follow", account: ACCOUNTS.kai, text: "started following you.", time: ago(880), post: null, unread: false },
].map((n) => ({ ...n, account: C.accountFromJson(n.account) }));

const TAGS = ["film", "landscape", "portrait", "analog", "cyanotype", "street", "zine", "architecture"];
const PROFILES = [ACCOUNTS.nova, ACCOUNTS.mira, ACCOUNTS.june, ACCOUNTS.kai, ACCOUNTS.theo].map((a) => C.accountFromJson(a));

const RAW_CONVERSATIONS = [
  { id: "c1", unread: true, unread_count: 2, folder: "primary", updated_at: ago(12), accounts: [ACCOUNTS.nova], last_status: { content: "<p>The prints arrived! Sending yours tomorrow.</p>", created_at: ago(12) } },
  { id: "c2", unread: false, unread_count: 0, folder: "primary", updated_at: ago(140), accounts: [ACCOUNTS.kai], last_status: { content: "<p>Let's meet at the darkroom around six.</p>", created_at: ago(140) } },
  { id: "c3", unread: true, unread_count: 1, folder: "requests", updated_at: ago(60), accounts: [ACCOUNTS.mira], last_status: { content: "<p>Hi! Loved your ridge series — can we feature it?</p>", created_at: ago(60) } },
  { id: "c4", unread: false, unread_count: 0, folder: "hidden", updated_at: ago(600), accounts: [ACCOUNTS.theo], last_status: { content: "<p>Thanks for the lens recommendation.</p>", created_at: ago(600) } },
  { id: "c5", unread: false, unread_count: 0, folder: "primary", updated_at: ago(320), accounts: [ACCOUNTS.june], last_status: { content: "<p>The cyanotype workshop has two spots left.</p>", created_at: ago(320) } },
];

const RAW_MESSAGES = {
  c1: [
    { id: "c1m1", content: "Hey Aria! The zine trade finally worked out.", created_at: ago(80), account: { id: "a1" }, sensitive: false },
    { id: "c1m2", content: "That's great news. Did the corners survive shipping?", created_at: ago(70), account: { id: "me" }, sensitive: false, receipt: "delivered" },
    { id: "c1m3", content: "Barely — one bent corner, still readable. The prints arrived! Sending yours tomorrow.", created_at: ago(12), account: { id: "a1" }, sensitive: false },
    { id: "c1m4", content: "Perfect — I'll keep an eye out for it.", created_at: ago(4), account: { id: "me" }, sensitive: false, receipt: "read" },
  ],
  c2: [
    { id: "c2m1", content: "Darkroom session this week?", created_at: ago(160), account: { id: "me" }, sensitive: false, receipt: "sent" },
    { id: "c2m2", content: "Let's meet at the darkroom around six.", created_at: ago(140), account: { id: "a2" }, sensitive: false },
  ],
  c3: [
    { id: "c3m1", content: "Hi! Loved your ridge series — can we feature it?", created_at: ago(60), account: { id: "a3" }, sensitive: false },
  ],
  c4: [
    { id: "c4m1", content: "Thanks for the lens recommendation.", created_at: ago(600), account: { id: "a4" }, sensitive: false },
  ],
  c5: [
    { id: "c5m1", content: "The cyanotype workshop has two spots left.", created_at: ago(320), account: { id: "a5" }, sensitive: false },
  ],
};

/* ------------------------------------------------------------------ state */
const storedTheme = localStorage.getItem("lyndex-theme") || "dark";
const state = {
  screen: "login",
  authMode: "login",
  tab: "home",
  theme: storedTheme,
  back: "home",
  liked: new Set(["p3"]),
  bookmarked: new Set(),
  following: new Set(["mira"]),
  posts: C.timelinePageFromJson(RAW_POSTS).posts,
  conversations: C.sortConversations(RAW_CONVERSATIONS.map((c) => ({ ...C.conversationFromJson(c), unreadCount: c.unread_count ?? (c.unread ? 1 : 0) }))),
  messages: Object.fromEntries(Object.entries(RAW_MESSAGES).map(([k, v]) => [k, v.map((m) => ({ ...C.messageFromJson(m), receipt: m.receipt }))])),
  activeConv: null,
  folder: "primary",
  mediaIndex: 0,
  caption: "",
  alt: "",
  audience: "public",
  search: "",
  editName: RAW_ME.display_name,
  editBio: RAW_ME.note,
  toggles: { sensitive: false, comments: true, hideSensitive: true, focusMode: false, blurMedia: false, autoplay: true, privateAccount: false, activity: true },
  me: C.accountFromJson(RAW_ME),
  notifications: NOTIFICATIONS,
  notifFilter: "all",
  activePost: "p1",
  comments: Object.fromEntries(Object.entries(COMMENTS).map(([key, list]) => [key, [...list]])),
  profileTab: "posts",
};

const GAME_HOST = "Aria";
const GAME_GUEST = "Nova";
const LYN_WORDS = [
  { word: "BAKSO", forbidden: ["bulat", "kuah", "mie"] },
  { word: "KOPI", forbidden: ["pahit", "hitam", "pagi"] },
  { word: "SENJA", forbidden: ["oranye", "langit", "sore"] },
  { word: "SEPEDA", forbidden: ["roda", "kayuh", "jalan"] },
  { word: "HUJAN", forbidden: ["air", "awan", "payung"] },
];

const playState = {
  mode: "duo",
  open: false,
  stage: "setup",
  room: null,
  role: "guess",
  round: 1,
  wordIndex: 0,
  timeLeft: 60,
  scores: { [GAME_HOST]: 0, [GAME_GUEST]: 0 },
  feed: [],
  error: "",
  lastResult: null,
  timerId: null,
  simTimer: null,
};

const NAV_SCREENS = ["home", "explore", "upload", "messages", "profile", "settings"];
const SCREEN_LINKS = [
  ["login", "Login / Register"],
  ["home", "Timeline"],
  ["notifications", "Notifications"],
  ["explore", "Explore"],
  ["post", "Post detail"],
  ["upload", "Upload media"],
  ["messages", "Direct messages"],
  ["settings", "Settings"],
  ["profile", "Profile"],
  ["edit-profile", "Edit profile"],
  ["about", "About"],
];

/* --------------------------------------------------------------- helpers */
function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]));
}

function linkify(value) {
  return esc(value).replace(/(^|[\s(])([#@][A-Za-z0-9_@.]+)/g, (m, pre, token) => `${pre}<span class="taglink">${token}</span>`);
}

function timeAgo(iso) {
  const diff = Math.max(0, (Date.now() - new Date(iso).getTime()) / 1000);
  if (diff < 60) return "now";
  if (diff < 3600) return `${Math.floor(diff / 60)}m`;
  if (diff < 86400) return `${Math.floor(diff / 3600)}h`;
  if (diff < 604800) return `${Math.floor(diff / 86400)}d`;
  return new Date(iso).toLocaleDateString(undefined, { month: "short", day: "numeric" });
}

const PALETTES = [["#d1d1d6", "#3a3a3c"], ["#f5f5f7", "#6e6e73"], ["#a1a1a6", "#1c1c1e"], ["#e5e5ea", "#48484a"], ["#c7c7cc", "#2c2c2e"], ["#ffffff", "#8e8e93"]];

function gradFor(seed) {
  let hash = 0;
  for (const ch of String(seed)) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  return PALETTES[hash % PALETTES.length];
}

function avatarEl(account, size) {
  const name = account?.displayName || account?.username || "?";
  const initials = name.split(/\s+/).map((w) => w[0]).slice(0, 2).join("").toUpperCase() || "?";
  const [a, b] = gradFor(account?.username || account?.id || name);
  if (account?.avatar) {
    return `<img class="avatar avatar-img" src="${esc(account.avatar)}" alt="" loading="lazy" style="width:${size}px;height:${size}px">`;
  }
  return `<div class="avatar" style="width:${size}px;height:${size}px;font-size:${Math.max(9, Math.round(size * 0.36))}px;--a:${a};--b:${b}">${esc(initials)}</div>`;
}

function avatarStack(accounts, size) {
  return `<div class="avatar-stack">${accounts.slice(0, 2).map((a) => avatarEl(a, size)).join("")}</div>`;
}

const VERIFIED_USERNAMES = new Set(["exelyn404", "shiho997"]);

function verifiedBadge(username, size = 13) {
  const handle = String(username || "").replace(/^@/, "").trim().toLowerCase();
  if (!VERIFIED_USERNAMES.has(handle)) return "";
  return `<span class="verified-badge" style="width:${size}px;height:${size}px" title="Terverifikasi" aria-label="Terverifikasi">${icon("check")}</span>`;
}

function topbar(opts) {
  const left = opts.back
    ? `<button class="iconbtn" data-action="back" aria-label="Back">${icon("back")}</button>${opts.title ? `<div class="title">${esc(opts.title)}</div>` : ""}`
    : opts.brand
      ? `<div class="brandrow"><img src="assets/logo.svg" alt=""><span class="word">Lyndex</span></div>`
      : `<div class="title">${esc(opts.title || "")}</div>`;
  return `<div class="topbar">${left}<div class="grow"></div>${opts.actions || ""}</div>`;
}

function toggleRow(label, desc, key) {
  return `<div class="setting-row"><div class="label">${esc(label)}${desc ? `<div class="desc">${esc(desc)}</div>` : ""}</div><button class="toggle ${state.toggles[key] ? "on" : ""}" data-action="toggle:${key}" aria-label="${esc(label)}"></button></div>`;
}

function navRow(iconName, label, value, action) {
  return `<button class="nav-row" data-action="${action}"><span class="ico">${icon(iconName)}</span><span class="label">${esc(label)}</span>${value ? `<span class="value">${esc(value)}</span>` : ""}<span class="chev">${icon("chevron")}</span></button>`;
}

/* ---------------------------------------------------------------- screens */
function loginScreen() {
  const registering = state.authMode === "register";
  const fields = registering
    ? `<div class="field"><div class="input">${icon("user")}<input id="register-user" placeholder="Username" autocomplete="username" spellcheck="false"></div></div>
       <div class="field"><div class="input">${icon("user")}<input id="register-name" placeholder="Display name" autocomplete="name" spellcheck="false"></div></div>
       <div class="field"><div class="input">${icon("mail")}<input id="register-email" type="email" placeholder="Email" autocomplete="email" spellcheck="false"></div></div>
       <div class="field"><div class="input">${icon("lock")}<input id="register-pass" type="password" placeholder="Password" autocomplete="new-password"></div></div>`
    : `<div class="field"><div class="input">${icon("mail")}<input id="login-user" type="email" placeholder="Email" autocomplete="email" spellcheck="false"></div></div>
       <div class="field"><div class="input">${icon("lock")}<input id="login-pass" type="password" placeholder="Password" autocomplete="current-password"></div></div>`;
  return `<div class="auth">
    <div class="auth-head">
      <img class="mark" src="assets/logo.svg" alt="Lyndex">
      <h1>Lyndex</h1>
      <p class="lead">${registering ? "Create your account and start sharing quiet, beautiful moments." : "A calmer way to share photos. Sign in to your Lyndex account."}</p>
    </div>
    <div class="auth-form">
      ${fields}
      <button class="btn primary wide" data-action="login">${registering ? "Create account" : "Log in"}</button>
      ${registering ? `<p class="fine" style="margin-top:2px">By creating an account you agree to the Lyndex community rules.</p>` : ""}
    </div>
    <div class="auth-or">or</div>
    <button class="btn ghost wide" data-action="auth-mode:${registering ? "login" : "register"}">${registering ? "I already have an account" : "Create new account"}</button>
    <p class="fine">One Lyndex account works everywhere you install Lyndex. Free software under the GNU GPLv3. No tracking, no ads.</p>
  </div>`;
}

function postCard(post, index) {
  const liked = state.liked.has(post.id);
  const saved = state.bookmarked.has(post.id);
  const mediaCount = post.media.length;
  const place = PLACES[post.id];
  const firstComment = state.comments[post.id]?.[0];
  const commentCount = Math.max(post.replies, state.comments[post.id]?.length || 0);
  const media = mediaCount
    ? `<div class="media art-${(index % 6) + 1}" data-post="${post.id}" role="button" tabindex="0" aria-label="Open post">
        ${post.media[0].url ? `<img class="media-img" src="${esc(post.media[0].url)}" alt="${esc(post.media[0].description || "Photo")}" loading="lazy">` : ""}
        <span class="tag">${esc(post.media[0].description || "Photo")}</span>
        <span class="media-alt">ALT</span>
        ${mediaCount > 1 ? `<span class="media-count">1 / ${mediaCount}</span><span class="media-dots">${post.media.map((_, i) => `<i class="${i === 0 ? "on" : ""}"></i>`).join("")}</span>` : ""}
      </div>`
    : "";
  return `<article class="post" style="animation-delay:${index * 45}ms">
    <div class="post-head">
      ${avatarEl(post.account, 38)}
      <div class="who">
        <div class="name">${esc(post.account.displayName)}${verifiedBadge(post.account.username, 13)}</div>
        <div class="handle">@${esc(post.account.username)} · ${timeAgo(post.createdAt)}</div>
      </div>
    </div>
    ${media}
    <div class="post-actions">
      <button class="action ${liked ? "liked" : ""}" data-action="like:${post.id}" aria-label="Like">${icon(liked ? "heartFilled" : "heart")}<span>${post.likes + (liked ? 1 : 0)}</span></button>
      <button class="action" data-action="open-post:${post.id}" aria-label="Comments">${icon("comment")}<span>${post.replies}</span></button>
      <button class="action" data-action="toast:Share sheet" aria-label="Share">${icon("share")}</button>
      <button class="action push ${saved ? "bookmarked" : ""}" data-action="bookmark:${post.id}" aria-label="Bookmark">${icon(saved ? "bookmarkFilled" : "bookmark")}</button>
    </div>
    <div class="post-body">
      <div class="likes">${post.likes + (liked ? 1 : 0)} likes</div>
      <div class="caption"><b>${esc(post.account.username)}</b>${verifiedBadge(post.account.username, 10)} ${linkify(post.content)}</div>
      ${place ? `<div class="post-place">${icon("pin")}<span>${esc(place)}</span></div>` : ""}
      ${firstComment ? `<button class="comment-preview" data-action="open-post:${post.id}"><b>${esc(firstComment.account.username)}</b>${verifiedBadge(firstComment.account.username, 10)} ${esc(firstComment.content)}</button>` : ""}
      ${commentCount ? `<button class="view-comments" data-action="open-post:${post.id}">View all ${commentCount} comments</button>` : ""}
    </div>
  </article>`;
}

function timelineFor(tab) {
  const local = new Set(["exelyn404", "shiho997", "nova", "kai"]);
  if (tab === "local") return state.posts.filter((p) => local.has(p.account.username));
  if (tab === "global") return [...state.posts].sort((a, b) => b.likes - a.likes);
  return state.posts;
}

function homeScreen() {
  const unread = state.notifications.filter((n) => n.unread).length;
  return `${topbar({ brand: true, actions: `<button class="iconbtn" data-action="go:explore" aria-label="Search">${icon("search")}</button><button class="iconbtn ${unread ? "has-dot" : ""}" data-action="go:notifications" aria-label="Notifications">${icon("bell")}${unread ? `<span class="dot-badge">${unread}</span>` : ""}</button><button class="iconbtn" data-action="go:settings" aria-label="Settings">${icon("settings")}</button>` })}
    <div class="tabs">${["home", "local", "global"].map((t) => `<button class="tab ${state.tab === t ? "active" : ""}" data-action="tab:${t}">${t[0].toUpperCase() + t.slice(1)}</button>`).join("")}</div>
    <div class="compose-strip">${avatarEl(state.me, 34)}<div class="hint">Share a new moment…</div><button class="plus" data-action="go:upload" aria-label="New post">${icon("plus")}</button></div>
    <div class="feed">${timelineFor(state.tab).map(postCard).join("")}</div>`;
}

function exploreScreen() {
  const q = state.search.toLowerCase();
  const tags = TAGS.filter((t) => t.includes(q));
  const profiles = PROFILES.filter((p) => (p.username + p.displayName).toLowerCase().includes(q));
  return `${topbar({ title: "Explore", actions: `<button class="iconbtn" data-action="toast:Search">${icon("search")}</button>` })}
    <div class="section"><div class="input">${icon("search")}<input id="explore-search" placeholder="Search people or captions" value="${esc(state.search)}" spellcheck="false"></div></div>
    <div class="section"><div class="section-title"><h3>Trending tags</h3><span class="link">See all</span></div><div class="hchips">${tags.map((t) => `<button class="chip" data-action="toast:#${t}">#${t}</button>`).join("") || `<span class="faint">No tags match.</span>`}</div></div>
    <div class="section"><div class="section-title"><h3>Editors' choice</h3><span class="link">See all</span></div></div>
    <div class="explore-grid">${Array.from({ length: 6 }, (_, i) => `<div class="tile art-${i + 1}"><img src="assets/media/${String(i + 10).padStart(2, "0")}.webp" alt="" loading="lazy"></div>`).join("")}</div>
    <div class="section"><div class="section-title"><h3>Trending profiles</h3></div>${profiles.map((p) => profileRow(p)).join("") || `<span class="faint">No profiles match.</span>`}</div>`;
}

function profileRow(account) {
  const following = state.following.has(account.username);
  const followers = account.followers ?? account.followers_count ?? 0;
  return `<div class="profile-row">${avatarEl(account, 42)}<div class="who"><div class="name">${esc(account.displayName)}${verifiedBadge(account.username, 12)}</div><div class="handle">@${esc(account.username)} · ${followers.toLocaleString()} followers</div></div><button class="btn small ${following ? "ghost" : "primary"}" data-action="follow:${account.username}">${following ? "Following" : "Follow"}</button></div>`;
}

function notifIcon(type) {
  if (type === "like") return "heartFilled";
  if (type === "comment" || type === "mention") return "comment";
  return "user";
}

function notifRow(n) {
  return `<button class="notif ${n.unread ? "unread" : ""}" data-action="${n.post ? `open-post:${n.post}` : "toast:Profile"}">
    <div class="notif-avatar">${avatarEl(n.account, 44)}<span class="notif-badge">${icon(notifIcon(n.type))}</span></div>
    <div class="notif-body"><div class="notif-text"><b>${esc(n.account.displayName)}</b>${verifiedBadge(n.account.username, 11)} ${esc(n.text)}</div><div class="notif-time">${timeAgo(n.time)}</div></div>
    ${n.post ? `<div class="notif-thumb art-${Number(n.post.slice(1)) % 6 || 1}"><img src="assets/media/${String(((Number(n.post.slice(1)) - 1) % 9) + 1).padStart(2, "0")}.webp" alt="" loading="lazy"></div>` : ""}
    ${n.unread ? `<span class="unread-dot"></span>` : ""}
  </button>`;
}

function notificationsScreen() {
  const list = state.notifications.filter((n) =>
    state.notifFilter === "all" ? true : state.notifFilter === "mentions" ? n.type === "comment" || n.type === "mention" : n.type === "follow",
  );
  const today = list.slice(0, 3);
  const week = list.slice(3);
  return `${topbar({ back: true, title: "Notifications", actions: `<button class="btn small ghost" data-action="mark-read">Mark all read</button>` })}
    <div class="notif-tabs">${[["all", "All"], ["mentions", "Mentions"], ["follows", "Follows"]].map(([k, l]) => `<button class="chip ${state.notifFilter === k ? "active" : ""}" data-action="notif-filter:${k}">${l}</button>`).join("")}</div>
    <div class="notif-group-title">Today</div>
    <div class="notif-list">${today.map(notifRow).join("") || `<div class="faint" style="padding:20px;text-align:center">Nothing here yet.</div>`}</div>
    ${week.length ? `<div class="notif-group-title">This week</div><div class="notif-list">${week.map(notifRow).join("")}</div>` : ""}`;
}

function commentRow(c) {
  return `<div class="comment">${avatarEl(c.account, 34)}
    <div class="comment-body">
      <div class="comment-head"><b>${esc(c.account.displayName)}</b>${verifiedBadge(c.account.username, 11)}<span>${timeAgo(c.created_at)}</span></div>
      <div class="comment-text">${linkify(c.content)}</div>
      <button class="comment-like" data-action="toast:Comment liked">${icon("heart")}<span>${c.likes ?? 0}</span></button>
    </div>
  </div>`;
}

function postScreen() {
  const post = state.posts.find((p) => p.id === state.activePost) || state.posts[0];
  const index = Math.max(0, state.posts.findIndex((p) => p.id === post.id));
  const liked = state.liked.has(post.id);
  const saved = state.bookmarked.has(post.id);
  const comments = state.comments[post.id] || [];
  const place = PLACES[post.id];
  return `${topbar({ back: true, title: "Post" })}
    <article class="post detail">
      <div class="post-head">
        ${avatarEl(post.account, 38)}
        <div class="who"><div class="name">${esc(post.account.displayName)}${verifiedBadge(post.account.username, 13)}</div><div class="handle">@${esc(post.account.username)}</div></div>
        <button class="btn small ghost" data-action="follow:${esc(post.account.username)}">${state.following.has(post.account.username) ? "Following" : "Follow"}</button>
      </div>
      <div class="media art-${(index % 6) + 1} detail-media" data-post="${post.id}">
        ${post.media[0]?.url ? `<img class="media-img" src="${esc(post.media[0].url)}" alt="${esc(post.media[0].description || "Photo")}" loading="lazy">` : ""}
        <span class="tag">${esc(post.media[0]?.description || "Photo")}</span>
        <span class="media-alt">ALT</span>
        ${post.media.length > 1 ? `<span class="media-count">1 / ${post.media.length}</span>` : ""}
      </div>
      <div class="post-actions">
        <button class="action ${liked ? "liked" : ""}" data-action="like:${post.id}">${icon(liked ? "heartFilled" : "heart")}<span>${post.likes + (liked ? 1 : 0)}</span></button>
        <button class="action" data-action="toast:Comments">${icon("comment")}<span>${post.replies}</span></button>
        <button class="action" data-action="toast:Share sheet">${icon("share")}</button>
        <button class="action push ${saved ? "bookmarked" : ""}" data-action="bookmark:${post.id}">${icon(saved ? "bookmarkFilled" : "bookmark")}</button>
      </div>
      <div class="post-body">
        <div class="likes">${post.likes + (liked ? 1 : 0)} likes</div>
        <div class="caption"><b>${esc(post.account.username)}</b>${verifiedBadge(post.account.username, 10)} ${linkify(post.content)}</div>
        ${place ? `<div class="post-place">${icon("pin")}<span>${esc(place)}</span></div>` : ""}
      </div>
      <div class="post-stamp">${timeAgo(post.createdAt)} ago · ${esc(post.visibility)}</div>
    </article>
    <div class="comments-head"><h3>Comments</h3><span>${comments.length}</span></div>
    <div class="comment-list">${comments.map(commentRow).join("") || `<div class="empty-comments">No comments yet. Start the conversation.</div>`}</div>
    <div class="comment-compose"><div class="input">${avatarEl(state.me, 30)}<input id="comment-input" placeholder="Add a comment…" autocomplete="off"></div><button class="send" data-action="send-comment" aria-label="Send">${icon("send")}</button></div>`;
}

function uploadScreen() {
  return `${topbar({ back: true, title: "New post", actions: `<button class="btn small primary" data-action="publish">Publish</button>` })}
    <div class="editor">
      <div class="preview-art art-${state.mediaIndex + 1}"><img src="assets/media/${String(state.mediaIndex + 1).padStart(2, "0")}.webp" alt="${esc(state.alt || "Cover photo")}" loading="lazy"><span class="tag">${esc(state.alt || "Cover photo")}</span></div>
      <div class="thumbs">${Array.from({ length: 6 }, (_, i) => `<button class="thumb art-${i + 1} ${state.mediaIndex === i ? "selected" : ""}" data-action="media:${i}" aria-label="Photo ${i + 1}"><img src="assets/media/${String(i + 1).padStart(2, "0")}.webp" alt="" loading="lazy"></button>`).join("")}<button class="thumb add" data-action="toast:Add from files">${icon("plus")}</button></div>
      <div class="caption-area">
        <textarea id="caption" maxlength="500" placeholder="Write a caption…">${esc(state.caption)}</textarea>
        <div class="row"><span id="count">${state.caption.length} / 500</span><span>#hashtags</span></div>
      </div>
      <div class="field"><label>Alt text</label><div class="input">${icon("image")}<input id="alt" value="${esc(state.alt)}" placeholder="Describe this photo"></div></div>
      <div class="seg">${[["public", "Public"], ["unlisted", "Unlisted"], ["followers", "Followers"]].map(([k, l]) => `<button class="${state.audience === k ? "active" : ""}" data-action="audience:${k}">${l}</button>`).join("")}</div>
      <div class="group" style="padding:0 14px;margin-bottom:14px">
        ${toggleRow("Mark as sensitive", "Blur media until tapped", "sensitive")}
        ${toggleRow("Allow comments", "Let people reply to this post", "comments")}
      </div>
    </div>`;
}

function messagesScreen() {
  const list = C.sortConversations(C.filterFolder(state.conversations, state.folder));
  return `${topbar({ title: "Messages", actions: `<button class="iconbtn" data-action="toast:New message">${icon("plus")}</button>` })}
    <div class="folder-tabs">${[["primary", "Inbox"]].map(([k, l]) => `<button class="chip ${state.folder === k ? "active" : ""}" data-action="folder:${k}">${l}${k === "primary" ? ` · ${C.unreadCountFor(state.conversations, "primary")}` : ""}</button>`).join("")}</div>
    <div class="conv-list">${list.map(conversationRow).join("") || `<div class="faint" style="padding:24px;text-align:center">No conversations here.</div>`}</div>`;
}

function conversationRow(conv) {
  return `<button class="conv" data-action="conv:${conv.id}">
    ${avatarStack(conv.accounts, 46)}
    <div class="who"><div class="top"><span class="name">${esc(C.conversationTitle(conv))}${verifiedBadge(conv.accounts?.[0]?.username, 11)}</span><span class="time">${timeAgo(conv.updatedAt)}</span></div><div class="preview">${esc((conv.accounts || []).map((a) => `@${a.username}`).join(", "))} · ${esc(C.messagePreview(conv))}</div></div>
    ${conv.unreadCount > 0 ? `<span class="unread-badge">${conv.unreadCount > 99 ? "99+" : conv.unreadCount}</span>` : ""}
  </button>`;
}

function receiptEl(receipt) {
  const kind = receipt || "sent";
  const ico = kind === "pending" ? "clock" : kind === "failed" ? "error" : kind === "delivered" ? "checkDouble" : kind === "read" ? "checkDouble" : "check";
  return `<span class="receipt ${kind}" title="${kind}">${icon(ico)}</span>`;
}

function chatScreen() {
  const conv = state.conversations.find((c) => c.id === state.activeConv);
  if (!conv) return messagesScreen();
  const messages = state.messages[conv.id] || [];
  return `<div class="topbar"><button class="iconbtn" data-action="back">${icon("back")}</button>${avatarEl(conv.accounts[0], 36)}<div class="who"><div class="name">${esc(C.conversationTitle(conv))}${verifiedBadge(conv.accounts?.[0]?.username, 12)}</div><div class="status">Direct message</div></div><div class="grow"></div><button class="iconbtn play-top" data-action="play-sheet" aria-label="Buka Lyn Play" title="Lyn Play">${icon("gamepad")}</button></div>
    <div class="chat-scroll"><div class="chat-day">Today</div>${messages.map(chatMessage).join("")}</div>
    <div class="chat-compose"><div class="input"><button class="iconbtn" data-action="chat-image" aria-label="Send photo">${icon("image")}</button><input id="chat-input" placeholder="Message ${esc(C.conversationTitle(conv))}…" autocomplete="off"></div><button class="send" data-action="send" aria-label="Send">${icon("send")}</button></div>`;
}

function chatMessage(m) {
  const mine = m.accountId === "me";
  const stamp = `<span class="stamp-text">${timeAgo(m.createdAt)}</span>${mine ? receiptEl(m.receipt) : ""}`;
  if (m.system) return `<div class="chat-system">${esc(m.content)}</div>`;
  if (m.game === "lyn-kata") return chatGameCard(m);
  if (m.image) {
    return `<button class="chat-photo-card ${mine ? "me" : "them"}" data-action="view-image:${esc(m.image)}" aria-label="Open photo">
      <img src="${esc(m.image)}" alt="Photo" loading="lazy">
      <span class="chat-photo-stamp">${stamp}</span>
    </button>`;
  }
  return `<div class="bubble ${mine ? "me" : "them"}">${linkify(m.content)}<span class="stamp">${stamp}</span></div>`;
}

function gameHostAccount() {
  return { ...state.me, displayName: GAME_HOST };
}

function gameGuestAccount() {
  return state.conversations.find((c) => c.id === "c1")?.accounts?.[0] || { displayName: GAME_GUEST, username: "nova", avatar: "assets/avatars/nova.webp" };
}

function playModeLabel(mode = playState.mode) {
  return mode === "group" ? "Grup" : "Berdua";
}

function gameTeamLabel() {
  return playState.mode === "group" ? "Nova & Kai" : GAME_GUEST;
}

function addGameSystem(text) {
  const convId = state.activeConv || "c1";
  if (!convId) return;
  state.messages[convId] = [...(state.messages[convId] || []), { id: `s${Date.now()}-${Math.random().toString(16).slice(2)}`, system: true, content: text, created_at: new Date().toISOString() }];
}

function chatGameCard(m) {
  const room = playState.room && playState.room.id === m.roomId ? playState.room : null;
  const status = room?.status || m.status || "open";
  const mode = room?.mode || m.mode || "duo";
  const round = room?.round || 1;
  const scores = room?.scores || playState.scores;
  const open = status === "open" || status === "lobby";
  const playing = status === "playing";
  const title = open ? `${GAME_HOST} mengajak main` : playing ? "Lyn Kata berlangsung" : "Lyn Kata selesai";
  const big = open ? "5 ronde" : playing ? `Ronde ${round}/5` : `${scores[GAME_HOST]}–${scores[GAME_GUEST]}`;
  const team = mode === "group" ? "Nova & Kai" : GAME_GUEST;
  const sub = open ? "60 detik · kata sehari-hari" : playing ? (playState.role === "guess" ? "Kamu menebak" : "Kamu memberi petunjuk") : `${GAME_HOST} ${scores[GAME_HOST]} · ${team} ${scores[GAME_GUEST]}`;
  const tag = open ? "Menunggu" : playing ? "Live" : "Selesai";
  const button = open ? (room?.joined ? "Buka" : "Gabung") : playing ? "Buka" : "Lihat";
  const action = m.roomId ? `play-join:${m.roomId}` : "play-sheet";
  return `<div class="chat-game-card">
    <div class="chat-game-top"><span class="chat-game-mark">${icon("gamepad")}</span><div><span class="chat-game-kicker">LYN KATA</span><strong>${esc(title)}</strong></div><span class="chat-game-live ${open ? "wait" : playing ? "" : "done"}"><i></i>${tag}</span></div>
    <div class="chat-game-body"><span class="chat-game-word">${esc(big)}</span><span class="chat-game-forbidden">${esc(sub)}</span></div>
    <div class="chat-game-foot"><span>${playModeLabel(mode)} · ${mode === "group" ? "3–12" : "2"} pemain</span><button data-action="${action}">${button}</button></div>
  </div>`;
}

function settingsScreen() {
  return `${topbar({ title: "Settings" })}
    <div class="settings">
      <button class="acct-card" data-action="go:profile">${avatarEl(state.me, 48)}<div><div class="name">${esc(state.me.displayName)}${verifiedBadge(state.me.username, 13)}</div><div class="handle">@${esc(state.me.username)}</div></div><div class="grow"></div><span class="chev">${icon("chevron")}</span></button>
      <div class="group-title">Preferences</div>
      <div class="group">
        ${navRow("moon", "Theme", state.theme === "dark" ? "Dark" : "Light", "theme:toggle")}
      </div>
      <div class="group-title">Updates</div>
      <div class="group">
        ${navRow("check", "Update app", "Check for updates", "toast:You are on the latest version")}
      </div>
      <div class="group-title">Account</div>
      <div class="group">
        ${navRow("user", "Edit profile", "", "edit-profile")}
        ${navRow("bell", "Notifications", state.notifications.filter((n) => n.unread).length ? `${state.notifications.filter((n) => n.unread).length} new` : "On", "go:notifications")}
        ${navRow("bell", "System notifications", "Android", "toast:Open Android notification settings")}
      </div>
      <div class="group-title">About</div>
      <div class="group">
        ${navRow("code", "About Lyndex", "0.1.13", "go:about")}
        ${navRow("globe", "Source code", "GitHub", "open-url:https://github.com/EXELYN404/Lyndex")}
        ${navRow("shield", "License", "GPLv3", "open-url:https://www.gnu.org/licenses/gpl-3.0.html")}
      </div>
      <div class="legal">Lyndex 0.1.13 (preview) · Exelyn Research · GPLv3<br>No ads, no tracking.</div>
    </div>`;
}

function editProfileScreen() {
  return `${topbar({ back: true, title: "Edit profile", actions: `<button class="btn small primary" data-action="save-profile">Save</button>` })}
    <div class="editor">
      <div class="field"><label>Display name</label><div class="input">${icon("user")}<input id="edit-name" value="${esc(state.editName)}" placeholder="Your name" autocomplete="name"></div></div>
      <div class="field"><label>Bio</label><div class="caption-area"><textarea id="edit-bio" maxlength="500" placeholder="Tell people about you">${esc(state.editBio)}</textarea></div></div>
      <div class="legal" style="padding:0 4px">Profile photos are uploaded from the Android app. This preview edits your name and bio only.</div>
    </div>`;
}

function aboutScreen() {
  return `${topbar({ back: true, title: "About Lyndex" })}
    <div class="about-hero">
      <img src="assets/logo.svg" alt="Lyndex">
      <h2>Lyndex</h2>
      <div class="ver">Version 0.1.13</div>
      <div class="by">by Exelyn Research</div>
    </div>
    <div class="about-links">
      <div class="group">
        ${navRow("code", "Source code", "GitHub", "open-url:https://github.com/EXELYN404/Lyndex")}
        ${navRow("shield", "License", "GPLv3", "open-url:https://www.gnu.org/licenses/gpl-3.0.html")}
        ${navRow("image", "Third-party licenses", "", "open-url:https://github.com/EXELYN404/Lyndex/blob/lyndex/NOTICE")}
      </div>
    </div>
    <div class="about-note">Lyndex is an independent, free and open-source social app distributed under the GNU General Public License v3.0 without warranty. It is derived from the GPLv3-licensed Pixelix project; original copyright and attribution notices are preserved in the NOTICE file.</div>
    <div class="legal">Made with Lyn + Compose Multiplatform<br>Exelyn Research</div>`;
}

function profileGrid() {
  const count = state.profileTab === "posts" ? 9 : state.profileTab === "media" ? 6 : state.profileTab === "saved" ? 3 : 4;
  const offset = state.profileTab === "likes" ? 2 : state.profileTab === "saved" ? 5 : 0;
  const marker = state.profileTab === "likes" ? icon("heartFilled") : state.profileTab === "saved" ? icon("bookmark") : "";
  return Array.from({ length: count }, (_, i) => `<div class="tile art-${((i + offset) % 6) + 1}"><img src="assets/media/${String(((i + offset) % 12) + 1).padStart(2, "0")}.webp" alt="" loading="lazy">${marker ? `<span class="tile-heart">${marker}</span>` : ""}</div>`).join("");
}

function profileScreen() {
  return `<div class="profile-cover"><div class="profile-top"><button class="iconbtn" data-action="go:settings" aria-label="Settings">${icon("settings")}</button></div></div>
    <div class="profile-head">
      <div style="display:flex;align-items:flex-end;justify-content:space-between">${avatarEl(state.me, 78)}</div>
      <div class="name">${esc(state.me.displayName)}${verifiedBadge(state.me.username, 16)}</div>
      <div class="handle">@${esc(state.me.username)}</div>
      <div class="bio">${linkify(state.me.note)}</div>
      <div class="stats"><div class="stat"><b>${state.posts.length}</b><span>posts</span></div><div class="stat"><b>${state.me.followers.toLocaleString()}</b><span>followers</span></div><div class="stat"><b>${state.me.following}</b><span>following</span></div></div>
      <div class="profile-actions"><button class="btn primary" style="flex:1" data-action="edit-profile">Edit profile</button><button class="btn ghost" data-action="toast:Share profile" aria-label="Share profile">${icon("share")}</button></div>
    </div>
    <div class="profile-tabs">${[["posts", "Posts"], ["media", "Media"], ["likes", "Likes"], ["saved", "Saved"]].map(([k, l]) => `<button class="${state.profileTab === k ? "active" : ""}" data-action="ptab:${k}">${l}</button>`).join("")}</div>
    <div class="profile-grid">${profileGrid()}</div>`;
}

const SCREENS = { login: loginScreen, home: homeScreen, notifications: notificationsScreen, explore: exploreScreen, post: postScreen, upload: uploadScreen, messages: messagesScreen, chat: chatScreen, settings: settingsScreen, "edit-profile": editProfileScreen, about: aboutScreen, profile: profileScreen };

/* ------------------------------------------------------------------- nav */
function bottomNav() {
  if (!NAV_SCREENS.includes(state.screen)) return "";
  const items = [["home", "Home", "home"], ["explore", "Explore", "search"], ["upload", "Create", "plus"], ["messages", "Inbox", "mail"], ["profile", "You", "user"]];
  const unread = C.unreadTotal(state.conversations);
  return items.map(([key, label, ico]) => `<button class="navitem ${state.screen === key ? "active" : ""}" data-action="go:${key}">${icon(ico)}<span>${label}</span>${key === "messages" && unread ? `<span class="badge">${unread}</span>` : ""}</button>`).join("");
}

/* ----------------------------------------------------------------- panel */
function panel() {
  const exports = Object.keys(C).length;
  const active = state.screen === "chat" ? "messages" : state.screen;
  return `<div class="panel-brand"><img src="assets/logo.svg" alt=""><div><h1>Lyndex</h1><p>Single network · Exelyn Research</p></div></div>
    <div class="panel-card"><h2>Theme</h2><div class="theme-seg"><button class="${state.theme === "dark" ? "active" : ""}" data-action="theme:dark">${icon("moon")} Dark</button><button class="${state.theme === "light" ? "active" : ""}" data-action="theme:light">${icon("sun")} Light</button></div></div>
    <div class="panel-card"><h2>Screens</h2><div class="screen-list">${SCREEN_LINKS.map(([key, label]) => `<button class="screen-btn ${active === key ? "active" : ""}" data-action="go:${key}"><span class="dot"></span>${label}</button>`).join("")}</div></div>
    <div class="panel-card"><h2>Lyn Play</h2><button class="panel-play" data-action="play-preview"><span class="panel-play-icon">${icon("gamepad")}</span><span class="panel-play-copy"><b>Lyn Kata</b><small>Tebak kata di chat</small></span><span class="panel-play-arrow">${icon("chevron")}</span></button></div>
    <div class="panel-card"><h2>Lyn core</h2>
      <div class="kv"><span class="k">Modules migrated</span><span class="v">5</span></div>
      <div class="kv"><span class="k">Assertions</span><span class="v">48 / 48</span></div>
      <div class="kv"><span class="k">Bridge exports</span><span class="v">${exports}</span></div>
      <div class="kv"><span class="k">Status</span><span class="v"><span class="status-ok"><span class="pulse"></span>live</span></span></div>
      <div class="panel-note" style="margin-top:10px">Feed parsing, Lyndex model mapping, API requests, caching and DMs run in compiled <b>.lyn</b> modules. The UI only renders what the core returns.</div>
    </div>
    <div class="panel-card"><h2>Brand · Monochrome</h2><div class="swatches"><div class="swatch" style="background:#0a0a0a;color:#f5f5f7"><span>Obsidian</span></div><div class="swatch" style="background:#3a3a3c;color:#f5f5f7"><span>Graphite</span></div><div class="swatch" style="background:#a1a1a6;color:#0a0a0a"><span>Silver</span></div><div class="swatch" style="background:#f5f5f7;color:#0a0a0a"><span>Porcelain</span></div></div></div>
    <div class="panel-note">UI preview only — no production APK is built in this phase. Lyndex uses one account system and one backend; users never choose a server. About shows Lyndex by Exelyn Research with the GPLv3 notice retained.</div>`;
}

/* ---------------------------------------------------------------- render */
const screenEl = document.getElementById("screen");
const navEl = document.getElementById("bottomnav");
const panelEl = document.getElementById("panel");
const toastEl = document.getElementById("toast");

function render() {
  document.documentElement.dataset.theme = state.theme;
  screenEl.innerHTML = SCREENS[state.screen]();
  screenEl.classList.toggle("no-nav", !NAV_SCREENS.includes(state.screen));
  screenEl.classList.toggle("chat-mode", state.screen === "chat");
  screenEl.classList.toggle("post-mode", state.screen === "post");
  navEl.innerHTML = bottomNav();
  navEl.style.display = NAV_SCREENS.includes(state.screen) ? "flex" : "none";
  panelEl.innerHTML = panel();
  if (state.screen === "chat") screenEl.scrollTop = screenEl.scrollHeight;
}

let toastTimer = null;
function toast(message) {
  toastEl.textContent = message;
  toastEl.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove("show"), 1800);
}

function go(screen) {
  state.back = state.screen;
  state.screen = screen;
  render();
  screenEl.scrollTop = 0;
  screenEl.animate(
    [{ opacity: 0, transform: "translateY(7px)" }, { opacity: 1, transform: "none" }],
    { duration: 240, easing: "cubic-bezier(.2,.8,.2,1)" },
  );
}

function signIn() {
  state.screen = "home";
  render();
  toast("Signed in to Lyndex");
}

function sendMessage() {
  const input = document.getElementById("chat-input");
  const value = (input?.value || "").trim();
  if (!value || !state.activeConv) return;
  const message = { ...C.messageFromJson({ id: `m${Date.now()}`, content: value, created_at: new Date().toISOString(), account: { id: "me" } }), receipt: "sent" };
  state.messages[state.activeConv] = [...(state.messages[state.activeConv] || []), message];
  state.conversations = C.sortConversations(state.conversations.map((c) => (c.id === state.activeConv ? { ...C.mergeMessage(c, message), unreadCount: 0 } : c)));
  render();
  screenEl.scrollTop = screenEl.scrollHeight;
  setTimeout(() => setReceipt(message.id, "delivered"), 900);
  setTimeout(() => setReceipt(message.id, "read"), 2200);
}

function sendChatImage() {
  if (!state.activeConv) return;
  const message = { ...C.messageFromJson({ id: `m${Date.now()}`, content: "lyndex-image:assets/media/03.webp", created_at: new Date().toISOString(), account: { id: "me" } }), image: "assets/media/03.webp", receipt: "sent" };
  state.messages[state.activeConv] = [...(state.messages[state.activeConv] || []), message];
  state.conversations = C.sortConversations(state.conversations.map((c) => (c.id === state.activeConv ? { ...C.mergeMessage(c, message), unreadCount: 0 } : c)));
  render();
  screenEl.scrollTop = screenEl.scrollHeight;
  setTimeout(() => setReceipt(message.id, "delivered"), 900);
  setTimeout(() => setReceipt(message.id, "read"), 2200);
}

function setReceipt(messageId, receipt) {
  state.messages[state.activeConv] = (state.messages[state.activeConv] || []).map((m) => (m.id === messageId ? { ...m, receipt } : m));
  render();
  screenEl.scrollTop = screenEl.scrollHeight;
}

function sendComment() {
  const input = document.getElementById("comment-input");
  const value = (input?.value || "").trim();
  const post = state.posts.find((p) => p.id === state.activePost);
  if (!value || !post) return;
  const comment = { id: `cm${Date.now()}`, account: state.me, content: value, created_at: new Date().toISOString(), likes: 0 };
  state.comments[post.id] = [...(state.comments[post.id] || []), comment];
  render();
  screenEl.scrollTop = screenEl.scrollHeight;
  toast("Comment added");
}

function publish() {
  const raw = {
    id: `p${Date.now()}`,
    created_at: new Date().toISOString(),
    content: state.caption || "A new moment from Lyndex.",
    account: RAW_ME,
    media_attachments: [{ id: `m${Date.now()}`, type: "image", url: "", description: state.alt || "New photo" }],
    favourites_count: 0,
    reblogs_count: 0,
    replies_count: 0,
    sensitive: state.toggles.sensitive,
    url: "",
    visibility: state.audience,
    application: { name: "Lyndex" },
  };
  state.posts = [C.postFromJson(raw), ...state.posts];
  state.caption = "";
  state.alt = "";
  state.mediaIndex = 0;
  state.screen = "home";
  state.tab = "home";
  state.back = "upload";
  render();
  screenEl.scrollTop = 0;
  toast("Post published");
}

function openLightbox(src) {
  const box = document.getElementById("lightbox");
  const img = document.getElementById("lightbox-img");
  if (!box || !img || !src) return;
  img.src = src;
  box.hidden = false;
}

function playSheetHTML() {
  switch (playState.stage) {
    case "join": return joinSheetHTML();
    case "lobby": return lobbySheetHTML();
    case "round": return roundSheetHTML();
    case "round-result": return roundResultHTML();
    case "result": return resultSheetHTML();
    default: return setupSheetHTML();
  }
}

function playFrame(inner, { kicker = "Lyndex Play", label = "Lyn Kata", right = "" } = {}) {
  return `<div class="play-backdrop" data-action="play-close"></div>
    <section class="play-sheet" role="dialog" aria-modal="true" aria-label="${esc(label)}">
      <div class="play-grabber"></div>
      <header class="play-head">
        <span class="play-head-mark">${icon("gamepad")}</span>
        <div class="play-head-copy"><span>${esc(kicker)}</span><h2>${esc(label)}</h2></div>
        ${right || `<button class="play-close" data-action="play-close" aria-label="Tutup">${icon("x")}</button>`}
      </header>
      ${inner}
    </section>`;
}

function playPersonRow(account, tag) {
  return `<div class="play-person">${avatarEl(account, 38)}<div class="who"><b>${esc(account.displayName || account.username)}</b><small>${esc(tag)}</small></div><span class="play-person-check">${icon("check")}</span></div>`;
}

function setupSheetHTML() {
  const group = playState.mode === "group";
  const card = LYN_WORDS[0];
  return playFrame(`
      <div class="play-modes" role="group" aria-label="Mode bermain">
        <button class="${group ? "" : "active"}" data-action="play-mode:duo"><b>Berdua</b><span>2 pemain</span></button>
        <button class="${group ? "active" : ""}" data-action="play-mode:group"><b>Grup</b><span>3–12 pemain</span></button>
      </div>
      <div class="play-hero">
        <div class="play-hero-top"><span>Kata rahasia</span><span class="play-clock">${icon("clock")}60</span></div>
        <strong class="play-word">${card.word}</strong>
        <p class="play-ban">Jangan sebut <b>${card.forbidden.join("</b>, <b>")}</b></p>
      </div>
      <div class="play-progress">
        <span class="play-round">Ronde <b>1</b>/5</span>
        <span class="play-dots"><i class="on"></i><i></i><i></i><i></i><i></i></span>
      </div>
      <button class="play-start" data-action="play-start"><span>Buat room</span>${icon("chevron")}</button>
      <p class="play-note">Room muncul di chat · jawaban diketik di kartu.</p>
  `, { kicker: "Lyndex Play", label: "Lyn Kata" });
}

function joinSheetHTML() {
  const host = gameHostAccount();
  const guest = gameGuestAccount();
  return playFrame(`
      <div class="play-invite">
        <div class="play-invite-host">${avatarEl(host, 44)}<div><strong>${GAME_HOST} mengajak main</strong><span>${playState.mode === "group" ? "Room grup" : "Room berdua"}</span></div></div>
        <div class="play-invite-stats"><span><b>60</b> detik</span><span><b>${playState.mode === "group" ? "3–12" : "2"}</b> pemain</span><span><b>5</b> ronde</span></div>
      </div>
      <div class="play-roster">${playPersonRow(host, "Pembuat room")}${playPersonRow(guest, "Kamu")}</div>
      <button class="play-start" data-action="play-join-room"><span>Gabung room</span>${icon("chevron")}</button>
      <button class="play-link" data-action="play-close">Nanti</button>
  `, { kicker: "Undangan", label: "Lyn Kata" });
}

function lobbySheetHTML() {
  const host = gameHostAccount();
  const guest = gameGuestAccount();
  const players = [playPersonRow(host, "Pembuat room"), playPersonRow(guest, "Kamu")];
  if (playState.mode === "group") players.push(playPersonRow({ ...ACCOUNTS.kai, displayName: "Kai" }, "Siap"));
  return playFrame(`
      <div class="play-statusline"><i></i>${playState.mode === "group" ? "3" : "2"} pemain siap</div>
      <div class="play-roster">${players.join("")}</div>
      <div class="play-invite-stats"><span><b>${playModeLabel()}</b></span><span><b>5</b> ronde</span><span><b>60</b> detik</span></div>
      <button class="play-start" data-action="play-ready"><span>Siap</span>${icon("chevron")}</button>
      <p class="play-note">${GAME_HOST} mulai sebagai pemberi petunjuk · peran bergantian tiap ronde.</p>
  `, { kicker: "Room Lyn Kata", label: "Siap main?" });
}

function playFeedHTML() {
  if (!playState.feed.length) {
    return `<div class="play-empty">${playState.role === "guess" ? `${GAME_HOST} belum memberi petunjuk.` : "Tulis petunjuk pertama."}</div>`;
  }
  return playState.feed.map((item) => item.system
    ? `<div class="play-chat-system">${esc(item.text)}</div>`
    : `<div class="play-chat ${item.from === GAME_GUEST ? "me" : "them"}"><span>${esc(item.from)}</span><p>${esc(item.text)}</p></div>`).join("");
}

function roundSheetHTML() {
  const blind = playState.role === "guess";
  const card = LYN_WORDS[playState.wordIndex];
  const right = `<div class="play-head-right"><span class="play-clock" id="play-timer">${String(playState.timeLeft).padStart(2, "0")}</span><button class="play-close" data-action="play-close" aria-label="Tutup">${icon("x")}</button></div>`;
  const hero = blind
    ? `<div class="play-hero blind"><div class="play-blind"><span class="play-blind-mark">${icon("lock")}</span><strong>Kata disembunyikan</strong><p>${GAME_HOST} memberi petunjuk.</p></div></div>`
    : `<div class="play-hero"><div class="play-hero-top"><span>Kata rahasia</span></div><strong class="play-word">${card.word}</strong><p class="play-ban">Jangan sebut <b>${card.forbidden.join("</b>, <b>")}</b></p></div>`;
  return playFrame(`
      <div class="play-role"><span class="play-role-tag">${blind ? (playState.mode === "group" ? "Kamu & Kai menebak" : "Kamu menebak") : "Kamu memberi petunjuk"}</span><span class="play-score">${GAME_HOST} ${playState.scores[GAME_HOST]} · ${gameTeamLabel()} ${playState.scores[GAME_GUEST]}</span></div>
      ${hero}
      <div class="play-feed" id="play-feed">${playFeedHTML()}</div>
      <div class="play-compose"><input id="game-input" placeholder="${blind ? "Tulis tebakan…" : "Beri petunjuk…"}" autocomplete="off"><button data-action="game-send" aria-label="Kirim">${icon("send")}</button></div>
      ${playState.error ? `<p class="play-error">${esc(playState.error)}</p>` : ""}
      <div class="play-round-foot"><button class="play-link" data-action="game-skip">Lewati</button><span class="play-demo">${blind ? `Demo · jawab ${card.word.toLowerCase()}` : "Aria menebak"}</span></div>
  `, { kicker: `Ronde ${playState.round}/5`, label: "Lyn Kata", right });
}

function roundResultHTML() {
  const card = LYN_WORDS[playState.wordIndex];
  const result = playState.lastResult || { correct: false, scorer: GAME_GUEST };
  return playFrame(`
      <div class="play-result ${result.correct ? "good" : "bad"}">
        <span class="play-result-kicker">${result.correct ? `${result.scorer === GAME_HOST ? GAME_HOST : gameTeamLabel()} dapat 1 poin` : "Tidak ada poin"}</span>
        <strong>${card.word}</strong>
        <p>${GAME_HOST} ${playState.scores[GAME_HOST]} · ${gameTeamLabel()} ${playState.scores[GAME_GUEST]}</p>
      </div>
      <button class="play-start" data-action="play-next"><span>${playState.round >= 5 ? "Lihat hasil" : "Ronde berikutnya"}</span>${icon("chevron")}</button>
      <p class="play-note">${playState.round >= 5 ? "5 ronde selesai." : `Ronde ${playState.round + 1} · ${playState.role === "guess" ? "kamu memberi petunjuk" : "kamu menebak"}`}</p>
  `, { kicker: `Ronde ${playState.round}/5`, label: result.correct ? "Benar" : "Waktu habis" });
}

function resultSheetHTML() {
  const scores = playState.scores;
  const team = gameTeamLabel();
  const winner = scores[GAME_HOST] === scores[GAME_GUEST] ? "Seri" : `${scores[GAME_HOST] > scores[GAME_GUEST] ? GAME_HOST : team} menang`;
  return playFrame(`
      <div class="play-final">
        <span class="play-final-kicker">${winner}</span>
        <div class="play-final-score"><span>${GAME_HOST}<b>${scores[GAME_HOST]}</b></span><span>${team}<b>${scores[GAME_GUEST]}</b></span></div>
      </div>
      <button class="play-start" data-action="play-again"><span>Main lagi</span>${icon("chevron")}</button>
      <button class="play-link" data-action="play-close">Kembali ke chat</button>
  `, { kicker: "5 ronde", label: "Selesai" });
}

function renderPlaySheet() {
  const layer = document.getElementById("play-layer");
  if (!layer) return;
  layer.innerHTML = playSheetHTML();
  if (playState.stage === "round" && !playState.timerId) startTimer();
}

function openPlaySheet() {
  const layer = document.getElementById("play-layer");
  if (!layer) return;
  if (!playState.room) playState.stage = "setup";
  else if (playState.room.status === "open") playState.stage = playState.room.joined ? "lobby" : "join";
  else if (playState.room.status === "lobby") playState.stage = "lobby";
  else if (playState.room.status === "playing") playState.stage = playState.stage === "round-result" ? "round-result" : "round";
  else playState.stage = "result";
  playState.open = true;
  renderPlaySheet();
  layer.hidden = false;
  requestAnimationFrame(() => layer.classList.add("open"));
}

function openJoinRoom(roomId) {
  const layer = document.getElementById("play-layer");
  const room = playState.room;
  if (!layer || !room || room.id !== roomId) return;
  if (room.status === "open") playState.stage = room.joined ? "lobby" : "join";
  else if (room.status === "lobby") playState.stage = "lobby";
  else if (room.status === "playing") playState.stage = playState.stage === "round-result" ? "round-result" : "round";
  else playState.stage = "result";
  playState.open = true;
  renderPlaySheet();
  layer.hidden = false;
  requestAnimationFrame(() => layer.classList.add("open"));
}

function closePlaySheet() {
  const layer = document.getElementById("play-layer");
  stopTimer();
  if (!layer) return;
  playState.open = false;
  layer.classList.remove("open");
  setTimeout(() => {
    if (!playState.open) {
      layer.hidden = true;
      layer.innerHTML = "";
    }
  }, 220);
}

function startChatGame() {
  if (!state.activeConv) return;
  clearGameTimers();
  playState.scores = { [GAME_HOST]: 0, [GAME_GUEST]: 0 };
  const room = { id: `room${Date.now()}`, host: GAME_HOST, guest: GAME_GUEST, mode: playState.mode, status: "open", joined: false, round: 1, scores: playState.scores };
  playState.room = room;
  playState.round = 1;
  playState.wordIndex = 0;
  playState.role = "guess";
  playState.timeLeft = 60;
  playState.feed = [];
  playState.error = "";
  playState.lastResult = null;
  const message = { id: `g${Date.now()}`, game: "lyn-kata", roomId: room.id, mode: playState.mode, status: "open", created_at: new Date().toISOString(), accountId: "me", receipt: "sent" };
  state.messages[state.activeConv] = [...(state.messages[state.activeConv] || []), message];
  closePlaySheet();
  render();
  screenEl.scrollTop = screenEl.scrollHeight;
  toast("Room dibuat. Tunggu pemain gabung.");
}

function joinRoom() {
  if (!playState.room) return;
  playState.room.joined = true;
  playState.room.status = "lobby";
  addGameSystem(`${GAME_GUEST} bergabung ke Lyn Kata`);
  playState.stage = "lobby";
  playState.error = "";
  render();
  renderPlaySheet();
  toast("Kamu bergabung");
}

function readyGame() {
  if (!playState.room) return;
  playState.room.status = "playing";
  playState.room.joined = true;
  playState.room.round = 1;
  playState.scores = { [GAME_HOST]: 0, [GAME_GUEST]: 0 };
  playState.room.scores = playState.scores;
  playState.round = 1;
  playState.wordIndex = 0;
  playState.role = "guess";
  playState.timeLeft = 60;
  playState.feed = [{ system: true, text: `Ronde 1 · ${GAME_HOST} memberi petunjuk` }];
  playState.error = "";
  playState.lastResult = null;
  playState.stage = "round";
  addGameSystem("Ronde 1 dimulai");
  render();
  renderPlaySheet();
}

function clearGameTimers() {
  if (playState.timerId) {
    clearInterval(playState.timerId);
    playState.timerId = null;
  }
  if (playState.simTimer) {
    clearTimeout(playState.simTimer);
    playState.simTimer = null;
  }
}

function startTimer() {
  clearGameTimers();
  if (playState.stage !== "round") return;
  const paint = () => {
    const el = document.getElementById("play-timer");
    if (el) el.textContent = String(Math.max(0, playState.timeLeft)).padStart(2, "0");
  };
  paint();
  playState.timerId = setInterval(() => {
    playState.timeLeft -= 1;
    paint();
    if (playState.timeLeft <= 0) endRound(false);
  }, 1000);
}

function stopTimer() {
  clearGameTimers();
}

function normalizeText(value) {
  return String(value || "").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^a-z0-9]/g, "");
}

function sendGameInput() {
  if (playState.stage !== "round") return;
  const input = document.getElementById("game-input");
  const value = (input?.value || "").trim();
  if (!value) return;
  const card = LYN_WORDS[playState.wordIndex];
  if (playState.role === "clue") {
    if (normalizeText(value).includes(normalizeText(card.word))) {
      playState.error = "Jangan sebut kata rahasianya.";
      renderPlaySheet();
      return;
    }
    const banned = card.forbidden.find((word) => normalizeText(value).includes(normalizeText(word)));
    if (banned) {
      playState.error = `Jangan sebut “${banned}”.`;
      renderPlaySheet();
      return;
    }
    playState.error = "";
    playState.feed = [...playState.feed, { from: GAME_GUEST, text: value }];
    renderPlaySheet();
    clearGameTimers();
    startTimer();
    playState.simTimer = setTimeout(() => {
      if (playState.stage !== "round") return;
      playState.feed = [...playState.feed, { from: GAME_HOST, text: `${card.word}?` }];
      endRound(true);
    }, 900);
  } else {
    playState.feed = [...playState.feed, { from: GAME_GUEST, text: value }];
    if (normalizeText(value) === normalizeText(card.word)) {
      endRound(true);
    } else {
      playState.error = "Belum. Coba lagi.";
      renderPlaySheet();
    }
  }
}

function endRound(correct) {
  if (playState.stage !== "round") return;
  stopTimer();
  const card = LYN_WORDS[playState.wordIndex];
  const scorer = playState.role === "guess" ? GAME_GUEST : GAME_HOST;
  if (correct) playState.scores[scorer] += 1;
  playState.lastResult = { correct, scorer };
  playState.stage = "round-result";
  if (playState.room) playState.room.round = playState.round;
  addGameSystem(correct ? `${scorer === GAME_HOST ? GAME_HOST : gameTeamLabel()} menebak ${card.word}` : `Waktu habis · ${card.word}`);
  render();
  renderPlaySheet();
}

function nextRound() {
  if (playState.stage !== "round-result") return;
  if (playState.round >= 5) {
    playState.stage = "result";
    if (playState.room) playState.room.status = "finished";
    addGameSystem(`Selesai · ${GAME_HOST} ${playState.scores[GAME_HOST]} – ${GAME_GUEST} ${playState.scores[GAME_GUEST]}`);
    render();
    renderPlaySheet();
    return;
  }
  playState.round += 1;
  playState.wordIndex = (playState.wordIndex + 1) % LYN_WORDS.length;
  playState.role = playState.role === "guess" ? "clue" : "guess";
  playState.timeLeft = 60;
  playState.error = "";
  playState.lastResult = null;
  playState.feed = [{ system: true, text: `Ronde ${playState.round} · ${playState.role === "guess" ? `${GAME_HOST} memberi petunjuk` : "Kamu memberi petunjuk"}` }];
  playState.stage = "round";
  if (playState.room) playState.room.round = playState.round;
  render();
  renderPlaySheet();
}

function playAgain() {
  if (!playState.room) return;
  playState.room.status = "lobby";
  playState.room.round = 1;
  playState.room.joined = true;
  playState.scores = { [GAME_HOST]: 0, [GAME_GUEST]: 0 };
  playState.room.scores = playState.scores;
  playState.round = 1;
  playState.wordIndex = 0;
  playState.role = "guess";
  playState.timeLeft = 60;
  playState.feed = [];
  playState.error = "";
  playState.lastResult = null;
  playState.stage = "lobby";
  render();
  renderPlaySheet();
}

function closeLightbox() {
  const box = document.getElementById("lightbox");
  if (box) box.hidden = true;
}

/* ---------------------------------------------------------------- events */
document.addEventListener("click", (event) => {
  const el = event.target.closest("[data-action]");
  if (!el) return;
  const raw = el.dataset.action;
  const split = raw.indexOf(":");
  const action = split === -1 ? raw : raw.slice(0, split);
  const arg = split === -1 ? "" : raw.slice(split + 1);
  switch (action) {
    case "go":
      if (arg === "messages") state.folder = "primary";
      go(arg);
      break;
    case "back":
      go(state.back || "home");
      break;
    case "login":
      signIn();
      break;
    case "auth-mode":
      state.authMode = arg;
      render();
      break;
    case "edit-profile":
      state.editName = state.me.displayName;
      state.editBio = state.me.note;
      go("edit-profile");
      break;
    case "save-profile":
      state.me = { ...state.me, displayName: state.editName.trim() || state.me.username, note: state.editBio.trim() };
      state.back = "profile";
      go("profile");
      toast("Profile updated");
      break;
    case "tab":
      state.tab = arg;
      render();
      break;
    case "open-post":
      state.activePost = arg;
      go("post");
      break;
    case "ptab":
      state.profileTab = arg;
      render();
      break;
    case "notif-filter":
      state.notifFilter = arg;
      render();
      break;
    case "mark-read":
      state.notifications = state.notifications.map((n) => ({ ...n, unread: false }));
      render();
      toast("All caught up");
      break;
    case "send-comment":
      sendComment();
      break;
    case "like":
      state.liked.has(arg) ? state.liked.delete(arg) : state.liked.add(arg);
      render();
      break;
    case "bookmark":
      state.bookmarked.has(arg) ? state.bookmarked.delete(arg) : state.bookmarked.add(arg);
      render();
      break;
    case "follow": {
      const following = state.following.has(arg);
      following ? state.following.delete(arg) : state.following.add(arg);
      render();
      toast(following ? `Unfollowed @${arg}` : `Following @${arg}`);
      break;
    }
    case "folder":
      state.folder = arg;
      render();
      break;
    case "conv": {
      state.activeConv = arg;
      state.conversations = state.conversations.map((c) => (c.id === arg ? { ...c, unread: false, unreadCount: 0 } : c));
      state.screen = "chat";
      state.back = "messages";
      render();
      break;
    }
    case "view-image":
      openLightbox(arg);
      break;
    case "close-viewer":
      closeLightbox();
      break;
    case "send":
      sendMessage();
      break;
    case "chat-image":
      sendChatImage();
      break;
    case "play-preview":
      state.activeConv = "c1";
      state.screen = "chat";
      state.back = "messages";
      if (!playState.room) playState.stage = "setup";
      render();
      openPlaySheet();
      break;
    case "play-sheet":
      openPlaySheet();
      break;
    case "play-join":
      openJoinRoom(arg);
      break;
    case "play-join-room":
      joinRoom();
      break;
    case "play-ready":
      readyGame();
      break;
    case "game-send":
      sendGameInput();
      break;
    case "game-skip":
      endRound(false);
      break;
    case "play-next":
      nextRound();
      break;
    case "play-again":
      playAgain();
      break;
    case "play-close":
      closePlaySheet();
      break;
    case "play-mode":
      playState.mode = arg;
      renderPlaySheet();
      break;
    case "play-start":
      startChatGame();
      break;
    case "media":
      state.mediaIndex = Number(arg);
      render();
      break;
    case "audience":
      state.audience = arg;
      render();
      break;
    case "toggle": {
      state.toggles[arg] = !state.toggles[arg];
      render();
      toast(`${arg} ${state.toggles[arg] ? "enabled" : "disabled"}`);
      break;
    }
    case "theme":
      state.theme = arg;
      localStorage.setItem("lyndex-theme", arg);
      render();
      break;
    case "publish":
      publish();
      break;
    case "open-url":
      if (arg) window.open(arg, "_blank", "noopener");
      break;
    case "toast":
      toast(arg);
      break;
    default:
      break;
  }
});

document.addEventListener("input", (event) => {
  if (event.target.id === "explore-search") {
    state.search = event.target.value;
    render();
    const input = document.getElementById("explore-search");
    if (input) {
      input.focus();
      input.setSelectionRange(input.value.length, input.value.length);
    }
  } else if (event.target.id === "caption") {
    state.caption = event.target.value;
    const count = document.getElementById("count");
    if (count) count.textContent = `${state.caption.length} / 500`;
  } else if (event.target.id === "edit-name") {
    state.editName = event.target.value;
  } else if (event.target.id === "edit-bio") {
    state.editBio = event.target.value;
  } else if (event.target.id === "alt") {
    state.alt = event.target.value;
  }
});

document.addEventListener("keydown", (event) => {
  if (event.key === "Escape" && playState.open) {
    closePlaySheet();
    return;
  }
  if (event.key === "Enter" && event.target.id === "chat-input") {
    event.preventDefault();
    sendMessage();
  }
  if (event.key === "Enter" && event.target.id === "game-input") {
    event.preventDefault();
    sendGameInput();
  }
  if (event.key === "Enter" && event.target.id === "comment-input") {
    event.preventDefault();
    sendComment();
  }
  if (event.key === "Enter" && ["login-user", "login-pass", "register-user", "register-name", "register-email", "register-pass"].includes(event.target.id)) {
    event.preventDefault();
    signIn();
  }
});

screenEl.addEventListener("dblclick", (event) => {
  const media = event.target.closest(".media[data-post]");
  if (!media) return;
  const id = media.dataset.post;
  if (!state.liked.has(id)) state.liked.add(id);
  render();
  const fresh = screenEl.querySelector(`.media[data-post="${id}"]`);
  if (fresh) {
    const burst = document.createElement("div");
    burst.className = "heart-burst";
    burst.innerHTML = icon("heartFilled");
    fresh.appendChild(burst);
    setTimeout(() => burst.remove(), 850);
  }
});

/* ------------------------------------------------------------------ init */
document.getElementById("clock").textContent = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
render();

if (new URLSearchParams(location.search).get("demo") === "game") {
  state.screen = "chat";
  state.activeConv = "c1";
  state.back = "messages";
  startChatGame();
  openPlaySheet();
}
