#include "lyndex_json.h"

#include <ctype.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>

static void *xmalloc(size_t size) {
    void *value = malloc(size ? size : 1);
    if (!value) abort();
    return value;
}

static void *xrealloc(void *pointer, size_t size) {
    void *value = realloc(pointer, size ? size : 1);
    if (!value) abort();
    return value;
}

static char *xstrdup(const char *value) {
    size_t length = strlen(value ? value : "");
    char *copy = (char *)xmalloc(length + 1);
    memcpy(copy, value ? value : "", length + 1);
    return copy;
}

void sb_init(StrBuf *buffer) {
    buffer->data = NULL;
    buffer->length = 0;
    buffer->capacity = 0;
}

void sb_free(StrBuf *buffer) {
    free(buffer->data);
    buffer->data = NULL;
    buffer->length = 0;
    buffer->capacity = 0;
}

static void sb_reserve(StrBuf *buffer, size_t extra) {
    size_t needed = buffer->length + extra + 1;
    if (needed <= buffer->capacity) return;
    size_t capacity = buffer->capacity ? buffer->capacity : 64;
    while (capacity < needed) capacity *= 2;
    buffer->data = (char *)xrealloc(buffer->data, capacity);
    buffer->capacity = capacity;
}

void sb_putc(StrBuf *buffer, char value) {
    sb_reserve(buffer, 1);
    buffer->data[buffer->length++] = value;
    buffer->data[buffer->length] = '\0';
}

void sb_putn(StrBuf *buffer, const char *value, size_t length) {
    if (!value || !length) return;
    sb_reserve(buffer, length);
    memcpy(buffer->data + buffer->length, value, length);
    buffer->length += length;
    buffer->data[buffer->length] = '\0';
}

void sb_puts(StrBuf *buffer, const char *value) {
    if (value) sb_putn(buffer, value, strlen(value));
}

char *sb_take(StrBuf *buffer) {
    if (!buffer->data) return xstrdup("");
    char *value = buffer->data;
    buffer->data = NULL;
    buffer->length = 0;
    buffer->capacity = 0;
    return value;
}

static JVal *new_value(JType type) {
    JVal *value = (JVal *)xmalloc(sizeof(JVal));
    memset(value, 0, sizeof(JVal));
    value->type = type;
    return value;
}

JVal *json_new_object(void) { return new_value(J_OBJ); }
JVal *json_new_array(void) { return new_value(J_ARR); }
JVal *json_new_null(void) { return new_value(J_NULL); }

JVal *json_new_bool(int value) {
    JVal *result = new_value(J_BOOL);
    result->as.boolean = value ? 1 : 0;
    return result;
}

JVal *json_new_number(double value) {
    JVal *result = new_value(J_NUM);
    result->as.number = value;
    return result;
}

JVal *json_new_string(const char *value) {
    JVal *result = new_value(J_STR);
    result->as.string = xstrdup(value ? value : "");
    return result;
}

void json_free(JVal *value) {
    if (!value) return;
    if (value->type == J_STR) {
        free(value->as.string);
    } else if (value->type == J_ARR) {
        for (size_t i = 0; i < value->as.array.length; i++) {
            json_free(value->as.array.items[i]);
        }
        free(value->as.array.items);
    } else if (value->type == J_OBJ) {
        for (size_t i = 0; i < value->as.object.length; i++) {
            free(value->as.object.keys[i]);
            json_free(value->as.object.values[i]);
        }
        free(value->as.object.keys);
        free(value->as.object.values);
    }
    free(value);
}

void json_object_set(JVal *object, const char *key, JVal *value) {
    if (!object || object->type != J_OBJ) {
        json_free(value);
        return;
    }
    size_t length = object->as.object.length;
    object->as.object.keys = (char **)xrealloc(object->as.object.keys, (length + 1) * sizeof(char *));
    object->as.object.values = (JVal **)xrealloc(object->as.object.values, (length + 1) * sizeof(JVal *));
    object->as.object.keys[length] = xstrdup(key);
    object->as.object.values[length] = value;
    object->as.object.length = length + 1;
}

void json_array_push(JVal *array, JVal *value) {
    if (!array || array->type != J_ARR) {
        json_free(value);
        return;
    }
    size_t length = array->as.array.length;
    array->as.array.items = (JVal **)xrealloc(array->as.array.items, (length + 1) * sizeof(JVal *));
    array->as.array.items[length] = value;
    array->as.array.length = length + 1;
}

