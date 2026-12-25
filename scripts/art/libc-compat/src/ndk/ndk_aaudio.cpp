// jbr [AC213]: libaaudio (Android 8-10 NDK API) on top of the 4.2 AudioTrack / AudioRecord. Shared streams only, no MMAP and no
// low-latency path: such requests open a shared normal stream and the getters report that.
#define LOG_TAG "AAudio"

#include <pthread.h>
#include <sched.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <time.h>
#include <unistd.h>

#include <media/AudioRecord.h>
#include <media/AudioSystem.h>
#include <media/AudioTrack.h>
#include <utils/Log.h>

using namespace android;

extern "C" {

typedef int32_t aaudio_result_t;
typedef int32_t aaudio_stream_state_t;

enum {
    AAUDIO_OK = 0,
    AAUDIO_ERROR_DISCONNECTED = -899,
    AAUDIO_ERROR_ILLEGAL_ARGUMENT = -898,
    AAUDIO_ERROR_INTERNAL = -896,
    AAUDIO_ERROR_INVALID_STATE = -895,
    AAUDIO_ERROR_INVALID_HANDLE = -892,
    AAUDIO_ERROR_UNIMPLEMENTED = -890,
    AAUDIO_ERROR_UNAVAILABLE = -889,
    AAUDIO_ERROR_NO_FREE_HANDLES = -888,
    AAUDIO_ERROR_NO_MEMORY = -887,
    AAUDIO_ERROR_NULL = -886,
    AAUDIO_ERROR_TIMEOUT = -885,
    AAUDIO_ERROR_WOULD_BLOCK = -884,
    AAUDIO_ERROR_INVALID_FORMAT = -883,
    AAUDIO_ERROR_OUT_OF_RANGE = -882,
    AAUDIO_ERROR_NO_SERVICE = -881,
    AAUDIO_ERROR_INVALID_RATE = -880
};
enum { DIRECTION_OUTPUT = 0, DIRECTION_INPUT = 1 };
enum { FORMAT_UNSPECIFIED = 0, FORMAT_I16 = 1, FORMAT_FLOAT = 2 };
enum { SHARING_EXCLUSIVE = 0, SHARING_SHARED = 1 };
enum { PERF_NONE = 10, PERF_POWER_SAVING = 11, PERF_LOW_LATENCY = 12 };
enum { SESSION_NONE = -1, SESSION_ALLOCATE = 0 };
enum {
    STATE_UNINITIALIZED = 0, STATE_UNKNOWN, STATE_OPEN, STATE_STARTING, STATE_STARTED, STATE_PAUSING, STATE_PAUSED,
    STATE_FLUSHING, STATE_FLUSHED, STATE_STOPPING, STATE_STOPPED, STATE_CLOSING, STATE_CLOSED, STATE_DISCONNECTED
};
enum { CALLBACK_CONTINUE = 0 };

struct AAudioStreamStruct;
typedef struct AAudioStreamStruct AAudioStream;
typedef int32_t (*AAudioStream_dataCallback)(AAudioStream*, void*, void*, int32_t);
typedef void (*AAudioStream_errorCallback)(AAudioStream*, void*, aaudio_result_t);

struct AAudioStreamBuilderStruct {
    int32_t deviceId, sampleRate, channelCount, format, sharing, direction, capacity, performance;
    int32_t usage, contentType, inputPreset, capturePolicy, sessionId, framesPerCallback;
    AAudioStream_dataCallback dataCallback;
    void* dataUser;
    AAudioStream_errorCallback errorCallback;
    void* errorUser;
};
typedef struct AAudioStreamBuilderStruct AAudioStreamBuilder;

}  // extern "C"

// Positions come from polling: the 4.2 track has no timestamp and its own callback thread has no fixed callback size.
struct AAudioStreamStruct {
    AAudioStreamBuilder cfg;    // resolved values: rate, channels, format, performance, sessionId
    pthread_mutex_t lock;       // state, counters and every call on track / record
    volatile int32_t state;
    sp<AudioTrack> track;
    sp<AudioRecord> record;
    int32_t capacity, bufferSize, burst, frameBytes;
    int64_t framesWritten, framesRead, startConsumed;
    uint32_t lastPos;
    int32_t xruns;
    bool starving;
    int64_t lastMoveNs, stallNs;
    useconds_t pollUs;
    pthread_t thread;
    bool hasThread, deleteOnExit;
    void* callbackBuffer;
};

