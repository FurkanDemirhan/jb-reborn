# API tracker summary

Generated 2026-12-17 by scripts/api-tracker.py from the built jars (newest: 2026-12-16).
Percentages are of members (methods, constructors, fields, constants); absent constants are counted apart.
'implemented' means the code exists, not that it was verified against Android 10 behaviour. Overloads share one row.
Behaviour check (BEHAVIOUR.md): match 5015, ran 658, untested 479, tostring 208, lenient 117, differs 70, crash 3, timeout 1.

| area | members | base | done | partial | stub | missing | % implemented | % stubbed | % missing | missing constants (harmless) |
|---|---|---|---|---|---|---|---|---|---|---|
| ALL Android 10 public API | 52697 | 30653 | 13445 | 268 | 5426 | 2905 | 83.7 | 10.8 | 5.5 | 4608 |
| IN SCOPE only | 43374 | 27057 | 11198 | 266 | 4477 | 376 | 88.2 | 10.9 | 0.9 | 2192 |
| in scope, used by a corpus app | 16331 | 11109 | 3319 | 194 | 1699 | 10 | 88.3 | 11.6 | 0.1 | 0 |
| decision needed (resource ids) | 2169 | 1805 | 364 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 375 |
| out of scope | 7154 | 1791 | 1883 | 2 | 949 | 2529 | 51.4 | 13.3 | 35.4 | 2041 |
| added after 4.2.2 (in scope) | 16317 | 0 | 11198 | 266 | 4477 | 376 | 68.6 | 29.1 | 2.3 | 2192 |

## In scope, by package (most work left first)