JVal *json_object_get(const JVal *object, const char *key) {
    if (!object || object->type != J_OBJ || !key) return NULL;
    for (size_t i = 0; i < object->as.object.length; i++) {
        if (strcmp(object->as.object.keys[i], key) == 0) {
            return object->as.object.values[i];
        }
    }
    return NULL;
}

JVal *json_array_get(const JVal *array, size_t index) {
    if (!array || array->type != J_ARR || index >= array->as.array.length) return NULL;
    return array->as.array.items[index];
}

/* ------------------------------------------------------------------ */
/* Parser                                                              */
/* ------------------------------------------------------------------ */

typedef struct {
    const char *source;
    size_t offset;
    int depth;
    int error;
} Parser;

static void skip_whitespace(Parser *parser) {
    while (parser->source[parser->offset] &&
           isspace((unsigned char)parser->source[parser->offset])) {
        parser->offset++;
    }
}

static int parse_hex4(Parser *parser, unsigned *out) {
    unsigned value = 0;
    for (int i = 0; i < 4; i++) {
        char c = parser->source[parser->offset];
        if (!c) return 0;
        value <<= 4;
        if (c >= '0' && c <= '9') value |= (unsigned)(c - '0');
        else if (c >= 'a' && c <= 'f') value |= (unsigned)(c - 'a' + 10);
        else if (c >= 'A' && c <= 'F') value |= (unsigned)(c - 'A' + 10);
        else return 0;
        parser->offset++;
    }
    *out = value;
    return 1;
}

static void append_codepoint(StrBuf *out, unsigned codepoint) {
    if (codepoint <= 0x7f) {
        sb_putc(out, (char)codepoint);
    } else if (codepoint <= 0x7ff) {
        sb_putc(out, (char)(0xc0 | (codepoint >> 6)));
        sb_putc(out, (char)(0x80 | (codepoint & 0x3f)));
    } else if (codepoint <= 0xffff) {
        sb_putc(out, (char)(0xe0 | (codepoint >> 12)));
        sb_putc(out, (char)(0x80 | ((codepoint >> 6) & 0x3f)));
        sb_putc(out, (char)(0x80 | (codepoint & 0x3f)));
    } else if (codepoint <= 0x10ffff) {
        sb_putc(out, (char)(0xf0 | (codepoint >> 18)));
        sb_putc(out, (char)(0x80 | ((codepoint >> 12) & 0x3f)));
        sb_putc(out, (char)(0x80 | ((codepoint >> 6) & 0x3f)));
        sb_putc(out, (char)(0x80 | (codepoint & 0x3f)));
    }
}

static char *parse_string(Parser *parser) {
    if (parser->source[parser->offset] != '"') {
        parser->error = 1;
        return NULL;
    }
    parser->offset++;
    StrBuf out;
    sb_init(&out);
    while (parser->source[parser->offset]) {
        unsigned char c = (unsigned char)parser->source[parser->offset++];
        if (c == '"') return sb_take(&out);
        if (c == '\\') {
            char esc = parser->source[parser->offset++];
            switch (esc) {
                case '"': sb_putc(&out, '"'); break;
                case '\\': sb_putc(&out, '\\'); break;
                case '/': sb_putc(&out, '/'); break;
                case 'b': sb_putc(&out, '\b'); break;
                case 'f': sb_putc(&out, '\f'); break;
                case 'n': sb_putc(&out, '\n'); break;
                case 'r': sb_putc(&out, '\r'); break;
                case 't': sb_putc(&out, '\t'); break;
                case 'u': {
                    unsigned codepoint = 0;
                    if (!parse_hex4(parser, &codepoint)) {
                        parser->error = 1;
                        sb_free(&out);
                        return NULL;
                    }
                    if (codepoint >= 0xd800 && codepoint <= 0xdbff &&
                        parser->source[parser->offset] == '\\' &&
                        parser->source[parser->offset + 1] == 'u') {
                        parser->offset += 2;
                        unsigned low = 0;
                        if (!parse_hex4(parser, &low)) {
                            parser->error = 1;
                            sb_free(&out);
                            return NULL;
                        }
                        codepoint = 0x10000 + ((codepoint - 0xd800) << 10) + (low - 0xdc00);
                    }
                    append_codepoint(&out, codepoint);
                    break;
                }
                default:
                    parser->error = 1;
                    sb_free(&out);
                    return NULL;
            }
            continue;
        }
        sb_putc(&out, (char)c);
    }
    parser->error = 1;
    sb_free(&out);
    return NULL;
}

