// Direct message helpers migrated to Lyn.
// module lyndex.direct_messages

import { text, arr, sortByDesc } from "./lyn_rt.mjs";

export function conversationTitle(conversation) {
  let accounts = arr(conversation && conversation.accounts)
  if (!accounts.length) return "Unknown"
  let first = accounts[0] ?? {}
  return text(first.displayName, text(first.username, "Unknown"))
}

export function messagePreview(conversation) {
  let preview = text(conversation && conversation.lastMessage)
  return preview.length > 80 ? preview.slice(0, 77) + "..." : preview
}

export function sortConversations(list) {
  return sortByDesc(arr(list), (conversation) => text(conversation.updatedAt))
}

export function filterFolder(list, folder) {
  let key = text(folder, "primary")
  if (key === "all") return arr(list)
  return arr(list).filter((conversation) => text(conversation.folder, "primary") === key)
}

export function unreadTotal(list) {
  let total = 0
  for (const conversation of arr(list)) {
    if (conversation.unread) total += 1
  }
  return total
}

export function unreadCountFor(list, folder) {
  return unreadTotal(filterFolder(list, folder))
}

export function mergeMessage(conversation, message) {
  let next = Object.assign({}, conversation ?? {})
  next.lastMessage = text(message && message.content)
  next.updatedAt = text(message && message.createdAt, text(next.updatedAt))
  next.unread = false
  return next
}
