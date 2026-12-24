#pragma once
#include <string.h>
#define PROPERTY_VALUE_MAX 92
static inline int property_get(const char*, char* v, const char* d) { strcpy(v, d); return (int) strlen(v); }
