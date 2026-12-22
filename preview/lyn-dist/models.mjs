// Lyndex core models and JSON mapping.
// module lyndex.models

import { text, num, bool, arr, htmlToText } from "./lyn_rt.mjs";

/** @typedef {Object} Account */

/** @typedef {Object} Media */

/** @typedef {Object} Post */

/** @typedef {Object} Conversation */

/** @typedef {Object} Message */

export function accountFromJson(raw) {
  let source = raw ?? {}
  return {
    id: text(source.id),
    username: text(source.username, text(source.acct)),
    displayName: text(source.display_name, text(source.username, text(source.acct))),
    avatar: text(source.avatar),
    note: htmlToText(text(source.note)),
    followers: num(source.followers_count),
    following: num(source.following_count),
    bot: bool(source.bot)
  }
}

export function mediaFromJson(raw) {
  let source = raw ?? {}
  return {
    id: text(source.id),
    type: text(source.type, "image"),
    url: text(source.url),
    previewUrl: text(source.preview_url, text(source.url)),
    description: text(source.description),
    width: num(source.meta && source.meta.original && source.meta.original.width),
    height: num(source.meta && source.meta.original && source.meta.original.height)
  }
}

export function postFromJson(raw) {
  let source = raw ?? {}
  return {
    id: text(source.id),
    createdAt: text(source.created_at),
    content: htmlToText(text(source.content)),
    account: accountFromJson(source.account),
    media: arr(source.media_attachments).map(mediaFromJson),
    likes: num(source.favourites_count),
    reblogs: num(source.reblogs_count),
    replies: num(source.replies_count),
    sensitive: bool(source.sensitive),
    spoilerText: text(source.spoiler_text),
    url: text(source.url),
    visibility: text(source.visibility, "public"),
    application: text(source.application && source.application.name)
  }
}

export function timelinePageFromJson(raw) {
  let list = Array.isArray(raw) ? raw : arr(raw && raw.data)
  return {
    posts: list.map(postFromJson),
    next: text(raw && raw.next)
  }
}

export function conversationFromJson(raw) {
  let source = raw ?? {}
  let last = source.last_status ?? {}
  return {
    id: text(source.id),
    unread: bool(source.unread),
    accounts: arr(source.accounts).map(accountFromJson),
    lastMessage: htmlToText(text(last.content)),
    updatedAt: text(last.created_at, text(source.updated_at)),
    folder: text(source.folder, "primary")
  }
}

export function messageFromJson(raw) {
  let source = raw ?? {}
  return {
    id: text(source.id),
    content: htmlToText(text(source.content)),
    createdAt: text(source.created_at),
    accountId: text(source.account && source.account.id),
    sensitive: bool(source.sensitive)
  }
}
