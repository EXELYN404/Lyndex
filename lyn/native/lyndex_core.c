#include "lyndex_core.h"
#include "lyndex_json.h"

#include <ctype.h>
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static char *empty_string(void) {
    char *value = (char *)malloc(1);
    if (!value) abort();
    value[0] = '\0';
    return value;
}

static char *duplicate(const char *value) {
    size_t length = strlen(value ? value : "");
    char *copy = (char *)malloc(length + 1);
    if (!copy) abort();
    memcpy(copy, value ? value : "", length + 1);
    return copy;
}

static int is_present(const JVal *value) {
    return value && value->type != J_NULL;
}

static char *text_chain2(const JVal *first, const JVal *second, const char *fallback) {
    if (is_present(first)) return json_text(first, fallback);
    if (is_present(second)) return json_text(second, fallback);
    return duplicate(fallback);
}

static char *text_chain3(const JVal *first, const JVal *second, const JVal *third, const char *fallback) {
    if (is_present(first)) return json_text(first, fallback);
    if (is_present(second)) return json_text(second, fallback);
    if (is_present(third)) return json_text(third, fallback);
    return duplicate(fallback);
}

static JVal *object_or_empty(const JVal *value) {
    if (value && value->type == J_OBJ) return (JVal *)value;
    return json_new_object();
}

static JVal *object_path(const JVal *value, const char *first, const char *second) {
    JVal *a = json_object_get(value, first);
    if (!a || a->type != J_OBJ) return NULL;
    return json_object_get(a, second);
}

static JVal *string_value(const JVal *value, const char *fallback) {
    char *text = json_text(value, fallback);
    JVal *result = json_new_string(text);
    free(text);
    return result;
}

static JVal *string_owned(char *text) {
    JVal *result = json_new_string(text);
    free(text);
    return result;
}

static JVal *html_value(const JVal *value) {
    char *raw = json_text(value, "");
    char *text = lyndex_html_to_text(raw);
    free(raw);
    return string_owned(text);
}

static JVal *map_account(const JVal *raw) {
    JVal *source = object_or_empty(raw);
    JVal *result = json_new_object();

    JVal *username = json_object_get(source, "username");
    JVal *acct = json_object_get(source, "acct");
    char *username_text = text_chain2(username, acct, "");

    json_object_set(result, "id", string_value(json_object_get(source, "id"), ""));
    json_object_set(result, "username", string_owned(username_text));
    json_object_set(result, "displayName", string_owned(
        text_chain3(json_object_get(source, "display_name"), username, acct, "")
    ));
    json_object_set(result, "avatar", string_value(json_object_get(source, "avatar"), ""));
    json_object_set(result, "note", html_value(json_object_get(source, "note")));
    json_object_set(result, "followers", json_new_number(
        json_number(json_object_get(source, "followers_count"), 0)
    ));
    json_object_set(result, "following", json_new_number(
        json_number(json_object_get(source, "following_count"), 0)
    ));
    json_object_set(result, "bot", json_new_bool(json_bool(json_object_get(source, "bot"), 0)));

    if (source != raw) json_free(source);
    return result;
}

static JVal *map_media(const JVal *raw) {
    JVal *source = object_or_empty(raw);
    JVal *result = json_new_object();

    json_object_set(result, "id", string_value(json_object_get(source, "id"), ""));
    json_object_set(result, "type", string_value(json_object_get(source, "type"), "image"));
    json_object_set(result, "url", string_value(json_object_get(source, "url"), ""));

    JVal *preview = json_object_get(source, "preview_url");
    JVal *url = json_object_get(source, "url");
    json_object_set(result, "previewUrl", string_owned(text_chain2(preview, url, "")));
    json_object_set(result, "description", string_value(json_object_get(source, "description"), ""));

    JVal *original = object_path(source, "meta", "original");
    json_object_set(result, "width", json_new_number(json_number(json_object_get(original, "width"), 0)));
    json_object_set(result, "height", json_new_number(json_number(json_object_get(original, "height"), 0)));

    if (source != raw) json_free(source);
    return result;
}

