/* 4.2.2 bionic's sha1.h (EventHub uses it), mapped to OpenSSL: 5.1 bionic dropped it. */
#ifndef JBR_SHA1_H
#define JBR_SHA1_H
#include <openssl/sha.h>
#define SHA1_CTX SHA_CTX
#define SHA1Init SHA1_Init
#define SHA1Update SHA1_Update
#define SHA1Final SHA1_Final
#define SHA1_DIGEST_LENGTH SHA_DIGEST_LENGTH
#endif
