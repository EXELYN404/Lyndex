// Lyn runtime helpers shared by compiled Lyndex core modules.

export function text(value, fallback = "") {
  if (typeof value === "string") return value;
  if (value === null || value === undefined) return fallback;
  return String(value);
}

export function num(value, fallback = 0) {
  const n = Number(value);
  return Number.isFinite(n) ? n : fallback;
}

export function bool(value, fallback = false) {
  return typeof value === "boolean" ? value : fallback;
}

export function arr(value) {
  return Array.isArray(value) ? value : [];
}

const ENTITIES = {
  amp: "&", lt: "<", gt: ">", quot: '"', apos: "'", nbsp: " ",
};

export function htmlToText(html) {
  return text(html)
    .replace(/<br\s*\/?>/gi, "\n")
    .replace(/<\/p>/gi, "\n")
    .replace(/<[^>]+>/g, "")
    .replace(/&(#x?[0-9a-f]+|[a-z]+);/gi, (match, code) => {
      if (code[0] === "#") {
        const hex = code[1] === "x" || code[1] === "X";
        const point = parseInt(code.slice(hex ? 2 : 1), hex ? 16 : 10);
        return Number.isFinite(point) ? String.fromCodePoint(point) : match;
      }
      return ENTITIES[code.toLowerCase()] ?? match;
    })
    .replace(/[ \t]+\n/g, "\n")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

export function parseJson(source) {
  try {
    return JSON.parse(source);
  } catch {
    return null;
  }
}

export function hashString(input) {
  let hash = 0x811c9dc5;
  const value = text(input);
  for (let i = 0; i < value.length; i += 1) {
    hash ^= value.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(16).padStart(8, "0");
}

export function slug(input) {
  return text(input)
    .toLowerCase()
    .normalize("NFKD")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "")
    .slice(0, 64);
}

export function clamp(value, min, max) {
  return Math.min(max, Math.max(min, num(value)));
}

export function unique(values) {
  return Array.from(new Set(arr(values)));
}

export function groupBy(values, keyFn) {
  const out = {};
  for (const value of arr(values)) {
    const key = text(keyFn(value));
    if (!out[key]) out[key] = [];
    out[key].push(value);
  }
  return out;
}

export function sortByDesc(values, keyFn) {
  return arr(values).slice().sort((a, b) => {
    const left = keyFn(a);
    const right = keyFn(b);
    if (left < right) return 1;
    if (left > right) return -1;
    return 0;
  });
}

export function formatCount(value) {
  const n = num(value);
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
  if (n >= 1_000) return `${(n / 1_000).toFixed(1)}K`;
  return String(n);
}