static JVal *map_post(const JVal *raw) {
    JVal *source = object_or_empty(raw);
    JVal *result = json_new_object();

    json_object_set(result, "id", string_value(json_object_get(source, "id"), ""));
    json_object_set(result, "createdAt", string_value(json_object_get(source, "created_at"), ""));
    json_object_set(result, "content", html_value(json_object_get(source, "content")));
    json_object_set(result, "account", map_account(json_object_get(source, "account")));

    JVal *media = json_new_array();
    JVal *attachments = json_object_get(source, "media_attachments");
    if (attachments && attachments->type == J_ARR) {
        for (size_t i = 0; i < attachments->as.array.length; i++) {
            json_array_push(media, map_media(attachments->as.array.items[i]));
        }
    }
    json_object_set(result, "media", media);

    json_object_set(result, "likes", json_new_number(
        json_number(json_object_get(source, "favourites_count"), 0)
    ));
    json_object_set(result, "reblogs", json_new_number(
        json_number(json_object_get(source, "reblogs_count"), 0)
    ));
    json_object_set(result, "replies", json_new_number(
        json_number(json_object_get(source, "replies_count"), 0)
    ));
    json_object_set(result, "sensitive", json_new_bool(
        json_bool(json_object_get(source, "sensitive"), 0)
    ));
    json_object_set(result, "spoilerText", string_value(json_object_get(source, "spoiler_text"), ""));
    json_object_set(result, "url", string_value(json_object_get(source, "url"), ""));
    json_object_set(result, "visibility", string_value(json_object_get(source, "visibility"), "public"));
    json_object_set(result, "application", string_value(object_path(source, "application", "name"), ""));

    if (source != raw) json_free(source);
    return result;
}

char *lyndex_parse_timeline(const char *json) {
    JVal *raw = json_parse(json ? json : "");
    JVal *posts = json_new_array();
    char *next = empty_string();

    if (raw && raw->type == J_ARR) {
        for (size_t i = 0; i < raw->as.array.length; i++) {
            json_array_push(posts, map_post(raw->as.array.items[i]));
        }
    } else if (raw && raw->type == J_OBJ) {
        JVal *data = json_object_get(raw, "data");
        if (data && data->type == J_ARR) {
            for (size_t i = 0; i < data->as.array.length; i++) {
                json_array_push(posts, map_post(data->as.array.items[i]));
            }
        }
        free(next);
        next = json_text(json_object_get(raw, "next"), "");
    }

    JVal *result = json_new_object();
    json_object_set(result, "posts", posts);
    json_object_set(result, "next", string_owned(next));

    StrBuf buffer;
    sb_init(&buffer);
    json_write(&buffer, result);
    char *output = sb_take(&buffer);
    json_free(result);
    json_free(raw);
    return output;
}

/* ------------------------------------------------------------------ */
/* FNV-1a over UTF-16 code units, matching the Lyn runtime            */
/* ------------------------------------------------------------------ */

static uint32_t next_codepoint(const unsigned char **cursor) {
    const unsigned char *p = *cursor;
    uint32_t codepoint;
    if (p[0] < 0x80) {
        codepoint = p[0];
        *cursor = p + 1;
    } else if ((p[0] & 0xe0) == 0xc0 && p[1]) {
        codepoint = ((uint32_t)(p[0] & 0x1f) << 6) | (uint32_t)(p[1] & 0x3f);
        *cursor = p + 2;
    } else if ((p[0] & 0xf0) == 0xe0 && p[1] && p[2]) {
        codepoint = ((uint32_t)(p[0] & 0x0f) << 12) |
                    ((uint32_t)(p[1] & 0x3f) << 6) |
                    (uint32_t)(p[2] & 0x3f);
        *cursor = p + 3;
    } else if ((p[0] & 0xf8) == 0xf0 && p[1] && p[2] && p[3]) {
        codepoint = ((uint32_t)(p[0] & 0x07) << 18) |
                    ((uint32_t)(p[1] & 0x3f) << 12) |
                    ((uint32_t)(p[2] & 0x3f) << 6) |
                    (uint32_t)(p[3] & 0x3f);
        *cursor = p + 4;
    } else {
        codepoint = 0xfffd;
        *cursor = p + 1;
    }
    return codepoint;
}

static void hash_code_unit(uint32_t *hash, uint32_t unit) {
    *hash ^= unit;
    *hash *= 0x01000193u;
}

static char *hash_string(const char *value) {
    uint32_t hash = 0x811c9dc5u;
    const unsigned char *cursor = (const unsigned char *)(value ? value : "");
    while (*cursor) {
        uint32_t codepoint = next_codepoint(&cursor);
        if (codepoint <= 0xffff) {
            hash_code_unit(&hash, codepoint);
        } else {
            codepoint -= 0x10000;
            hash_code_unit(&hash, 0xd800 + (codepoint >> 10));
            hash_code_unit(&hash, 0xdc00 + (codepoint & 0x3ff));
        }
    }
    char output[16];
    snprintf(output, sizeof(output), "%08x", hash);
    return duplicate(output);
}

