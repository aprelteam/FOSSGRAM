#ifndef TGNET_SHA_H
#define TGNET_SHA_H

#include <stddef.h>
#include <stdint.h>
#include <openssl/mem.h>
#include <openssl/sha.h>

// The prebuilt BoringSSL archives in jni/prebuild/lib only export the incremental
// hashing API (SHA*_Init/Update/Final); the deprecated one-shot SHA1()/SHA256()
// helpers are not part of every BoringSSL build. tgnet needs the one-shot form in
// several places, so provide it here on top of the incremental API instead of
// depending on symbols that may be missing from libcrypto.a.

static inline uint8_t *tgnetSha1(const void *data, size_t len, uint8_t *out) {
    SHA_CTX ctx;
    SHA1_Init(&ctx);
    SHA1_Update(&ctx, data, len);
    SHA1_Final(out, &ctx);
    OPENSSL_cleanse(&ctx, sizeof(ctx));
    return out;
}

static inline uint8_t *tgnetSha256(const void *data, size_t len, uint8_t *out) {
    SHA256_CTX ctx;
    SHA256_Init(&ctx);
    SHA256_Update(&ctx, data, len);
    SHA256_Final(out, &ctx);
    OPENSSL_cleanse(&ctx, sizeof(ctx));
    return out;
}

#endif // TGNET_SHA_H