static JVal *parse_value(Parser *parser);

static JVal *parse_object(Parser *parser) {
    JVal *object = json_new_object();
    parser->offset++;
    skip_whitespace(parser);
    if (parser->source[parser->offset] == '}') {
        parser->offset++;
        return object;
    }
    while (parser->source[parser->offset]) {
        skip_whitespace(parser);
        char *key = parse_string(parser);
        if (!key) {
            json_free(object);
            parser->error = 1;
            return NULL;
        }
        skip_whitespace(parser);
        if (parser->source[parser->offset] != ':') {
            free(key);
            json_free(object);
            parser->error = 1;
            return NULL;
        }
        parser->offset++;
        JVal *value = parse_value(parser);
        if (!value) {
            free(key);
            json_free(object);
            parser->error = 1;
            return NULL;
        }
        json_object_set(object, key, value);
        free(key);
        skip_whitespace(parser);
        char separator = parser->source[parser->offset++];
        if (separator == '}') return object;
        if (separator != ',') {
            json_free(object);
            parser->error = 1;
            return NULL;
        }
    }
    json_free(object);
    parser->error = 1;
    return NULL;
}

static JVal *parse_array(Parser *parser) {
    JVal *array = json_new_array();
    parser->offset++;
    skip_whitespace(parser);
    if (parser->source[parser->offset] == ']') {
        parser->offset++;
        return array;
    }
    while (parser->source[parser->offset]) {
        JVal *value = parse_value(parser);
        if (!value) {
            json_free(array);
            parser->error = 1;
            return NULL;
        }
        json_array_push(array, value);
        skip_whitespace(parser);
        char separator = parser->source[parser->offset++];
        if (separator == ']') return array;
        if (separator != ',') {
            json_free(array);
            parser->error = 1;
            return NULL;
        }
    }
    json_free(array);
    parser->error = 1;
    return NULL;
}

static JVal *parse_value(Parser *parser) {
    if (parser->depth++ > 128) {
        parser->error = 1;
        return NULL;
    }
    skip_whitespace(parser);
    char c = parser->source[parser->offset];
    JVal *result = NULL;
    if (c == '{') {
        result = parse_object(parser);
    } else if (c == '[') {
        result = parse_array(parser);
    } else if (c == '"') {
        char *string = parse_string(parser);
        if (string) result = json_new_string(string);
        free(string);
    } else if (c == 't' && strncmp(parser->source + parser->offset, "true", 4) == 0) {
        parser->offset += 4;
        result = json_new_bool(1);
    } else if (c == 'f' && strncmp(parser->source + parser->offset, "false", 5) == 0) {
        parser->offset += 5;
        result = json_new_bool(0);
    } else if (c == 'n' && strncmp(parser->source + parser->offset, "null", 4) == 0) {
        parser->offset += 4;
        result = json_new_null();
    } else if (c == '-' || (c >= '0' && c <= '9')) {
        char *end = NULL;
        double number = strtod(parser->source + parser->offset, &end);
        if (end == parser->source + parser->offset) {
            parser->error = 1;
        } else {
            parser->offset = (size_t)(end - parser->source);
            result = json_new_number(number);
        }
    } else {
        parser->error = 1;
    }
    parser->depth--;
    return result;
}

JVal *json_parse(const char *source) {
    if (!source) return NULL;
    Parser parser = {source, 0, 0, 0};
    JVal *value = parse_value(&parser);
    if (parser.error) {
        json_free(value);
        return NULL;
    }
    skip_whitespace(&parser);
    if (parser.source[parser.offset] != '\0') {
        json_free(value);
        return NULL;
    }
    return value;
}

/* ------------------------------------------------------------------ */
/* Writer                                                              */
/* ------------------------------------------------------------------ */

static void write_number(StrBuf *buffer, double value) {
    if (!isfinite(value)) {
        sb_puts(buffer, "null");
        return;
    }
    char text[64];
    if (value == (double)(long long)value &&
        value >= -9007199254740992.0 && value <= 9007199254740992.0) {
        snprintf(text, sizeof(text), "%lld", (long long)value);
    } else {
        snprintf(text, sizeof(text), "%.17g", value);
    }
    sb_puts(buffer, text);
}

