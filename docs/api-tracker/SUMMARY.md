# API tracker summary

Generated 2026-12-26 by scripts/api-tracker.py from the built jars (newest: 2026-12-25).
Percentages are of members (methods, constructors, fields, constants); absent constants are counted apart.
'implemented' means the code exists, not that it was verified against Android 10 behaviour. Overloads share one row.
Behaviour check (BEHAVIOUR.md): match 12713, untested 1028, differs 463, ran 314, lenient 180, tostring 144, timeout 4, crash 1.

| area | members | base | done | partial | stub | missing | % implemented | % stubbed | % missing | missing constants (harmless) |
|---|---|---|---|---|---|---|---|---|---|---|
| ALL Android 10 public API | 54273 | 30749 | 23144 | 1 | 192 | 187 | 99.3 | 0.4 | 0.3 | 3032 |
| IN SCOPE only | 43461 | 27153 | 16187 | 1 | 101 | 19 | 99.7 | 0.2 | 0.0 | 2105 |
| in scope, used by a corpus app | 16331 | 11177 | 5132 | 1 | 21 | 0 | 99.9 | 0.1 | 0.0 | 0 |
| decision needed (resource ids) | 2172 | 1805 | 367 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 372 |
| out of scope | 8640 | 1791 | 6590 | 0 | 91 | 168 | 97.0 | 1.1 | 1.9 | 555 |
| added after 4.2.2 (in scope) | 16308 | 0 | 16187 | 1 | 101 | 19 | 99.3 | 0.6 | 0.1 | 2105 |

## In scope, by package (most work left first)

