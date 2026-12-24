// Host test of JbrTimeStretch.h:
//   c++ -O2 -fsanitize=address,undefined -I artifacts/stage-sY/frameworks/av/services/audioflinger \
//       timestretch_test.cpp -o ts && ./ts
#include <assert.h>
#include <math.h>
#include <stdio.h>
#include <vector>
#include "JbrTimeStretch.h"

using android::JbrTimeStretch;

// feed input in uneven chunks and read in uneven chunks, as the mixer does
static std::vector<int16_t> run(const std::vector<int16_t>& in, int ch, int rate, int speed) {
    JbrTimeStretch s(ch, rate);
    assert(s.ok());
    s.setSpeed(speed);
    std::vector<int16_t> out;
    size_t pos = 0, frames = in.size() / ch, n = 0;
    for (;;) {
        if (s.available() == 0) {
            while (!s.canStep()) {
                size_t want = s.wanted();
                assert(want > 0);
                if (want > 37 + n % 911) want = 37 + n % 911;
                if (want > frames - pos) want = frames - pos;
                if (want == 0) return out;
                s.write(&in[pos * ch], want);
                pos += want;
                n += 131;
            }
            size_t before = s.framesReady(0);
            s.step();
            assert(before > 0 && s.available() > 0);
        }
        size_t take = 1 + n % 700;
        if (take > s.available()) take = s.available();
        out.insert(out.end(), s.out(), s.out() + take * ch);
        s.consume(take);
        n += 77;
    }
}

static double frequency(const std::vector<int16_t>& d, int ch, int channel, int rate) {
    size_t crossings = 0, first = 0, last = 0;
    for (size_t i = 1; i < d.size() / ch; i++) {
        if (d[(i - 1) * ch + channel] < 0 && d[i * ch + channel] >= 0) {
            if (!crossings) first = i;
            last = i;
            crossings++;
        }
    }
    return (crossings - 1) * (double) rate / (last - first);
}

int main() {
    const int rates[] = { 8000, 22050, 44100, 48000 };
    const int speeds[] = { 250, 500, 800, 1000, 1250, 1500, 2000, 3000, 4000 };
    int bad = 0;
    for (int r = 0; r < 4; r++) {
        for (int ch = 1; ch <= 2; ch++) {
            const int rate = rates[r];
            std::vector<int16_t> in(rate * 4 * ch);
            for (size_t i = 0; i < in.size() / ch; i++) {
                for (int c = 0; c < ch; c++) {
                    in[i * ch + c] = (int16_t)(12000 * sin(2 * M_PI * 440 * i / rate));
                }
            }
            for (int k = 0; k < 9; k++) {
                std::vector<int16_t> out = run(in, ch, rate, speeds[k]);
                double ratio = (out.size() / (double) ch) / (in.size() / (double) ch) * speeds[k] / 1000.0;
                double f = frequency(out, ch, ch - 1, rate);
                int maxStep = 0;
                for (size_t i = ch; i < out.size(); i++) {
                    int d = abs(out[i] - out[i - ch]);
                    if (d > maxStep) maxStep = d;
                }
                int sineStep = (int)(12000 * 2 * M_PI * 440 / rate) + 1;
                bool fail = fabs(ratio - 1) > 0.06 || fabs(f - 440) > 6 || maxStep > sineStep * 13 / 10;
                if (fail) bad++;
                if (fail || (rate == 44100 && ch == 2)) {
                    printf("%s rate=%d ch=%d speed=%d length-ratio=%.3f freq=%.1f maxStep=%d (sine %d)\n",
                            fail ? "FAIL" : "ok  ", rate, ch, speeds[k], ratio, f, maxStep, sineStep);
                }
                if (speeds[k] == 1000) assert(memcmp(&out[0], &in[0], out.size() * 2) == 0);   // identity
            }
        }
    }
    printf("%d failures\n", bad);
    return bad != 0;
}