static void write_string(StrBuf *buffer, const char *value) {
    sb_putc(buffer, '"');
    for (const unsigned char *p = (const unsigned char *)value; *p; p++) {
        switch (*p) {
            case '"': sb_puts(buffer, "\\\""); break;
            case '\\': sb_puts(buffer, "\\\\"); break;
            case '\b': sb_puts(buffer, "\\b"); break;
            case '\f': sb_puts(buffer, "\\f"); break;
            case '\n': sb_puts(buffer, "\\n"); break;
            case '\r': sb_puts(buffer, "\\r"); break;
            case '\t': sb_puts(buffer, "\\t"); break;
            default:
                if (*p < 0x20) {
                    char escape[7];
                    snprintf(escape, sizeof(escape), "\\u%04x", *p);
                    sb_puts(buffer, escape);
                } else {
                    sb_putc(buffer, (char)*p);
                }
        }
    }
    sb_putc(buffer, '"');
}

void json_write(StrBuf *buffer, const JVal *value) {
    if (!value) {
        sb_puts(buffer, "null");
        return;
    }
    switch (value->type) {
        case J_NULL: sb_puts(buffer, "null"); break;
        case J_BOOL: sb_puts(buffer, value->as.boolean ? "true" : "false"); break;
        case J_NUM: write_number(buffer, value->as.number); break;
        case J_STR: write_string(buffer, value->as.string); break;
        case J_ARR:
            sb_putc(buffer, '[');
            for (size_t i = 0; i < value->as.array.length; i++) {
                if (i) sb_putc(buffer, ',');
                json_write(buffer, value->as.array.items[i]);
            }
            sb_putc(buffer, ']');
            break;
        case J_OBJ:
            sb_putc(buffer, '{');
            for (size_t i = 0; i < value->as.object.length; i++) {
                if (i) sb_putc(buffer, ',');
                write_string(buffer, value->as.object.keys[i]);
                sb_putc(buffer, ':');
                json_write(buffer, value->as.object.values[i]);
            }
            sb_putc(buffer, '}');
            break;
    }
}

/* ------------------------------------------------------------------ */
/* Value coercion                                                      */
/* ------------------------------------------------------------------ */

char *json_text(const JVal *value, const char *fallback) {
    if (!value) return xstrdup(fallback ? fallback : "");
    switch (value->type) {
        case J_NULL:
            return xstrdup(fallback ? fallback : "");
        case J_STR:
            return xstrdup(value->as.string);
        case J_BOOL:
            return xstrdup(value->as.boolean ? "true" : "false");
        case J_NUM: {
            StrBuf buffer;
            sb_init(&buffer);
            write_number(&buffer, value->as.number);
            return sb_take(&buffer);
        }
        default:
            return xstrdup("");
    }
}

double json_number(const JVal *value, double fallback) {
    if (!value) return fallback;
    if (value->type == J_NUM) return value->as.number;
    if (value->type == J_BOOL) return value->as.boolean ? 1.0 : 0.0;
    if (value->type == J_NULL) return 0.0;
    if (value->type == J_STR) {
        char *trimmed = lyndex_trim(value->as.string);
        if (!*trimmed) {
            free(trimmed);
            return 0.0;
        }
        char *end = NULL;
        double number = strtod(trimmed, &end);
        while (end && isspace((unsigned char)*end)) end++;
        int valid = end && *end == '\0';
        free(trimmed);
        return valid && isfinite(number) ? number : fallback;
    }
    return fallback;
}

int json_bool(const JVal *value, int fallback) {
    if (value && value->type == J_BOOL) return value->as.boolean;
    return fallback;
}

/* ------------------------------------------------------------------ */
/* Text helpers                                                        */
/* ------------------------------------------------------------------ */

char *lyndex_lowercase(const char *value) {
    char *copy = xstrdup(value ? value : "");
    for (char *p = copy; *p; p++) {
        if (*p >= 'A' && *p <= 'Z') *p = (char)(*p - 'A' + 'a');
    }
    return copy;
}