namespace {

struct Lock {
    pthread_mutex_t* m;
    Lock(pthread_mutex_t* mutex) : m(mutex) { pthread_mutex_lock(m); }
    ~Lock() { pthread_mutex_unlock(m); }
};

int64_t nowNs(clockid_t clock = CLOCK_MONOTONIC) {
    struct timespec t;
    clock_gettime(clock, &t);
    return (int64_t) t.tv_sec * 1000000000LL + t.tv_nsec;
}

bool isOutput(const AAudioStream* s) { return s->cfg.direction == DIRECTION_OUTPUT; }

audio_stream_type_t streamTypeFor(int32_t usage) {
    switch (usage) {
        case 2: return AUDIO_STREAM_VOICE_CALL;             // voice communication
        case 3: return AUDIO_STREAM_DTMF;                   // voice communication signalling
        case 4: return AUDIO_STREAM_ALARM;
        case 5: case 7: case 8: case 9: case 10: return AUDIO_STREAM_NOTIFICATION;
        case 6: return AUDIO_STREAM_RING;
        case 13: return AUDIO_STREAM_SYSTEM;                // sonification
        default: return AUDIO_STREAM_MUSIC;
    }
}

audio_source_t sourceFor(int32_t preset) {
    switch (preset) {
        case 1: return AUDIO_SOURCE_MIC;                    // generic
        case 5: return AUDIO_SOURCE_CAMCORDER;
        case 7: return AUDIO_SOURCE_VOICE_COMMUNICATION;
        default: return AUDIO_SOURCE_VOICE_RECOGNITION;     // the AAudio default; 4.2 has no unprocessed source
    }
}

// output: moves framesRead (consumed by the mixer) up to the server position. Lock held.
void updateOutput(AAudioStream* s) {
    uint32_t pos = 0;
    s->track->getPosition(&pos);
    int32_t delta = (int32_t) (pos - s->lastPos);
    if (delta < 0) delta = pos;     // the server position restarts from 0 after a drain or a new track
    s->lastPos = pos;
    int64_t now = nowNs();
    if (delta > 0) {
        s->lastMoveNs = now;
        s->framesRead += delta;
        if (s->framesRead > s->framesWritten) s->framesRead = s->framesWritten;
    }
    if (s->state != STATE_STARTED) return;
    bool empty = s->framesRead >= s->framesWritten && s->framesRead > s->startConsumed;
    if (empty && !s->starving) s->xruns++;
    s->starving = empty;
    // nothing moved for long: the counters are off (or the track never filled), let obtainBuffer() be the judge
    if (now - s->lastMoveNs > 500000000LL) s->framesRead = s->framesWritten;
}

void toI16(int16_t* out, const float* in, int32_t samples) {
    for (int32_t i = 0; i < samples; i++) {
        float v = in[i] * 32768.0f;
        out[i] = v >= 32767.0f ? 32767 : v <= -32768.0f ? -32768 : v == v ? (int16_t) v : 0;
    }
}

// Copies what fits (output) or what is there (input) without blocking: frames moved, or an error. Lock held.
int32_t transferSome(AAudioStream* s, void* data, int32_t frames) {
    const int32_t channels = s->cfg.channelCount;
    if (isOutput(s)) {
        updateOutput(s);
        // 4.2 AudioFlinger starts a stream track only once the whole buffer is full, so the smaller buffer size
        // applies only while the track is consuming.
        bool priming = s->framesRead == s->startConsumed || nowNs() - s->lastMoveNs > s->stallNs;
        int64_t space = (priming ? s->capacity : s->bufferSize) - (s->framesWritten - s->framesRead);
        if (space <= 0) return 0;
        AudioTrack::Buffer b;
        b.frameCount = frames < space ? frames : (int32_t) space;
        status_t err = s->track->obtainBuffer(&b, 0);
        if (err == WOULD_BLOCK || err == status_t(AudioTrack::NO_MORE_BUFFERS) || err == TIMED_OUT) return 0;
        if (err < 0) return AAUDIO_ERROR_DISCONNECTED;
        if (b.frameCount == 0) return 0;
        if (s->cfg.format == FORMAT_FLOAT) {
            toI16(b.i16, (const float*) data, b.frameCount * channels);
        } else {
            memcpy(b.i16, data, b.frameCount * channels * 2);
        }
        int32_t n = b.frameCount;
        s->track->releaseBuffer(&b);
        s->framesWritten += n;
        return n;
    }
    AudioRecord::Buffer b;
    b.frameCount = frames;
    status_t err = s->record->obtainBuffer(&b, 0);
    if (err == WOULD_BLOCK || err == status_t(AudioRecord::NO_MORE_BUFFERS) || err == TIMED_OUT) return 0;
    if (err < 0) return AAUDIO_ERROR_DISCONNECTED;
    if (b.frameCount == 0) return 0;
    if (s->cfg.format == FORMAT_FLOAT) {
        float* out = (float*) data;
        for (size_t i = 0; i < b.frameCount * channels; i++) out[i] = b.i16[i] * (1.0f / 32768.0f);
    } else {
        memcpy(data, b.i16, b.frameCount * channels * 2);
    }
    int32_t n = b.frameCount;
    s->record->releaseBuffer(&b);
    s->framesRead += n;
    s->framesWritten = s->framesRead;   // the 4.2 record does not tell the device position
    return n;
}

// Stops the device side. Lock held.
void halt(AAudioStream* s) {
    if (isOutput(s)) {
        s->track->stop();               // plays out what is queued
        s->framesRead = s->framesWritten;
    } else {
        s->record->stop();
    }
}

void disconnect(AAudioStream* s) {
    {
        Lock l(&s->lock);
        if (s->state != STATE_STARTED) return;
        s->state = STATE_DISCONNECTED;
        halt(s);
    }
    if (s->cfg.errorCallback != NULL) s->cfg.errorCallback(s, s->cfg.errorUser, AAUDIO_ERROR_DISCONNECTED);
}

void destroy(AAudioStream* s) {
    s->track.clear();
    s->record.clear();
    pthread_mutex_destroy(&s->lock);
    free(s->callbackBuffer);
    delete s;
}

void* callbackThread(void* arg) {
    AAudioStream* s = (AAudioStream*) arg;
    setpriority(PRIO_PROCESS, 0, -16);      // ANDROID_PRIORITY_AUDIO; a refusal is harmless
    const int32_t frames = s->cfg.framesPerCallback > 0 ? s->cfg.framesPerCallback : s->burst;
    char* buffer = (char*) s->callbackBuffer;
    int64_t lastOk = nowNs();
    while (s->state == STATE_STARTED) {
        bool stop = false;
        if (isOutput(s)) {
            stop = s->cfg.dataCallback(s, s->cfg.dataUser, buffer, frames) != CALLBACK_CONTINUE;
            lastOk = nowNs();
        }
        int32_t done = 0;
        while (done < frames && s->state == STATE_STARTED) {
            int32_t n;
            {
                Lock l(&s->lock);
                if (s->state != STATE_STARTED) break;
                n = transferSome(s, buffer + done * s->frameBytes, frames - done);
            }
            if (n > 0) {
                done += n;
                lastOk = nowNs();
            } else if (n < 0 || nowNs() - lastOk > 5000000000LL) {
                disconnect(s);              // the audio server is gone or the device no longer moves
            } else {
                usleep(s->pollUs);
            }
        }
        if (!isOutput(s) && done == frames && s->state == STATE_STARTED) {
            stop = s->cfg.dataCallback(s, s->cfg.dataUser, buffer, frames) != CALLBACK_CONTINUE;
        }
        if (stop) {
            Lock l(&s->lock);
            if (s->state == STATE_STARTED) {
                halt(s);
                s->state = STATE_STOPPED;
            }
        }
    }
    if (s->deleteOnExit) destroy(s);
    return NULL;
}

bool onCallbackThread(const AAudioStream* s) { return s->hasThread && pthread_equal(pthread_self(), s->thread); }

int32_t transfer(AAudioStream* s, void* data, int32_t frames, int64_t timeoutNs) {
    if (data == NULL) return AAUDIO_ERROR_NULL;
    if (frames < 0 || timeoutNs < 0) return AAUDIO_ERROR_ILLEGAL_ARGUMENT;
    if (s->state == STATE_DISCONNECTED) return AAUDIO_ERROR_DISCONNECTED;
    if (s->cfg.dataCallback != NULL && s->state == STATE_STARTED) return AAUDIO_ERROR_INVALID_STATE;
    const int64_t start = nowNs();
    int32_t done = 0;
    while (true) {
        int32_t n;
        {
            Lock l(&s->lock);
            if (s->state >= STATE_CLOSING) return done > 0 ? done : AAUDIO_ERROR_DISCONNECTED;
            n = transferSome(s, (char*) data + done * s->frameBytes, frames - done);
        }
        if (n < 0) {
            disconnect(s);
            return done > 0 ? done : n;
        }
        done += n;
        if (done >= frames || nowNs() - start >= timeoutNs) return done;
        if (n == 0) usleep(s->pollUs);
    }
}

aaudio_result_t openOutput(AAudioStream* s, int sessionId) {
    const audio_stream_type_t type = streamTypeFor(s->cfg.usage);
    int afRate = 0, afFrames = 0, minFrames = 0;
    if (AudioSystem::getOutputSamplingRate(&afRate, type) != NO_ERROR || afRate <= 0
            || AudioSystem::getOutputFrameCount(&afFrames, type) != NO_ERROR || afFrames <= 0) {
        return AAUDIO_ERROR_NO_SERVICE;
    }
    if (s->cfg.sampleRate == 0) s->cfg.sampleRate = afRate;
    if (s->cfg.sampleRate > afRate * 2) return AAUDIO_ERROR_INVALID_RATE;     // AudioFlinger's resampler limit
    if (s->cfg.channelCount == 0) s->cfg.channelCount = 2;
    if (AudioTrack::getMinFrameCount(&minFrames, type, s->cfg.sampleRate) != NO_ERROR) return AAUDIO_ERROR_NO_SERVICE;
    int frames = s->cfg.capacity > minFrames ? s->cfg.capacity : minFrames;
    sp<AudioTrack> track = new AudioTrack();
    track->set(type, s->cfg.sampleRate, AUDIO_FORMAT_PCM_16_BIT,
            s->cfg.channelCount == 1 ? AUDIO_CHANNEL_OUT_MONO : AUDIO_CHANNEL_OUT_STEREO, frames,
            AUDIO_OUTPUT_FLAG_NONE, NULL, NULL, 0, 0, false, sessionId);
    if (track->initCheck() != NO_ERROR) return AAUDIO_ERROR_UNAVAILABLE;
    s->track = track;
    s->capacity = track->frameCount();
    s->burst = (int32_t) ((int64_t) afFrames * s->cfg.sampleRate / afRate);
    s->cfg.sessionId = track->getSessionId();
    return AAUDIO_OK;
}

aaudio_result_t openInput(AAudioStream* s, int sessionId) {
    if (s->cfg.sampleRate == 0) s->cfg.sampleRate = 44100;
    if (s->cfg.channelCount == 0) s->cfg.channelCount = 2;
    const audio_channel_mask_t mask = s->cfg.channelCount == 1 ? AUDIO_CHANNEL_IN_MONO : AUDIO_CHANNEL_IN_STEREO;
    int minFrames = 0;
    status_t status = AudioRecord::getMinFrameCount(&minFrames, s->cfg.sampleRate, AUDIO_FORMAT_PCM_16_BIT, mask);
    if (status != NO_ERROR || minFrames <= 0) return AAUDIO_ERROR_INVALID_RATE;
    int frames = s->cfg.capacity > minFrames * 2 ? s->cfg.capacity : minFrames * 2;
    sp<AudioRecord> record = new AudioRecord();
    // fails without RECORD_AUDIO
    record->set(sourceFor(s->cfg.inputPreset), s->cfg.sampleRate, AUDIO_FORMAT_PCM_16_BIT, mask, frames,
            NULL, NULL, 0, false, sessionId);
    if (record->initCheck() != NO_ERROR) return AAUDIO_ERROR_UNAVAILABLE;
    s->record = record;
    s->capacity = record->frameCount();
    s->burst = minFrames;
    return AAUDIO_OK;
}

}  // namespace

