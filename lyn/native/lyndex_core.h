#ifndef LYNDEX_CORE_H
#define LYNDEX_CORE_H

char *lyndex_parse_timeline(const char *json);
char *lyndex_cache_key(const char *kind, const char *params_json);
char *lyndex_conversation_title(const char *conversation_json);
char *lyndex_extract_mentions(const char *body);
char *lyndex_extract_hashtags(const char *body);

#endif
