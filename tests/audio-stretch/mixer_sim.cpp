// models the client ring, Track::framesReady/getNextBuffer/releaseBuffer and MixerThread::prepareTracks_l
#include <stdio.h>
#include <stdlib.h>
#include <assert.h>
#include <vector>
#include "JbrTimeStretch.h"
using android::JbrTimeStretch;

int main() {
    int bad = 0;
    const int rate = 44100;
    const int periods[] = { 256, 1024, 2048 };
    const int rings[] = { 2, 3, 4, 8 };          // client buffer in mixer periods
    const int speeds[] = { 500, 1000, 1500, 2000 };
    for (int p = 0; p < 3; p++) for (int r = 0; r < 4; r++) for (int k = 0; k < 4; k++) {
        const size_t period = periods[p], cap = period * rings[r];
        const int speed = speeds[k];
        JbrTimeStretch s(2, rate);
        s.setSpeed(speed);
        size_t ring = cap, mixed = 0, consumed = 0, silent = 0, cycles = 2000;
        std::vector<int16_t> chunk(cap * 2 + 40000);
        bool wasReady = false;
        for (size_t c = 0; c < cycles; c++) {
            // framesReady()
            size_t ready = ring >= cap ? cap : s.framesReady(ring);
            size_t minFrames = wasReady ? (period < cap ? period : cap) : 1;
            wasReady = ready >= minFrames;
            size_t need = period;
            while (wasReady && need > 0) {
                // getNextBuffer()
                int spins = 0;
                bool ok = true;
                for (;;) {
                    while (s.wanted() > 0) {
                        assert(++spins < 100000);
                        size_t want = s.wanted();
                        size_t got = want < ring ? want : ring;
                        if (got == 0) break;
                        s.write(&chunk[0], got);
                        ring -= got;
                        consumed += got;
                    }
                    if (s.available() > 0) break;
                    if (!s.canStep()) { ok = false; break; }
                    s.step();
                }
                if (!ok) break;
                size_t take = need < s.available() ? need : s.available();
                assert(take > 0);
                s.consume(take);
                need -= take;
                mixed += take;
            }
            silent += need;
            ring = cap;   // the client thread refills once per mixer period
        }
        double got = mixed / (double) (cycles * period);
        double used = consumed / (double) (mixed ? mixed : 1);
        // a ring smaller than speed periods cannot keep up (same on Android: a bigger buffer is needed)
        bool enough = rings[r] * 1000 >= speed;
        bool fail = (enough && got < 0.97) || mixed == 0 || used < speed / 1000.0 * 0.97 || used > speed / 1000.0 * 1.06;
        if (fail) bad++;
        if (fail || (p == 1 && r == 0)) {
            printf("%s period=%zu ring=%zu speed=%d filled=%.3f source/output=%.3f\n",
                    fail ? "FAIL" : "ok  ", period, cap, speed, got, used);
        }
    }
    printf("%d failures\n", bad);
    return bad != 0;
}
