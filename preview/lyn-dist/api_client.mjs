// Pure request building and response classification for the Lyndex API client.
// module lyndex.api_client

import { text, num } from "./lyn_rt.mjs";

export function buildUrl(baseUrl, path, params) {
  let base = text(baseUrl).replace(/\/+$/, "")
  let route = text(path)
  let url = base + (route.startsWith("/") ? route : "/" + route)
  let query = []
  let entries = Object.entries(params ?? {})
  for (const entry of entries) {
    let key = entry[0]
    let value = entry[1]
    if (value !== null && value !== undefined && value !== "") {
      query.push(encodeURIComponent(key) + "=" + encodeURIComponent(String(value)))
    }
  }
  let separator = url.includes("?") ? "&" : "?"
  return query.length ? url + separator + query.join("&") : url
}

export function buildHeaders(token, accept) {
  let headers = {
    "Accept": text(accept, "application/json"),
    "Content-Type": "application/json"
  }
  let value = text(token)
  if (value.length > 0) {
    headers["Authorization"] = "Bearer " + value
  }
  return headers
}

export function parseLinkHeader(header) {
  let value = text(header)
  let re = new RegExp("<([^>]+)>;\\s*rel=\"([^\"]+)\"", "g")
  let out = { next: "", prev: "", first: "", last: "" }
  let match = re.exec(value)
  while (match !== null) {
    let rel = match[2]
    if (out[rel] !== undefined) out[rel] = match[1]
    match = re.exec(value)
  }
  return out
}

export function nextPageFromLink(header) {
  return text(parseLinkHeader(header).next)
}

export function classifyStatus(status) {
  let code = num(status)
  if (code >= 200 && code < 300) return "ok"
  if (code === 401 || code === 403) return "auth"
  if (code === 404) return "missing"
  if (code === 429) return "rate-limit"
  if (code >= 500) return "server"
  if (code >= 400) return "client"
  return "unknown"
}

export function isRetryable(status) {
  let kind = classifyStatus(status)
  return kind === "rate-limit" || kind === "server"
}

export function buildTimelineRequest(baseUrl, kind, token, limit) {
  let routes = {
    home: "/api/v1/timelines/home",
    local: "/api/v1/timelines/public?local=true",
    global: "/api/v1/timelines/public"
  }
  let route = routes[text(kind, "home")] ?? routes.home
  return {
    url: buildUrl(baseUrl, route, { limit: num(limit, 20) }),
    headers: buildHeaders(token, "application/json")
  }
}

export function buildDmRequest(baseUrl, token) {
  return {
    url: buildUrl(baseUrl, "/api/v1/conversations", {}),
    headers: buildHeaders(token, "application/json")
  }
}

export function parseApiError(raw) {
  let source = raw ?? {}
  let message = text(source.error || source.message)
  return message.length ? message : "Request failed"
}
