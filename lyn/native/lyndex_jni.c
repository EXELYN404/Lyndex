#include "lyndex_core.h"

#include <jni.h>
#include <stdlib.h>

static char *to_c_string(JNIEnv *env, jstring value) {
    if (!value) {
        char *empty = (char *)malloc(1);
        if (!empty) return NULL;
        empty[0] = '\0';
        return empty;
    }
    const jchar *chars = (*env)->GetStringChars(env, value, NULL);
    if (!chars) return NULL;
    jsize length = (*env)->GetStringLength(env, value);
    char *output = (char *)malloc((size_t)length * 4 + 1);
    if (!output) {
        (*env)->ReleaseStringChars(env, value, chars);
        return NULL;
    }
    size_t write = 0;
    for (jsize i = 0; i < length; i++) {
        unsigned codepoint = chars[i];
        if (codepoint >= 0xd800 && codepoint <= 0xdbff && i + 1 < length &&
            chars[i + 1] >= 0xdc00 && chars[i + 1] <= 0xdfff) {
            codepoint = 0x10000 + ((codepoint - 0xd800) << 10) + (chars[i + 1] - 0xdc00);
            i++;
        }
        if (codepoint <= 0x7f) {
            output[write++] = (char)codepoint;
        } else if (codepoint <= 0x7ff) {
            output[write++] = (char)(0xc0 | (codepoint >> 6));
            output[write++] = (char)(0x80 | (codepoint & 0x3f));
        } else if (codepoint <= 0xffff) {
            output[write++] = (char)(0xe0 | (codepoint >> 12));
            output[write++] = (char)(0x80 | ((codepoint >> 6) & 0x3f));
            output[write++] = (char)(0x80 | (codepoint & 0x3f));
        } else {
            output[write++] = (char)(0xf0 | (codepoint >> 18));
            output[write++] = (char)(0x80 | ((codepoint >> 12) & 0x3f));
            output[write++] = (char)(0x80 | ((codepoint >> 6) & 0x3f));
            output[write++] = (char)(0x80 | (codepoint & 0x3f));
        }
    }
    output[write] = '\0';
    (*env)->ReleaseStringChars(env, value, chars);
    return output;
}

static unsigned decode_utf8(const unsigned char **cursor) {
    const unsigned char *p = *cursor;
    unsigned codepoint;
    if (p[0] < 0x80) {
        codepoint = p[0];
        *cursor = p + 1;
    } else if ((p[0] & 0xe0) == 0xc0 && p[1]) {
        codepoint = ((unsigned)(p[0] & 0x1f) << 6) | (unsigned)(p[1] & 0x3f);
        *cursor = p + 2;
    } else if ((p[0] & 0xf0) == 0xe0 && p[1] && p[2]) {
        codepoint = ((unsigned)(p[0] & 0x0f) << 12) |
                    ((unsigned)(p[1] & 0x3f) << 6) |
                    (unsigned)(p[2] & 0x3f);
        *cursor = p + 3;
    } else if ((p[0] & 0xf8) == 0xf0 && p[1] && p[2] && p[3]) {
        codepoint = ((unsigned)(p[0] & 0x07) << 18) |
                    ((unsigned)(p[1] & 0x3f) << 12) |
                    ((unsigned)(p[2] & 0x3f) << 6) |
                    (unsigned)(p[3] & 0x3f);
        *cursor = p + 4;
    } else {
        codepoint = 0xfffd;
        *cursor = p + 1;
    }
    return codepoint;
}

static jstring to_jstring(JNIEnv *env, char *value) {
    if (!value) return NULL;
    size_t capacity = 16;
    size_t length = 0;
    jchar *units = (jchar *)malloc(capacity * sizeof(jchar));
    if (!units) {
        free(value);
        return NULL;
    }
    const unsigned char *cursor = (const unsigned char *)value;
    while (*cursor) {
        unsigned codepoint = decode_utf8(&cursor);
        size_t needed = codepoint > 0xffff ? 2 : 1;
        if (length + needed + 1 > capacity) {
            while (length + needed + 1 > capacity) capacity *= 2;
            jchar *next = (jchar *)realloc(units, capacity * sizeof(jchar));
            if (!next) {
                free(units);
                free(value);
                return NULL;
            }
            units = next;
        }
        if (codepoint > 0xffff) {
            codepoint -= 0x10000;
            units[length++] = (jchar)(0xd800 + (codepoint >> 10));
            units[length++] = (jchar)(0xdc00 + (codepoint & 0x3ff));
        } else {
            units[length++] = (jchar)codepoint;
        }
    }
    jstring result = (*env)->NewString(env, units, (jsize)length);
    free(units);
    free(value);
    return result;
}

JNIEXPORT jstring JNICALL
Java_com_exelyn_lyndex_lyn_LynCoreJni_parseTimeline(JNIEnv *env, jobject self, jstring json) {
    (void)self;
    char *input = to_c_string(env, json);
    char *output = lyndex_parse_timeline(input);
    free(input);
    return to_jstring(env, output);
}

JNIEXPORT jstring JNICALL
Java_com_exelyn_lyndex_lyn_LynCoreJni_cacheKey(JNIEnv *env, jobject self, jstring kind, jstring params) {
    (void)self;
    char *kind_value = to_c_string(env, kind);
    char *params_value = to_c_string(env, params);
    char *output = lyndex_cache_key(kind_value, params_value);
    free(kind_value);
    free(params_value);
    return to_jstring(env, output);
}

JNIEXPORT jstring JNICALL
Java_com_exelyn_lyndex_lyn_LynCoreJni_conversationTitle(JNIEnv *env, jobject self, jstring json) {
    (void)self;
    char *input = to_c_string(env, json);
    char *output = lyndex_conversation_title(input);
    free(input);
    return to_jstring(env, output);
}

JNIEXPORT jstring JNICALL
Java_com_exelyn_lyndex_lyn_LynCoreJni_extractMentions(JNIEnv *env, jobject self, jstring body) {
    (void)self;
    char *input = to_c_string(env, body);
    char *output = lyndex_extract_mentions(input);
    free(input);
    return to_jstring(env, output);
}

JNIEXPORT jstring JNICALL
Java_com_exelyn_lyndex_lyn_LynCoreJni_extractHashtags(JNIEnv *env, jobject self, jstring body) {
    (void)self;
    char *input = to_c_string(env, body);
    char *output = lyndex_extract_hashtags(input);
    free(input);
    return to_jstring(env, output);
}
