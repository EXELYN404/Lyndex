// Deterministic cache keys and an LRU timeline cache.
// module lyndex.cache

import { text, num, hashString } from "./lyn_rt.mjs";

export function cacheKey(kind, params) {
  return text(kind) + ":" + hashString(JSON.stringify(params ?? {}))
}

export function createTimelineCache(limit) {
  let max = num(limit, 40)
  let store = new Map()
  let order = []

  let touch = (key) => {
    let index = order.indexOf(key)
    if (index >= 0) order.splice(index, 1)
    order.push(key)
  }

  let prune = () => {
    while (order.length > max) {
      let oldest = order.shift()
      store.delete(oldest)
    }
  }

  let get = (key) => {
    let id = text(key)
    if (!store.has(id)) return null
    touch(id)
    return store.get(id)
  }

  let put = (key, value) => {
    let id = text(key)
    store.set(id, value)
    touch(id)
    prune()
    return value
  }

  let invalidate = (key) => {
    let id = text(key)
    store.delete(id)
    let index = order.indexOf(id)
    if (index >= 0) order.splice(index, 1)
  }

  let clear = () => {
    store.clear()
    order.length = 0
  }

  return {
    get: get,
    put: put,
    invalidate: invalidate,
    clear: clear,
    size: () => store.size,
    keys: () => order.slice()
  }
}