char *lyndex_trim(const char *value) {
    const char *start = value ? value : "";
    while (*start && isspace((unsigned char)*start)) start++;
    const char *end = start + strlen(start);
    while (end > start && isspace((unsigned char)end[-1])) end--;
    size_t length = (size_t)(end - start);
    char *copy = (char *)xmalloc(length + 1);
    memcpy(copy, start, length);
    copy[length] = '\0';
    return copy;
}

static int starts_with_ci(const char *value, const char *prefix) {
    while (*prefix) {
        char a = *value++;
        char b = *prefix++;
        if (a >= 'A' && a <= 'Z') a = (char)(a - 'A' + 'a');
        if (b >= 'A' && b <= 'Z') b = (char)(b - 'A' + 'a');
        if (a != b) return 0;
    }
    return 1;
}

static int decode_entity(const char *entity, size_t length, StrBuf *out) {
    if (length > 1 && entity[0] == '#') {
        unsigned codepoint = 0;
        int hex = 0;
        size_t index = 1;
        if (entity[index] == 'x' || entity[index] == 'X') {
            hex = 1;
            index++;
        }
        if (index >= length) return 0;
        for (; index < length; index++) {
            char c = entity[index];
            int digit;
            if (c >= '0' && c <= '9') digit = c - '0';
            else if (hex && c >= 'a' && c <= 'f') digit = c - 'a' + 10;
            else if (hex && c >= 'A' && c <= 'F') digit = c - 'A' + 10;
            else return 0;
            codepoint = codepoint * (hex ? 16u : 10u) + (unsigned)digit;
            if (codepoint > 0x10ffff) return 0;
        }
        append_codepoint(out, codepoint);
        return 1;
    }

    char name[16];
    if (length >= sizeof(name)) return 0;
    memcpy(name, entity, length);
    name[length] = '\0';
    if (strcasecmp(name, "amp") == 0) sb_putc(out, '&');
    else if (strcasecmp(name, "lt") == 0) sb_putc(out, '<');
    else if (strcasecmp(name, "gt") == 0) sb_putc(out, '>');
    else if (strcasecmp(name, "quot") == 0) sb_putc(out, '"');
    else if (strcasecmp(name, "apos") == 0) sb_putc(out, '\'');
    else if (strcasecmp(name, "nbsp") == 0) sb_putc(out, ' ');
    else return 0;
    return 1;
}

char *lyndex_html_to_text(const char *html) {
    const char *source = html ? html : "";
    StrBuf out;
    sb_init(&out);
    for (size_t i = 0; source[i];) {
        if (source[i] == '<') {
            size_t end = i + 1;
            while (source[end] && source[end] != '>') end++;
            if (!source[end]) break;
            const char *tag = source + i + 1;
            size_t tag_length = end - i - 1;
            if (starts_with_ci(tag, "br") &&
                (tag_length == 2 || tag[2] == '/' || tag[2] == '>' || isspace((unsigned char)tag[2]))) {
                sb_putc(&out, '\n');
            } else if (starts_with_ci(tag, "/p") &&
                       (tag_length == 2 || tag[2] == '>' || isspace((unsigned char)tag[2]))) {
                sb_putc(&out, '\n');
            }
            i = end + 1;
            continue;
        }
        if (source[i] == '&') {
            size_t end = i + 1;
            while (source[end] && source[end] != ';' && end - i < 16) end++;
            if (source[end] == ';' &&
                decode_entity(source + i + 1, end - i - 1, &out)) {
                i = end + 1;
                continue;
            }
        }
        sb_putc(&out, source[i++]);
    }

    char *text = sb_take(&out);
    size_t length = strlen(text);
    size_t write = 0;
    for (size_t read = 0; read < length;) {
        if (text[read] == ' ' || text[read] == '\t') {
            size_t next = read;
            while (next < length && (text[next] == ' ' || text[next] == '\t')) next++;
            if (next < length && text[next] == '\n') {
                read = next;
                continue;
            }
            while (read < next) text[write++] = text[read++];
            continue;
        }
        if (text[read] == '\n') {
            size_t count = 0;
            while (read < length && text[read] == '\n') {
                count++;
                read++;
            }
            size_t keep = count > 2 ? 2 : count;
            for (size_t i = 0; i < keep; i++) text[write++] = '\n';
            continue;
        }
        text[write++] = text[read++];
    }
    text[write] = '\0';
    char *trimmed = lyndex_trim(text);
    free(text);
    return trimmed;
}
