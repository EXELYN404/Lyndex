#ifndef LYNDEX_JSON_H
#define LYNDEX_JSON_H

#include <stddef.h>

typedef enum {
    J_NULL,
    J_BOOL,
    J_NUM,
    J_STR,
    J_ARR,
    J_OBJ
} JType;

typedef struct JVal JVal;

struct JVal {
    JType type;
    union {
        int boolean;
        double number;
        char *string;
        struct {
            JVal **items;
            size_t length;
        } array;
        struct {
            char **keys;
            JVal **values;
            size_t length;
        } object;
    } as;
};

typedef struct {
    char *data;
    size_t length;
    size_t capacity;
} StrBuf;

void sb_init(StrBuf *buffer);
void sb_free(StrBuf *buffer);
void sb_putc(StrBuf *buffer, char value);
void sb_puts(StrBuf *buffer, const char *value);
void sb_putn(StrBuf *buffer, const char *value, size_t length);
char *sb_take(StrBuf *buffer);

JVal *json_parse(const char *source);
void json_free(JVal *value);

JVal *json_new_object(void);
JVal *json_new_array(void);
JVal *json_new_string(const char *value);
JVal *json_new_number(double value);
JVal *json_new_bool(int value);
JVal *json_new_null(void);

void json_object_set(JVal *object, const char *key, JVal *value);
void json_array_push(JVal *array, JVal *value);

JVal *json_object_get(const JVal *object, const char *key);
JVal *json_array_get(const JVal *array, size_t index);

char *json_text(const JVal *value, const char *fallback);
double json_number(const JVal *value, double fallback);
int json_bool(const JVal *value, int fallback);

void json_write(StrBuf *buffer, const JVal *value);

char *lyndex_html_to_text(const char *html);
char *lyndex_lowercase(const char *value);
char *lyndex_trim(const char *value);

#endif
