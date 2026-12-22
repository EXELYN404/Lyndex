// ActivityPub helpers: mentions, hashtags and Note to Post mapping.
// module lyndex.activitypub

import { text, arr, htmlToText, unique } from "./lyn_rt.mjs";

export function normalizeHandle(handle) {
  return text(handle).trim().replace(/^@+/, "").toLowerCase()
}

export function extractMentions(body) {
  let value = text(body)
  let re = /(?:^|[^\w])@([a-z0-9_]+(?:@[a-z0-9.-]+)?)/gi
  let out = []
  let match = re.exec(value)
  while (match !== null) {
    out.push(normalizeHandle(match[1]))
    match = re.exec(value)
  }
  return unique(out)
}

export function extractHashtags(body) {
  let value = text(body)
  let re = /#([A-Za-z0-9_]+)/g
  let out = []
  let match = re.exec(value)
  while (match !== null) {
    out.push(match[1].toLowerCase())
    match = re.exec(value)
  }
  return unique(out)
}

export function actorUrl(domain, username) {
  let host = text(domain).replace(/^https?:\/\//, "").replace(/\/+$/, "")
  return "https://" + host + "/users/" + normalizeHandle(username)
}

export function isActivityPubNote(raw) {
  let kind = text(raw && raw.type)
  return kind === "Note" || kind === "Article" || kind === "Question"
}

export function attributedToId(raw) {
  let actor = raw && raw.attributedTo
  if (typeof actor === "string") return text(actor)
  return text(actor && (actor.id || actor.url))
}

export function attachmentUrl(raw) {
  let list = arr(raw && raw.attachment)
  if (!list.length) return ""
  let first = list[0] ?? {}
  if (typeof first === "string") return text(first)
  return text(first.url || first.href)
}

export function activityPubNoteToPost(raw) {
  let source = raw ?? {}
  let actorId = attributedToId(source)
  let handle = actorId.split("/").filter((part) => part.length > 0).pop() ?? ""
  return {
    id: text(source.id || source.url),
    createdAt: text(source.published),
    content: htmlToText(text(source.content)),
    account: {
      id: actorId,
      username: handle,
      displayName: handle,
      avatar: text(source.icon && source.icon.url),
      note: "",
      followers: 0,
      following: 0,
      bot: false
    },
    media: attachmentUrl(source) ? [{
      id: text(source.id) + "-media",
      type: "image",
      url: attachmentUrl(source),
      previewUrl: attachmentUrl(source),
      description: text(source.summary),
      width: 0,
      height: 0
    }] : [],
    likes: 0,
    reblogs: 0,
    replies: 0,
    sensitive: source.sensitive === true,
    spoilerText: text(source.summary),
    url: text(source.url || source.id),
    visibility: "public",
    application: "activitypub"
  }
}