char *lyndex_cache_key(const char *kind, const char *params_json) {
    JVal *params = json_parse(params_json ? params_json : "{}");
    if (!params || params->type == J_NULL) {
        json_free(params);
        params = json_new_object();
    }

    StrBuf buffer;
    sb_init(&buffer);
    json_write(&buffer, params);
    char *serialized = sb_take(&buffer);
    char *hash = hash_string(serialized);

    size_t length = strlen(kind ? kind : "") + strlen(hash) + 2;
    char *result = (char *)malloc(length);
    if (!result) abort();
    snprintf(result, length, "%s:%s", kind ? kind : "", hash);

    free(hash);
    free(serialized);
    json_free(params);
    return result;
}

char *lyndex_conversation_title(const char *conversation_json) {
    JVal *conversation = json_parse(conversation_json ? conversation_json : "{}");
    if (!conversation) return duplicate("Unknown");

    JVal *accounts = json_object_get(conversation, "accounts");
    if (!accounts || accounts->type != J_ARR || accounts->as.array.length == 0) {
        json_free(conversation);
        return duplicate("Unknown");
    }

    JVal *first = accounts->as.array.items[0];
    char *title = text_chain2(
        json_object_get(first, "displayName"),
        json_object_get(first, "username"),
        "Unknown"
    );
    json_free(conversation);
    return title;
}

/* ------------------------------------------------------------------ */
/* Mention and hashtag extraction                                     */
/* ------------------------------------------------------------------ */

static int is_word_char(char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
           (c >= '0' && c <= '9') || c == '_';
}

static int is_domain_char(char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
           (c >= '0' && c <= '9') || c == '.' || c == '-';
}

static void push_unique(JVal *array, const char *value) {
    for (size_t i = 0; i < array->as.array.length; i++) {
        if (strcmp(array->as.array.items[i]->as.string, value) == 0) return;
    }
    json_array_push(array, json_new_string(value));
}

static char *normalize_handle(const char *start, size_t length) {
    while (length && *start == '@') {
        start++;
        length--;
    }
    while (length && isspace((unsigned char)start[length - 1])) length--;
    char *value = (char *)malloc(length + 1);
    if (!value) abort();
    for (size_t i = 0; i < length; i++) {
        char c = start[i];
        if (c >= 'A' && c <= 'Z') c = (char)(c - 'A' + 'a');
        value[i] = c;
    }
    value[length] = '\0';
    return value;
}

char *lyndex_extract_mentions(const char *body) {
    const char *source = body ? body : "";
    JVal *result = json_new_array();
    size_t length = strlen(source);

    for (size_t i = 0; i < length; i++) {
        if (source[i] != '@') continue;
        if (i > 0 && is_word_char(source[i - 1])) continue;

        size_t cursor = i + 1;
        size_t local_start = cursor;
        while (cursor < length && is_word_char(source[cursor])) cursor++;
        if (cursor == local_start) continue;

        size_t end = cursor;
        if (cursor < length && source[cursor] == '@') {
            size_t domain_start = cursor + 1;
            size_t domain_cursor = domain_start;
            while (domain_cursor < length && is_domain_char(source[domain_cursor])) domain_cursor++;
            if (domain_cursor > domain_start) end = domain_cursor;
        }

        char *handle = normalize_handle(source + local_start, end - local_start);
        push_unique(result, handle);
        free(handle);
        i = end - 1;
    }

    StrBuf buffer;
    sb_init(&buffer);
    json_write(&buffer, result);
    char *output = sb_take(&buffer);
    json_free(result);
    return output;
}

char *lyndex_extract_hashtags(const char *body) {
    const char *source = body ? body : "";
    JVal *result = json_new_array();
    size_t length = strlen(source);

    for (size_t i = 0; i < length; i++) {
        if (source[i] != '#') continue;
        size_t cursor = i + 1;
        size_t start = cursor;
        while (cursor < length && is_word_char(source[cursor])) cursor++;
        if (cursor == start) continue;

        char *tag = (char *)malloc(cursor - start + 1);
        if (!tag) abort();
        for (size_t j = 0; j < cursor - start; j++) {
            char c = source[start + j];
            if (c >= 'A' && c <= 'Z') c = (char)(c - 'A' + 'a');
            tag[j] = c;
        }
        tag[cursor - start] = '\0';
        push_unique(result, tag);
        free(tag);
        i = cursor - 1;
    }

    StrBuf buffer;
    sb_init(&buffer);
    json_write(&buffer, result);
    char *output = sb_take(&buffer);
    json_free(result);
    return output;
}