| area | members | base | done | partial | stub | missing | % implemented | % stubbed | % missing | missing constants (harmless) |
|---|---|---|---|---|---|---|---|---|---|---|
| android.view | 2648 | 1989 | 636 | 0 | 21 | 2 | 99.1 | 0.8 | 0.1 | 191 |
| android.media | 2079 | 1043 | 1023 | 0 | 12 | 1 | 99.4 | 0.6 | 0.0 | 473 |
| android.app | 2191 | 1267 | 913 | 0 | 9 | 2 | 99.5 | 0.4 | 0.1 | 85 |
| android.telephony | 969 | 303 | 655 | 0 | 6 | 5 | 98.9 | 0.6 | 0.5 | 112 |
| android.content.pm | 816 | 433 | 373 | 0 | 10 | 0 | 98.8 | 1.2 | 0.0 | 150 |
| android.hardware.usb | 124 | 104 | 13 | 0 | 7 | 0 | 94.4 | 5.6 | 0.0 | 0 |
| android.app.slice | 110 | 0 | 105 | 0 | 5 | 0 | 95.5 | 4.5 | 0.0 | 0 |
| android.content.res | 235 | 212 | 19 | 0 | 4 | 0 | 98.3 | 1.7 | 0.0 | 18 |
| android.graphics | 1026 | 622 | 400 | 0 | 4 | 0 | 99.6 | 0.4 | 0.0 | 25 |
| android.provider | 1973 | 1507 | 462 | 0 | 4 | 0 | 99.8 | 0.2 | 0.0 | 299 |
| android.media.session | 189 | 0 | 186 | 0 | 3 | 0 | 98.4 | 1.6 | 0.0 | 0 |
| android.webkit | 546 | 378 | 165 | 1 | 2 | 0 | 99.5 | 0.5 | 0.0 | 19 |
| java.lang.reflect | 169 | 134 | 32 | 0 | 0 | 3 | 98.2 | 0.0 | 1.8 | 0 |
| android.app.admin | 163 | 40 | 121 | 0 | 0 | 2 | 98.8 | 0.0 | 1.2 | 9 |
| android.app.usage | 146 | 0 | 144 | 0 | 2 | 0 | 98.6 | 1.4 | 0.0 | 0 |
| android.content | 1295 | 1068 | 225 | 0 | 1 | 1 | 99.8 | 0.1 | 0.1 | 120 |
| android.accounts | 123 | 100 | 22 | 0 | 1 | 0 | 99.2 | 0.8 | 0.0 | 11 |
| android.appwidget | 102 | 87 | 14 | 0 | 1 | 0 | 99.0 | 1.0 | 0.0 | 9 |
| android.bluetooth | 603 | 335 | 267 | 0 | 1 | 0 | 99.8 | 0.2 | 0.0 | 151 |
| android.hardware | 413 | 314 | 98 | 0 | 1 | 0 | 99.8 | 0.2 | 0.0 | 48 |
| android.mtp | 175 | 108 | 66 | 0 | 1 | 0 | 99.4 | 0.6 | 0.0 | 38 |
| android.net | 556 | 298 | 257 | 0 | 1 | 0 | 99.8 | 0.2 | 0.0 | 17 |
| android.net.wifi.hotspot2.omadm | 1 | 0 | 0 | 0 | 1 | 0 | 0.0 | 100.0 | 0.0 | 0 |
| android.net.wifi.p2p | 118 | 96 | 21 | 0 | 1 | 0 | 99.2 | 0.8 | 0.0 | 2 |
| android.os | 990 | 722 | 267 | 0 | 0 | 1 | 99.9 | 0.0 | 0.1 | 107 |
| android.renderscript | 682 | 462 | 219 | 0 | 1 | 0 | 99.9 | 0.1 | 0.0 | 0 |
| android.service.notification | 196 | 0 | 195 | 0 | 1 | 0 | 99.5 | 0.5 | 0.0 | 0 |
| android.widget | 1976 | 1595 | 380 | 0 | 1 | 0 | 99.9 | 0.1 | 0.0 | 4 |
| java.lang | 1236 | 909 | 326 | 0 | 0 | 1 | 99.9 | 0.0 | 0.1 | 7 |
| java.security | 391 | 356 | 34 | 0 | 0 | 1 | 99.7 | 0.0 | 0.3 | 0 |
| android | 120 | 109 | 11 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 52 |
| android.accessibilityservice | 135 | 60 | 75 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 10 |
| android.animation | 203 | 158 | 45 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 1 |
| android.app.assist | 94 | 0 | 94 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.app.backup | 49 | 41 | 8 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 2 |
| android.app.job | 114 | 0 | 114 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.app.role | 11 | 0 | 11 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.bluetooth.le | 212 | 0 | 212 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.companion | 41 | 0 | 41 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.database | 304 | 297 | 7 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.database.sqlite | 177 | 145 | 32 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.drm | 139 | 138 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.gesture | 127 | 127 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.graphics.drawable | 431 | 226 | 205 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 1 |
| android.graphics.drawable.shapes | 24 | 21 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.graphics.fonts | 39 | 0 | 39 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.graphics.pdf | 27 | 0 | 27 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.graphics.text | 41 | 0 | 41 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.hardware.display | 18 | 8 | 10 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 5 |
| android.hardware.fingerprint | 30 | 0 | 30 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.hardware.input | 9 | 9 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.inputmethodservice | 228 | 221 | 7 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 1 |
| android.location | 368 | 190 | 178 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 2 |
| android.media.audiofx | 369 | 191 | 178 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 4 |
| android.media.browse | 34 | 0 | 34 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.media.effect | 39 | 39 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.media.midi | 73 | 0 | 73 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.media.projection | 8 | 0 | 8 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.http | 44 | 41 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.nsd | 40 | 37 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.rtp | 40 | 40 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.sip | 133 | 133 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.ssl | 4 | 0 | 4 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.wifi | 301 | 152 | 149 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 23 |
| android.net.wifi.hotspot2 | 9 | 0 | 9 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.wifi.hotspot2.pps | 56 | 0 | 56 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.net.wifi.p2p.nsd | 13 | 13 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.nfc | 83 | 66 | 17 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 12 |
| android.nfc.tech | 141 | 101 | 40 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.opengl | 2602 | 1396 | 1206 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.os.health | 110 | 0 | 110 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.os.storage | 42 | 14 | 28 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 3 |
| android.os.strictmode | 1 | 0 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.preference | 284 | 252 | 32 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.print | 238 | 0 | 238 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.print.pdf | 5 | 0 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.printservice | 55 | 0 | 55 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.sax | 12 | 12 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.se.omapi | 25 | 0 | 25 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.security | 56 | 11 | 45 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 5 |
| android.security.keystore | 153 | 0 | 153 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.chooser | 15 | 0 | 15 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.dreams | 42 | 37 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.media | 24 | 0 | 24 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.quicksettings | 34 | 0 | 34 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.restrictions | 3 | 0 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.textservice | 13 | 13 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.voice | 22 | 0 | 22 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.vr | 5 | 0 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.service.wallpaper | 29 | 25 | 4 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.speech | 82 | 81 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 1 |
| android.speech.tts | 132 | 83 | 49 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 13 |
| android.system | 650 | 0 | 650 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.telephony.cdma | 10 | 10 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.telephony.data | 69 | 0 | 69 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.telephony.emergency | 29 | 0 | 29 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.telephony.gsm | 65 | 65 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.text | 432 | 343 | 89 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 13 |
| android.text.format | 122 | 121 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.text.method | 148 | 143 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.text.style | 371 | 188 | 183 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 3 |
| android.text.util | 27 | 27 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.transition | 161 | 0 | 161 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.util | 509 | 330 | 179 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 18 |
| android.view.accessibility | 406 | 187 | 219 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 33 |
| android.view.animation | 162 | 159 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.view.contentcapture | 50 | 0 | 50 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.view.inputmethod | 327 | 253 | 74 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 2 |
| android.view.inspector | 40 | 0 | 40 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.view.textclassifier | 253 | 0 | 253 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| android.view.textservice | 62 | 60 | 2 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| dalvik.annotation | 4 | 0 | 4 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| dalvik.bytecode | 278 | 278 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 6 |
| dalvik.system | 14 | 12 | 2 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.awt.font | 121 | 85 | 36 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.beans | 19 | 19 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.io | 515 | 511 | 4 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.lang.annotation | 27 | 22 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.lang.ref | 11 | 10 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.math | 111 | 111 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.net | 566 | 539 | 27 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio | 140 | 140 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.channels | 198 | 120 | 78 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.channels.spi | 43 | 38 | 5 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.charset | 92 | 86 | 6 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.charset.spi | 3 | 3 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.file | 182 | 0 | 182 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.file.attribute | 96 | 0 | 96 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.nio.file.spi | 29 | 0 | 29 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.acl | 28 | 28 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.cert | 323 | 258 | 65 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.interfaces | 34 | 34 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.security.spec | 98 | 97 | 1 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.sql | 758 | 758 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.text | 363 | 363 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time | 559 | 0 | 559 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time.format | 105 | 0 | 105 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time.temporal | 152 | 0 | 152 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.time.zone | 41 | 0 | 41 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util | 1123 | 820 | 303 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.concurrent | 623 | 337 | 286 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.concurrent.atomic | 210 | 136 | 74 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.concurrent.locks | 175 | 150 | 25 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.function | 78 | 0 | 78 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.jar | 252 | 91 | 161 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.logging | 144 | 141 | 3 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.prefs | 105 | 105 | 0 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.regex | 51 | 45 | 6 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.stream | 207 | 0 | 207 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
| java.util.zip | 296 | 122 | 174 | 0 | 0 | 0 | 100.0 | 0.0 | 0.0 | 0 |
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
