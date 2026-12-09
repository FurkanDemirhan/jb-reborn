#!/usr/bin/env python3
"""C57: WebP images decoded only partly (LibreTube/Coil thumbnails: top strip, rest blank).
external/skia SkImageDecoder_libwebp.cpp sized its reads with stream->getLength(), which for Java InputStreams is
InputStream.available() = bytes buffered *now*, not the file size -> the incremental decoder stopped after the first chunk and
reported success. Now the header read and the incremental loop read until EOF / until libwebp says the image is complete.
Apply when no build runs; commit on jbr-dev in external/skia (create the branch there if needed)."""
import os
p = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/external/skia/src/images/SkImageDecoder_libwebp.cpp"
s = open(p).read()
if "jbr [C57]" in s: raise SystemExit("already applied")
def rep(old, new):
    global s
    assert s.count(old) == 1, (old[:70], s.count(old)); s = s.replace(old, new)
rep("""    unsigned char buffer[WEBP_VP8_HEADER_SIZE];
    const uint32_t contentSize = stream->getLength();
    const size_t len = stream->read(buffer, WEBP_VP8_HEADER_SIZE);
    const uint32_t read_bytes = (contentSize < WEBP_VP8_HEADER_SIZE) ?
        contentSize : WEBP_VP8_HEADER_SIZE;
    if (len != read_bytes) {
        return false; // can't read enough
    }
""", """    unsigned char buffer[WEBP_VP8_HEADER_SIZE];
    // jbr [C57]: getLength() is InputStream.available() for Java streams -- read up to the header size, short reads included
    size_t len = 0;
    while (len < WEBP_VP8_HEADER_SIZE) {
        const size_t n = stream->read(buffer + len, WEBP_VP8_HEADER_SIZE - len);
        if (n == 0) break;
        len += n;
    }
    if (len == 0) {
        return false;
    }
    const uint32_t read_bytes = len;
""")
start = s.index("    stream->rewind();\n    const uint32_t contentSize = stream->getLength();\n    const uint32_t read_buffer_size")
end = s.index("    if (bytes_remaining > 0) {\n        return false;\n    } else {\n        return true;\n    }\n}", start) + len("    if (bytes_remaining > 0) {\n        return false;\n    } else {\n        return true;\n    }\n}")
s = s[:start] + """    // jbr [C57]: read until EOF / until libwebp reports the image complete (getLength() is only available() for Java streams)
    stream->rewind();
    SkAutoMalloc srcStorage(WEBP_IDECODE_BUFFER_SZ);
    unsigned char* input = (uint8_t*)srcStorage.get();
    if (input == NULL) {
        WebPIDelete(idec);
        WebPFreeDecBuffer(&config.output);
        return false;
    }

    bool complete = false;
    for (;;) {
        const size_t bytes_read = stream->read(input, WEBP_IDECODE_BUFFER_SZ);
        if (bytes_read == 0) {
            break;
        }
        const VP8StatusCode status = WebPIAppend(idec, input, bytes_read);
        if (status == VP8_STATUS_OK) {
            complete = true;
            break;
        }
        if (status != VP8_STATUS_SUSPENDED) {
            break;
        }
    }
    srcStorage.free();
    WebPIDelete(idec);
    WebPFreeDecBuffer(&config.output);
    return complete;
}""" + s[end:]
open(p, "w").write(s); print("C57 applied")