extern "C" {

#define CASE_TEXT(x) case x: return #x

const char* AAudio_convertResultToText(aaudio_result_t code) {
    switch (code) {
        CASE_TEXT(AAUDIO_OK);
        CASE_TEXT(AAUDIO_ERROR_DISCONNECTED);
        CASE_TEXT(AAUDIO_ERROR_ILLEGAL_ARGUMENT);
        CASE_TEXT(AAUDIO_ERROR_INTERNAL);
        CASE_TEXT(AAUDIO_ERROR_INVALID_STATE);
        CASE_TEXT(AAUDIO_ERROR_INVALID_HANDLE);
        CASE_TEXT(AAUDIO_ERROR_UNIMPLEMENTED);
        CASE_TEXT(AAUDIO_ERROR_UNAVAILABLE);
        CASE_TEXT(AAUDIO_ERROR_NO_FREE_HANDLES);
        CASE_TEXT(AAUDIO_ERROR_NO_MEMORY);
        CASE_TEXT(AAUDIO_ERROR_NULL);
        CASE_TEXT(AAUDIO_ERROR_TIMEOUT);
        CASE_TEXT(AAUDIO_ERROR_WOULD_BLOCK);
        CASE_TEXT(AAUDIO_ERROR_INVALID_FORMAT);
        CASE_TEXT(AAUDIO_ERROR_OUT_OF_RANGE);
        CASE_TEXT(AAUDIO_ERROR_NO_SERVICE);
        CASE_TEXT(AAUDIO_ERROR_INVALID_RATE);
    }
    return "Unrecognized AAudio error.";
}

const char* AAudio_convertStreamStateToText(aaudio_stream_state_t state) {
    static const char* const names[] = {
        "AAUDIO_STREAM_STATE_UNINITIALIZED", "AAUDIO_STREAM_STATE_UNKNOWN", "AAUDIO_STREAM_STATE_OPEN",
        "AAUDIO_STREAM_STATE_STARTING", "AAUDIO_STREAM_STATE_STARTED", "AAUDIO_STREAM_STATE_PAUSING",
        "AAUDIO_STREAM_STATE_PAUSED", "AAUDIO_STREAM_STATE_FLUSHING", "AAUDIO_STREAM_STATE_FLUSHED",
        "AAUDIO_STREAM_STATE_STOPPING", "AAUDIO_STREAM_STATE_STOPPED", "AAUDIO_STREAM_STATE_CLOSING",
        "AAUDIO_STREAM_STATE_CLOSED", "AAUDIO_STREAM_STATE_DISCONNECTED"
    };
    return state >= 0 && state <= STATE_DISCONNECTED ? names[state] : "Unrecognized AAudio state.";
}

aaudio_result_t AAudio_createStreamBuilder(AAudioStreamBuilder** builder) {
    if (builder == NULL) return AAUDIO_ERROR_NULL;
    AAudioStreamBuilder* b = (AAudioStreamBuilder*) calloc(1, sizeof(*b));
    *builder = b;
    if (b == NULL) return AAUDIO_ERROR_NO_MEMORY;
    b->sharing = SHARING_SHARED;
    b->performance = PERF_NONE;
    b->usage = 1;           // media
    b->contentType = 2;     // music
    b->inputPreset = 6;     // voice recognition
    b->capturePolicy = 1;   // allow by all
    b->sessionId = SESSION_NONE;
    return AAUDIO_OK;
}

#define SETTER(name, type, field) \
    void AAudioStreamBuilder_##name(AAudioStreamBuilder* b, type v) { if (b != NULL) b->field = v; }
SETTER(setDeviceId, int32_t, deviceId)
SETTER(setSampleRate, int32_t, sampleRate)
SETTER(setChannelCount, int32_t, channelCount)
SETTER(setSamplesPerFrame, int32_t, channelCount)
SETTER(setFormat, int32_t, format)
SETTER(setSharingMode, int32_t, sharing)
SETTER(setDirection, int32_t, direction)
SETTER(setBufferCapacityInFrames, int32_t, capacity)
SETTER(setPerformanceMode, int32_t, performance)
SETTER(setUsage, int32_t, usage)
SETTER(setContentType, int32_t, contentType)
SETTER(setInputPreset, int32_t, inputPreset)
SETTER(setAllowedCapturePolicy, int32_t, capturePolicy)    // no playback capture here
SETTER(setSessionId, int32_t, sessionId)
SETTER(setFramesPerDataCallback, int32_t, framesPerCallback)

void AAudioStreamBuilder_setDataCallback(AAudioStreamBuilder* b, AAudioStream_dataCallback callback, void* user) {
    if (b != NULL) { b->dataCallback = callback; b->dataUser = user; }
}

void AAudioStreamBuilder_setErrorCallback(AAudioStreamBuilder* b, AAudioStream_errorCallback callback, void* user) {
    if (b != NULL) { b->errorCallback = callback; b->errorUser = user; }
}

aaudio_result_t AAudioStreamBuilder_openStream(AAudioStreamBuilder* b, AAudioStream** stream) {
    if (stream == NULL) return AAUDIO_ERROR_NULL;
    *stream = NULL;
    if (b == NULL) return AAUDIO_ERROR_NULL;
    if (b->direction != DIRECTION_OUTPUT && b->direction != DIRECTION_INPUT) return AAUDIO_ERROR_ILLEGAL_ARGUMENT;
    if (b->sharing != SHARING_SHARED && b->sharing != SHARING_EXCLUSIVE) return AAUDIO_ERROR_ILLEGAL_ARGUMENT;
    if (b->performance < PERF_NONE || b->performance > PERF_LOW_LATENCY) return AAUDIO_ERROR_ILLEGAL_ARGUMENT;
    if (b->format != FORMAT_UNSPECIFIED && b->format != FORMAT_I16 && b->format != FORMAT_FLOAT) {
        return AAUDIO_ERROR_INVALID_FORMAT;
    }
    if (b->channelCount < 0 || b->channelCount > 2) return AAUDIO_ERROR_OUT_OF_RANGE;
    if (b->sampleRate != 0 && (b->sampleRate < 8000 || b->sampleRate > 192000)) return AAUDIO_ERROR_INVALID_RATE;
    if (b->capacity < 0 || b->framesPerCallback < 0 || b->framesPerCallback > 48000) return AAUDIO_ERROR_OUT_OF_RANGE;

    AAudioStream* s = new AAudioStreamStruct();     // () zeroes the plain members
    s->cfg = *b;
    pthread_mutex_init(&s->lock, NULL);
    if (s->cfg.capacity > 48000) s->cfg.capacity = 48000;   // the per-process audio heap is 1 MB
    if (s->cfg.format == FORMAT_UNSPECIFIED) s->cfg.format = FORMAT_I16;
    int session = 0;
    if (b->sessionId == SESSION_ALLOCATE) session = AudioSystem::newAudioSessionId();
    else if (b->sessionId > 0) session = b->sessionId;

    aaudio_result_t result = b->direction == DIRECTION_OUTPUT ? openOutput(s, session) : openInput(s, session);
    if (result == AAUDIO_OK) {
        if (b->sessionId == SESSION_NONE) s->cfg.sessionId = SESSION_NONE;
        else if (b->direction == DIRECTION_INPUT) s->cfg.sessionId = session;
        if (s->cfg.performance == PERF_LOW_LATENCY) s->cfg.performance = PERF_NONE;
        s->bufferSize = s->capacity;
        s->frameBytes = s->cfg.channelCount * (s->cfg.format == FORMAT_FLOAT ? 4 : 2);
        int64_t burstNs = (int64_t) s->burst * 1000000000LL / s->cfg.sampleRate;
        s->stallNs = burstNs * 3 + 20000000LL;
        s->pollUs = burstNs / 2000 < 2000 ? 2000 : (useconds_t) (burstNs / 2000);
        if (b->dataCallback != NULL) {
            int32_t frames = b->framesPerCallback > 0 ? b->framesPerCallback : s->burst;
            s->callbackBuffer = calloc(frames, s->frameBytes);
            if (s->callbackBuffer == NULL) result = AAUDIO_ERROR_NO_MEMORY;
        }
    }
    if (result != AAUDIO_OK) {
        ALOGW("openStream failed: %s", AAudio_convertResultToText(result));
        destroy(s);
        return result;
    }
    s->state = STATE_OPEN;
    *stream = s;
    return AAUDIO_OK;
}

aaudio_result_t AAudioStreamBuilder_delete(AAudioStreamBuilder* b) {
    if (b == NULL) return AAUDIO_ERROR_NULL;
    free(b);
    return AAUDIO_OK;
}

#define CHECK_STREAM(s) if ((s) == NULL) return AAUDIO_ERROR_NULL

aaudio_result_t AAudioStream_close(AAudioStream* s) {
    CHECK_STREAM(s);
    {
        Lock l(&s->lock);
        if (s->state == STATE_STARTED || s->state == STATE_PAUSED) halt(s);
        s->state = STATE_CLOSING;
    }
    if (s->hasThread) {
        if (onCallbackThread(s)) {          // forbidden by the API, but must not crash
            s->deleteOnExit = true;
            pthread_detach(s->thread);
            return AAUDIO_OK;
        }
        pthread_join(s->thread, NULL);
    }
    destroy(s);
    return AAUDIO_OK;
}

aaudio_result_t AAudioStream_requestStart(AAudioStream* s) {
    CHECK_STREAM(s);
    const bool self = onCallbackThread(s);
    pthread_t old;
    bool join = false;
    {
        Lock l(&s->lock);
        int32_t st = s->state;
        if (st != STATE_OPEN && st != STATE_PAUSED && st != STATE_STOPPED && st != STATE_FLUSHED) {
            return AAUDIO_ERROR_INVALID_STATE;
        }
        if (s->hasThread && !self) {        // the thread of the last run has seen the stop or is about to
            old = s->thread;
            join = true;
            s->hasThread = false;
        }
    }
    if (join) pthread_join(old, NULL);
    Lock l(&s->lock);
    if (s->state == STATE_STARTED) return AAUDIO_ERROR_INVALID_STATE;
    if (isOutput(s)) {
        s->track->start();
        if (s->track->stopped()) return AAUDIO_ERROR_INTERNAL;
        uint32_t pos = 0;
        s->track->getPosition(&pos);
        s->lastPos = pos;
        s->startConsumed = s->framesRead;
        s->starving = false;
        s->lastMoveNs = nowNs();
    } else if (s->record->start() != NO_ERROR) {
        return AAUDIO_ERROR_INTERNAL;
    }
    s->state = STATE_STARTED;
    if (s->cfg.dataCallback != NULL && !self) {
        if (pthread_create(&s->thread, NULL, callbackThread, s) != 0) {
            halt(s);
            s->state = STATE_STOPPED;
            return AAUDIO_ERROR_NO_FREE_HANDLES;
        }
        s->hasThread = true;
    }
    return AAUDIO_OK;
}

aaudio_result_t AAudioStream_requestPause(AAudioStream* s) {
    CHECK_STREAM(s);
    if (!isOutput(s)) return AAUDIO_ERROR_UNIMPLEMENTED;
    Lock l(&s->lock);
    if (s->state == STATE_PAUSED) return AAUDIO_OK;
    if (s->state != STATE_STARTED) return AAUDIO_ERROR_INVALID_STATE;
    updateOutput(s);
    s->track->pause();
    s->state = STATE_PAUSED;
    return AAUDIO_OK;
}

aaudio_result_t AAudioStream_requestFlush(AAudioStream* s) {
    CHECK_STREAM(s);
    if (!isOutput(s)) return AAUDIO_ERROR_UNIMPLEMENTED;
    Lock l(&s->lock);
    int32_t st = s->state;
    if (st != STATE_OPEN && st != STATE_PAUSED && st != STATE_STOPPED && st != STATE_FLUSHED) {
        return AAUDIO_ERROR_INVALID_STATE;
    }
    s->track->flush();
    s->framesRead = s->framesWritten;
    s->lastPos = 0;
    s->state = STATE_FLUSHED;
    return AAUDIO_OK;
}

aaudio_result_t AAudioStream_requestStop(AAudioStream* s) {
    CHECK_STREAM(s);
    Lock l(&s->lock);
    int32_t st = s->state;
    if (st == STATE_STOPPED || st == STATE_DISCONNECTED) return AAUDIO_OK;
    if (st >= STATE_CLOSING) return AAUDIO_ERROR_INVALID_STATE;
    halt(s);
    s->state = STATE_STOPPED;   // the callback thread leaves at its next step; not joined here (the app may hold a lock it needs)
    return AAUDIO_OK;
}

aaudio_stream_state_t AAudioStream_getState(AAudioStream* s) {
    CHECK_STREAM(s);
    return s->state;
}

aaudio_result_t AAudioStream_waitForStateChange(AAudioStream* s, aaudio_stream_state_t inputState,
        aaudio_stream_state_t* nextState, int64_t timeoutNanoseconds) {
    CHECK_STREAM(s);
    const int64_t start = nowNs();
    int32_t state = s->state;
    while (state == inputState && nowNs() - start < timeoutNanoseconds) {
        usleep(5000);
        state = s->state;
    }
    if (nextState != NULL) *nextState = state;
    return state == inputState ? AAUDIO_ERROR_TIMEOUT : AAUDIO_OK;
}

aaudio_result_t AAudioStream_read(AAudioStream* s, void* buffer, int32_t numFrames, int64_t timeoutNanoseconds) {
    CHECK_STREAM(s);
    if (isOutput(s)) return AAUDIO_ERROR_UNIMPLEMENTED;
    return transfer(s, buffer, numFrames, timeoutNanoseconds);
}

aaudio_result_t AAudioStream_write(AAudioStream* s, const void* buffer, int32_t numFrames, int64_t timeoutNanoseconds) {
    CHECK_STREAM(s);
    if (!isOutput(s)) return AAUDIO_ERROR_UNIMPLEMENTED;
    return transfer(s, (void*) buffer, numFrames, timeoutNanoseconds);
}

aaudio_result_t AAudioStream_setBufferSizeInFrames(AAudioStream* s, int32_t numFrames) {
    CHECK_STREAM(s);
    if (!isOutput(s)) return AAUDIO_ERROR_UNIMPLEMENTED;
    Lock l(&s->lock);
    int32_t min = s->burst * 2 < s->capacity ? s->burst * 2 : s->capacity;  // less than two mixer periods never plays cleanly
    s->bufferSize = numFrames < min ? min : numFrames > s->capacity ? s->capacity : numFrames;
    return s->bufferSize;
}

#define GETTER(type, name, expr) type AAudioStream_##name(AAudioStream* s) { CHECK_STREAM(s); return expr; }
GETTER(int32_t, getBufferSizeInFrames, s->bufferSize)
GETTER(int32_t, getFramesPerBurst, s->burst)
GETTER(int32_t, getBufferCapacityInFrames, s->capacity)
GETTER(int32_t, getFramesPerDataCallback, s->cfg.framesPerCallback)
GETTER(int32_t, getXRunCount, s->xruns)
GETTER(int32_t, getSampleRate, s->cfg.sampleRate)
GETTER(int32_t, getChannelCount, s->cfg.channelCount)
GETTER(int32_t, getSamplesPerFrame, s->cfg.channelCount)
GETTER(int32_t, getDeviceId, 0)
GETTER(int32_t, getFormat, s->cfg.format)
GETTER(int32_t, getSharingMode, SHARING_SHARED)
GETTER(int32_t, getPerformanceMode, s->cfg.performance)
GETTER(int32_t, getDirection, s->cfg.direction)
GETTER(int32_t, getSessionId, s->cfg.sessionId)
GETTER(int32_t, getUsage, s->cfg.usage)
GETTER(int32_t, getContentType, s->cfg.contentType)
GETTER(int32_t, getInputPreset, s->cfg.inputPreset)
GETTER(int32_t, getAllowedCapturePolicy, s->cfg.capturePolicy)

int64_t AAudioStream_getFramesWritten(AAudioStream* s) {
    CHECK_STREAM(s);
    Lock l(&s->lock);
    return s->framesWritten;
}

int64_t AAudioStream_getFramesRead(AAudioStream* s) {
    CHECK_STREAM(s);
    Lock l(&s->lock);
    if (isOutput(s) && s->state < STATE_CLOSING) updateOutput(s);
    return s->framesRead;
}

aaudio_result_t AAudioStream_getTimestamp(AAudioStream* s, clockid_t clockid, int64_t* framePosition,
        int64_t* timeNanoseconds) {
    CHECK_STREAM(s);
    if (framePosition == NULL || timeNanoseconds == NULL) return AAUDIO_ERROR_NULL;
    if (clockid != CLOCK_MONOTONIC && clockid != 7 /* CLOCK_BOOTTIME */) return AAUDIO_ERROR_ILLEGAL_ARGUMENT;
    Lock l(&s->lock);
    if (s->state != STATE_STARTED) return AAUDIO_ERROR_INVALID_STATE;
    int64_t position = s->framesRead;
    if (isOutput(s)) {
        updateOutput(s);
        // latency() is the whole track buffer plus the mixer and HAL part; only the latter is between read and heard
        int32_t ms = (int32_t) s->track->latency() - (int32_t) ((int64_t) s->capacity * 1000 / s->cfg.sampleRate);
        position = s->framesRead - (int64_t) (ms > 0 ? ms : 0) * s->cfg.sampleRate / 1000;
    }
    if (position <= 0) return AAUDIO_ERROR_INVALID_STATE;
    *framePosition = position;
    *timeNanoseconds = nowNs(clockid);
    return AAUDIO_OK;
}

}  // extern "C"