| area | members | base | done | partial | stub | missing | % implemented | % stubbed | % missing | missing constants (harmless) |
|---|---|---|---|---|---|---|---|---|---|---|
| android.media | 2070 | 1037 | 606 | 24 | 402 | 1 | 79.4 | 20.6 | 0.0 | 482 |
| android.app | 2186 | 1260 | 526 | 22 | 357 | 21 | 81.7 | 17.3 | 1.0 | 90 |
| android.view | 2635 | 1983 | 304 | 15 | 325 | 8 | 86.8 | 12.9 | 0.3 | 204 |
| android.widget | 1976 | 1549 | 106 | 49 | 269 | 3 | 83.8 | 16.1 | 0.2 | 4 |
| android.opengl | 2602 | 1396 | 938 | 0 | 268 | 0 | 89.7 | 10.3 | 0.0 | 0 |
| android.telephony | 964 | 303 | 422 | 3 | 224 | 12 | 75.2 | 23.5 | 1.2 | 117 |
| android.graphics | 1026 | 621 | 212 | 33 | 159 | 1 | 81.2 | 18.7 | 0.1 | 25 |
| android.media.audiofx | 367 | 191 | 20 | 0 | 6 | 150 | 57.5 | 1.6 | 40.9 | 6 |
| android.renderscript | 682 | 462 | 95 | 4 | 26 | 95 | 81.7 | 4.4 | 13.9 | 0 |
| android.graphics.drawable | 428 | 225 | 90 | 2 | 111 | 0 | 73.6 | 26.4 | 0.0 | 4 |
| android.os | 989 | 721 | 158 | 6 | 103 | 1 | 88.9 | 11.0 | 0.1 | 108 |
| android.service.notification | 196 | 0 | 88 | 0 | 106 | 2 | 44.9 | 54.1 | 1.0 | 0 |
| android.view.accessibility | 402 | 187 | 109 | 1 | 105 | 0 | 73.6 | 26.4 | 0.0 | 37 |
| android.content.pm | 811 | 433 | 274 | 3 | 100 | 1 | 87.2 | 12.7 | 0.1 | 155 |
| android.text.style | 371 | 188 | 95 | 1 | 87 | 0 | 76.3 | 23.7 | 0.0 | 3 |
| android.bluetooth.le | 212 | 0 | 129 | 6 | 77 | 0 | 60.8 | 39.2 | 0.0 | 0 |
| android.print | 238 | 0 | 155 | 1 | 82 | 0 | 65.1 | 34.9 | 0.0 | 0 |
| android.view.textclassifier | 253 | 0 | 170 | 0 | 78 | 5 | 67.2 | 30.8 | 2.0 | 0 |
| android.bluetooth | 603 | 335 | 186 | 0 | 82 | 0 | 86.4 | 13.6 | 0.0 | 151 |
| android.content | 1294 | 1064 | 150 | 14 | 64 | 2 | 93.8 | 6.0 | 0.2 | 121 |
| android.net | 556 | 298 | 179 | 4 | 74 | 1 | 85.8 | 14.0 | 0.2 | 17 |
| android.transition | 161 | 0 | 87 | 0 | 74 | 0 | 54.0 | 46.0 | 0.0 | 0 |
| android.app.assist | 94 | 0 | 21 | 0 | 73 | 0 | 22.3 | 77.7 | 0.0 | 0 |
| java.lang | 1236 | 909 | 263 | 1 | 62 | 1 | 94.8 | 5.1 | 0.1 | 7 |
| android.webkit | 546 | 377 | 109 | 5 | 55 | 0 | 89.0 | 11.0 | 0.0 | 19 |
| android.provider | 1966 | 1506 | 401 | 1 | 49 | 9 | 97.0 | 2.5 | 0.5 | 306 |
| android.app.admin | 163 | 40 | 70 | 4 | 47 | 2 | 67.5 | 31.3 | 1.2 | 9 |
| android.app.usage | 146 | 0 | 93 | 0 | 53 | 0 | 63.7 | 36.3 | 0.0 | 0 |
| android.net.wifi | 301 | 152 | 96 | 2 | 51 | 0 | 82.4 | 17.6 | 0.0 | 23 |
| android.telephony.data | 69 | 0 | 26 | 0 | 43 | 0 | 37.7 | 62.3 | 0.0 | 0 |
| android.media.midi | 73 | 0 | 33 | 0 | 40 | 0 | 45.2 | 54.8 | 0.0 | 0 |
| android.view.contentcapture | 50 | 0 | 10 | 0 | 40 | 0 | 20.0 | 80.0 | 0.0 | 0 |
| android.hardware | 413 | 314 | 60 | 2 | 37 | 0 | 90.6 | 9.4 | 0.0 | 48 |
| android.printservice | 55 | 0 | 16 | 0 | 39 | 0 | 29.1 | 70.9 | 0.0 | 0 |
| android.net.wifi.hotspot2.pps | 56 | 0 | 18 | 4 | 34 | 0 | 32.1 | 67.9 | 0.0 | 0 |
| android.preference | 284 | 243 | 4 | 9 | 16 | 12 | 87.0 | 8.8 | 4.2 | 0 |
| android.text | 421 | 342 | 42 | 5 | 32 | 0 | 91.2 | 8.8 | 0.0 | 24 |
| java.awt.font | 121 | 85 | 0 | 0 | 0 | 36 | 70.2 | 0.0 | 29.8 | 0 |
| android.accessibilityservice | 130 | 60 | 35 | 0 | 35 | 0 | 73.1 | 26.9 | 0.0 | 15 |
| android.graphics.text | 41 | 0 | 8 | 0 | 33 | 0 | 19.5 | 80.5 | 0.0 | 0 |
| java.util | 1123 | 820 | 271 | 0 | 32 | 0 | 97.2 | 2.8 | 0.0 | 0 |
| android.media.browse | 34 | 0 | 5 | 0 | 29 | 0 | 14.7 | 85.3 | 0.0 | 0 |
| android.app.slice | 110 | 0 | 82 | 0 | 28 | 0 | 74.5 | 25.5 | 0.0 | 0 |
| android.service.quicksettings | 34 | 0 | 8 | 0 | 26 | 0 | 23.5 | 76.5 | 0.0 | 0 |
| android.speech.tts | 132 | 83 | 24 | 5 | 20 | 0 | 81.1 | 18.9 | 0.0 | 13 |
| android.companion | 41 | 0 | 17 | 0 | 24 | 0 | 41.5 | 58.5 | 0.0 | 0 |
| android.se.omapi | 25 | 0 | 1 | 0 | 24 | 0 | 4.0 | 96.0 | 0.0 | 0 |
| android.view.inputmethod | 325 | 253 | 49 | 1 | 21 | 1 | 92.9 | 6.8 | 0.3 | 4 |
| android.location | 368 | 188 | 158 | 2 | 18 | 2 | 94.0 | 5.4 | 0.5 | 2 |
| android.accounts | 121 | 100 | 3 | 2 | 16 | 0 | 85.1 | 14.9 | 0.0 | 13 |
| android.animation | 203 | 158 | 27 | 2 | 15 | 1 | 91.1 | 8.4 | 0.5 | 1 |
| android.os.storage | 42 | 14 | 11 | 1 | 16 | 0 | 59.5 | 40.5 | 0.0 | 3 |
| android.app.job | 114 | 0 | 99 | 0 | 15 | 0 | 86.8 | 13.2 | 0.0 | 0 |
| android.content.res | 235 | 212 | 8 | 0 | 14 | 1 | 93.6 | 6.0 | 0.4 | 18 |
| android.security | 56 | 10 | 31 | 1 | 14 | 0 | 73.2 | 26.8 | 0.0 | 5 |
| android.service.media | 24 | 0 | 9 | 1 | 14 | 0 | 37.5 | 62.5 | 0.0 | 0 |
| java.lang.reflect | 169 | 134 | 20 | 0 | 12 | 3 | 91.1 | 7.1 | 1.8 | 0 |
| android.hardware.usb | 124 | 100 | 10 | 4 | 10 | 0 | 88.7 | 11.3 | 0.0 | 0 |
| java.nio.channels | 198 | 120 | 65 | 0 | 10 | 3 | 93.4 | 5.1 | 1.5 | 0 |
| android.mtp | 175 | 107 | 56 | 1 | 11 | 0 | 93.1 | 6.9 | 0.0 | 38 |
| android.telephony.emergency | 29 | 0 | 17 | 0 | 12 | 0 | 58.6 | 41.4 | 0.0 | 0 |
| android.graphics.pdf | 27 | 0 | 17 | 0 | 10 | 0 | 63.0 | 37.0 | 0.0 | 0 |
| android.hardware.display | 18 | 8 | 0 | 0 | 10 | 0 | 44.4 | 55.6 | 0.0 | 5 |
| android.util | 509 | 330 | 169 | 1 | 9 | 0 | 98.0 | 2.0 | 0.0 | 18 |
| android.database.sqlite | 177 | 145 | 23 | 0 | 9 | 0 | 94.9 | 5.1 | 0.0 | 0 |
| android.inputmethodservice | 228 | 218 | 1 | 3 | 6 | 0 | 96.1 | 3.9 | 0.0 | 1 |
| android.service.voice | 22 | 0 | 13 | 0 | 9 | 0 | 59.1 | 40.9 | 0.0 | 0 |
| android.app.backup | 49 | 41 | 0 | 1 | 7 | 0 | 83.7 | 16.3 | 0.0 | 2 |
| android.appwidget | 102 | 87 | 7 | 0 | 8 | 0 | 92.2 | 7.8 | 0.0 | 9 |
| android.media.projection | 8 | 0 | 0 | 0 | 8 | 0 | 0.0 | 100.0 | 0.0 | 0 |
| android.security.keystore | 153 | 0 | 145 | 0 | 8 | 0 | 94.8 | 5.2 | 0.0 | 0 |
| android.net.wifi.p2p | 115 | 96 | 12 | 0 | 7 | 0 | 93.9 | 6.1 | 0.0 | 5 |
| java.security | 391 | 356 | 28 | 0 | 5 | 2 | 98.2 | 1.3 | 0.5 | 0 |
| java.util.concurrent | 623 | 337 | 279 | 0 | 7 | 0 | 98.9 | 1.1 | 0.0 | 0 |
| android.net.wifi.hotspot2 | 9 | 0 | 3 | 1 | 5 | 0 | 33.3 | 66.7 | 0.0 | 0 |
| android.nfc | 83 | 66 | 11 | 0 | 6 | 0 | 92.8 | 7.2 | 0.0 | 12 |
| java.net | 566 | 539 | 21 | 1 | 5 | 0 | 98.9 | 1.1 | 0.0 | 0 |
| java.nio.file.spi | 29 | 0 | 23 | 1 | 5 | 0 | 79.3 | 20.7 | 0.0 | 0 |
| android.text.method | 148 | 143 | 0 | 5 | 0 | 0 | 96.6 | 3.4 | 0.0 | 0 |
| java.security.cert | 323 | 258 | 60 | 2 | 3 | 0 | 98.5 | 1.5 | 0.0 | 0 |
| android.net.ssl | 4 | 0 | 0 | 0 | 4 | 0 | 0.0 | 100.0 | 0.0 | 0 |
| android.service.dreams | 42 | 37 | 1 | 2 | 2 | 0 | 90.5 | 9.5 | 0.0 | 0 |
| android.service.vr | 5 | 0 | 1 | 0 | 4 | 0 | 20.0 | 80.0 | 0.0 | 0 |
| android.system | 650 | 0 | 646 | 0 | 4 | 0 | 99.4 | 0.6 | 0.0 | 0 |
| android.app.role | 11 | 0 | 8 | 0 | 3 | 0 | 72.7 | 27.3 | 0.0 | 0 |
| android.graphics.drawable.shapes | 24 | 21 | 0 | 0 | 3 | 0 | 87.5 | 12.5 | 0.0 | 0 |
| android.media.session | 189 | 0 | 186 | 0 | 3 | 0 | 98.4 | 1.6 | 0.0 | 0 |
| android.net.http | 44 | 41 | 0 | 0 | 3 | 0 | 93.2 | 6.8 | 0.0 | 0 |
| android.os.health | 110 | 0 | 107 | 0 | 3 | 0 | 97.3 | 2.7 | 0.0 | 0 |
| android.print.pdf | 5 | 0 | 2 | 0 | 3 | 0 | 40.0 | 60.0 | 0.0 | 0 |
| java.util.regex | 51 | 45 | 3 | 3 | 0 | 0 | 94.1 | 5.9 | 0.0 | 0 |
| java.util.zip | 296 | 122 | 171 | 2 | 1 | 0 | 99.0 | 1.0 | 0.0 | 0 |
| android.graphics.fonts | 39 | 0 | 37 | 0 | 2 | 0 | 94.9 | 5.1 | 0.0 | 0 |
| android.hardware.fingerprint | 30 | 0 | 28 | 0 | 2 | 0 | 93.3 | 6.7 | 0.0 | 0 |
| android.net.nsd | 40 | 37 | 1 | 0 | 2 | 0 | 95.0 | 5.0 | 0.0 | 0 |
| android.service.chooser | 15 | 0 | 13 | 0 | 2 | 0 | 86.7 | 13.3 | 0.0 | 0 |
| android.service.wallpaper | 29 | 25 | 2 | 0 | 2 | 0 | 93.1 | 6.9 | 0.0 | 0 |
| java.util.logging | 144 | 141 | 1 | 2 | 0 | 0 | 98.6 | 1.4 | 0.0 | 0 |
| android.database | 304 | 297 | 6 | 0 | 1 | 0 | 99.7 | 0.3 | 0.0 | 0 |
| android.gesture | 127 | 126 | 0 | 1 | 0 | 0 | 99.2 | 0.8 | 0.0 | 0 |
| android.net.wifi.hotspot2.omadm | 1 | 0 | 0 | 0 | 1 | 0 | 0.0 | 100.0 | 0.0 | 0 |
| android.speech | 82 | 81 | 0 | 0 | 1 | 0 | 98.8 | 1.2 | 0.0 | 1 |
| android.text.format | 122 | 121 | 0 | 0 | 1 | 0 | 99.2 | 0.8 | 0.0 | 0 |
| android.view.inspector | 40 | 0 | 39 | 0 | 1 | 0 | 97.5 | 2.5 | 0.0 | 0 |
| android.view.textservice | 62 | 60 | 1 | 0 | 1 | 0 | 98.4 | 1.6 | 0.0 | 0 |
| java.lang.ref | 11 | 10 | 0 | 0 | 1 | 0 | 90.9 | 9.1 | 0.0 | 0 |
| java.time.temporal | 152 | 0 | 151 | 0 | 1 | 0 | 99.3 | 0.7 | 0.0 | 0 |
| android | 111 | 109 | 2 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 61 |
| android.drm | 139 | 138 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.hardware.input | 9 | 9 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.media.effect | 39 | 39 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.rtp | 40 | 40 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.sip | 133 | 133 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.wifi.p2p.nsd | 13 | 13 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.nfc.tech | 141 | 101 | 40 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.os.strictmode | 1 | 0 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.sax | 12 | 12 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.restrictions | 3 | 0 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.textservice | 13 | 13 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.telephony.cdma | 10 | 10 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.telephony.gsm | 65 | 65 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.text.util | 27 | 27 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.view.animation | 162 | 159 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| dalvik.annotation | 4 | 0 | 4 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| dalvik.bytecode | 278 | 278 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 6 |
| dalvik.system | 14 | 12 | 2 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.beans | 19 | 19 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.io | 515 | 511 | 4 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.lang.annotation | 27 | 22 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.math | 111 | 111 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio | 140 | 140 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.channels.spi | 43 | 38 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.charset | 92 | 86 | 6 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.charset.spi | 3 | 3 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.file | 182 | 0 | 182 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.file.attribute | 96 | 0 | 96 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.acl | 28 | 28 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.interfaces | 34 | 34 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.spec | 98 | 97 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.sql | 758 | 758 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.text | 363 | 363 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time | 559 | 0 | 559 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time.format | 105 | 0 | 105 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time.zone | 41 | 0 | 41 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.concurrent.atomic | 210 | 136 | 74 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.concurrent.locks | 175 | 150 | 25 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.function | 78 | 0 | 78 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.jar | 252 | 91 | 161 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.prefs | 105 | 105 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.stream | 207 | 0 | 207 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.apache.http.conn | 1 | 1 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.apache.http.conn.scheme | 5 | 5 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.apache.http.conn.ssl | 29 | 29 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.apache.http.params | 34 | 34 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.json | 76 | 74 | 2 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.w3c.dom | 220 | 220 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.w3c.dom.ls | 62 | 62 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.xml.sax | 96 | 96 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.xml.sax.ext | 41 | 41 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.xml.sax.helpers | 143 | 143 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.xmlpull.v1 | 96 | 96 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| org.xmlpull.v1.sax2 | 38 | 38 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
