#include "lyndex_core.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static char *read_stream(FILE *stream) {
    size_t capacity = 4096;
    size_t length = 0;
    char *buffer = (char *)malloc(capacity);
    if (!buffer) return NULL;
    int c;
    while ((c = fgetc(stream)) != EOF) {
        if (length + 1 >= capacity) {
            capacity *= 2;
            char *next = (char *)realloc(buffer, capacity);
            if (!next) {
                free(buffer);
                return NULL;
            }
            buffer = next;
        }
        buffer[length++] = (char)c;
    }
    buffer[length] = '\0';
    return buffer;
}

static char *read_argument(const char *path) {
    if (!path || strcmp(path, "-") == 0) return read_stream(stdin);
    FILE *file = fopen(path, "rb");
    if (!file) return NULL;
    char *value = read_stream(file);
    fclose(file);
    return value;
}

int main(int argc, char **argv) {
    if (argc < 2) {
        fprintf(stderr, "usage: lyndex_cli <parse-timeline|cache-key|conversation-title|mentions|hashtags> [args]\n");
        return 2;
    }

    char *output = NULL;
    if (strcmp(argv[1], "parse-timeline") == 0) {
        char *input = read_argument(argc > 2 ? argv[2] : "-");
        if (!input) return 2;
        output = lyndex_parse_timeline(input);
        free(input);
    } else if (strcmp(argv[1], "cache-key") == 0) {
        if (argc < 3) return 2;
        char *params = read_argument(argc > 3 ? argv[3] : "-");
        if (!params) return 2;
        output = lyndex_cache_key(argv[2], params);
        free(params);
    } else if (strcmp(argv[1], "conversation-title") == 0) {
        char *input = read_argument(argc > 2 ? argv[2] : "-");
        if (!input) return 2;
        output = lyndex_conversation_title(input);
        free(input);
    } else if (strcmp(argv[1], "mentions") == 0) {
        char *input = read_argument(argc > 2 ? argv[2] : "-");
        if (!input) return 2;
        output = lyndex_extract_mentions(input);
        free(input);
    } else if (strcmp(argv[1], "hashtags") == 0) {
        char *input = read_argument(argc > 2 ? argv[2] : "-");
        if (!input) return 2;
        output = lyndex_extract_hashtags(input);
        free(input);
    } else {
        fprintf(stderr, "unknown command: %s\n", argv[1]);
        return 2;
    }

    if (!output) return 3;
    fputs(output, stdout);
    fputc('\n', stdout);
    free(output);
    return 0;
}
