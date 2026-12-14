# Native symbol gap (scripts/native-gap.py)

apps with ARM native libraries: **104**; fully resolvable against our system/lib: **98**

## Missing system libraries

| library | apps |
|---|---|
| `libjsc.so` | 1: im.vector.app |
| `libmediandk.so` | 1: com.metallic.chiaki |
| `libvulkan.so` | 1: org.woheller69.tlgemma |

## Missing symbols

| symbol | apps |
|---|---|
| `signal` | 3: com.limelight, com.metallic.chiaki, org.woheller69.tlgemma |
| `isdigit_l` | 2: com.albertobonacina.wassword, im.vector.app |
| `islower_l` | 2: com.albertobonacina.wassword, im.vector.app |
| `isupper_l` | 2: com.albertobonacina.wassword, im.vector.app |
| `isxdigit_l` | 2: com.albertobonacina.wassword, im.vector.app |
| `AMEDIAFORMAT_KEY_CHANNEL_COUNT` | 1: com.metallic.chiaki |
| `AMEDIAFORMAT_KEY_HEIGHT` | 1: com.metallic.chiaki |
| `AMEDIAFORMAT_KEY_MIME` | 1: com.metallic.chiaki |
| `AMEDIAFORMAT_KEY_SAMPLE_RATE` | 1: com.metallic.chiaki |
| `AMEDIAFORMAT_KEY_WIDTH` | 1: com.metallic.chiaki |
| `AMediaCodec_configure` | 1: com.metallic.chiaki |
| `AMediaCodec_createDecoderByType` | 1: com.metallic.chiaki |
| `AMediaCodec_delete` | 1: com.metallic.chiaki |
| `AMediaCodec_dequeueInputBuffer` | 1: com.metallic.chiaki |
| `AMediaCodec_dequeueOutputBuffer` | 1: com.metallic.chiaki |
| `AMediaCodec_getInputBuffer` | 1: com.metallic.chiaki |
| `AMediaCodec_getOutputBuffer` | 1: com.metallic.chiaki |
| `AMediaCodec_queueInputBuffer` | 1: com.metallic.chiaki |
| `AMediaCodec_releaseOutputBuffer` | 1: com.metallic.chiaki |
| `AMediaCodec_start` | 1: com.metallic.chiaki |
| `AMediaCodec_stop` | 1: com.metallic.chiaki |
| `AMediaFormat_delete` | 1: com.metallic.chiaki |
| `AMediaFormat_new` | 1: com.metallic.chiaki |
| `AMediaFormat_setInt32` | 1: com.metallic.chiaki |
| `AMediaFormat_setString` | 1: com.metallic.chiaki |
| `JSClassCreate` | 1: im.vector.app |
| `JSContextGetGlobalObject` | 1: im.vector.app |
| `JSEvaluateScript` | 1: im.vector.app |
| `JSGlobalContextCreateInGroup` | 1: im.vector.app |
| `JSGlobalContextRelease` | 1: im.vector.app |
| `JSGlobalContextRetain` | 1: im.vector.app |
| `JSObjectCallAsConstructor` | 1: im.vector.app |
| `JSObjectCallAsFunction` | 1: im.vector.app |
| `JSObjectCopyPropertyNames` | 1: im.vector.app |
| `JSObjectGetArrayBufferByteLength` | 1: im.vector.app |
| `JSObjectGetArrayBufferBytesPtr` | 1: im.vector.app |
| `JSObjectGetPrivate` | 1: im.vector.app |
| `JSObjectGetProperty` | 1: im.vector.app |
| `JSObjectGetPropertyAtIndex` | 1: im.vector.app |
| `JSObjectGetPropertyForKey` | 1: im.vector.app |
| `JSObjectGetPrototype` | 1: im.vector.app |
| `JSObjectHasProperty` | 1: im.vector.app |
| `JSObjectIsFunction` | 1: im.vector.app |
| `JSObjectMake` | 1: im.vector.app |
| `JSObjectMakeArray` | 1: im.vector.app |
| `JSObjectSetPrivate` | 1: im.vector.app |
| `JSObjectSetProperty` | 1: im.vector.app |
| `JSObjectSetPropertyAtIndex` | 1: im.vector.app |
| `JSObjectSetPropertyForKey` | 1: im.vector.app |
| `JSObjectSetPrototype` | 1: im.vector.app |
| `JSPropertyNameAccumulatorAddName` | 1: im.vector.app |
| `JSPropertyNameArrayGetCount` | 1: im.vector.app |
| `JSPropertyNameArrayGetNameAtIndex` | 1: im.vector.app |
| `JSPropertyNameArrayRelease` | 1: im.vector.app |
| `JSStringCreateWithUTF8CString` | 1: im.vector.app |
| `JSStringGetMaximumUTF8CStringSize` | 1: im.vector.app |
| `JSStringGetUTF8CString` | 1: im.vector.app |
| `JSStringIsEqual` | 1: im.vector.app |
| `JSStringRelease` | 1: im.vector.app |
| `JSStringRetain` | 1: im.vector.app |
| `JSValueGetType` | 1: im.vector.app |
| `JSValueGetTypedArrayType` | 1: im.vector.app |
| `JSValueIsArray` | 1: im.vector.app |
| `JSValueIsEqual` | 1: im.vector.app |
| `JSValueIsInstanceOfConstructor` | 1: im.vector.app |
| `JSValueIsObjectOfClass` | 1: im.vector.app |
| `JSValueIsUndefined` | 1: im.vector.app |
| `JSValueMakeBoolean` | 1: im.vector.app |
| `JSValueMakeNull` | 1: im.vector.app |
| `JSValueMakeNumber` | 1: im.vector.app |
| `JSValueMakeString` | 1: im.vector.app |
| `JSValueMakeSymbol` | 1: im.vector.app |
| `JSValueMakeUndefined` | 1: im.vector.app |
| `JSValueProtect` | 1: im.vector.app |
| `JSValueToBoolean` | 1: im.vector.app |
| `JSValueToNumber` | 1: im.vector.app |
| `JSValueToObject` | 1: im.vector.app |
| `JSValueToStringCopy` | 1: im.vector.app |
| `JSValueUnprotect` | 1: im.vector.app |
| `_Exit` | 1: org.woheller69.tlgemma |
| `__fwrite_chk` | 1: im.vector.app |
| `accept4` | 1: org.woheller69.tlgemma |
| `feclearexcept` | 1: im.vector.app |
| `fetestexcept` | 1: im.vector.app |
| `isinf` | 1: me.timschneeberger.rootlessjamesdsp |
| `kJSClassDefinitionEmpty` | 1: im.vector.app |
| `posix_fadvise` | 1: org.woheller69.tlgemma |
| `posix_madvise` | 1: org.woheller69.tlgemma |
| `readlinkat` | 1: com.albertobonacina.wassword |
| `recvmmsg` | 1: com.limelight |
| `sendmmsg` | 1: com.limelight |
| `symlinkat` | 1: com.albertobonacina.wassword |

## Per app

- `app.eduroam.geteduroam`: 2 libs, missing libs -, missing symbols 0
- `app.organicmaps`: 1 libs, missing libs -, missing symbols 0
- `app.passwordstore.agrahn`: 1 libs, missing libs -, missing symbols 0
- `app.zornslemma.dayfile`: 2 libs, missing libs -, missing symbols 0
- `ch.abertschi.waterme.water_me`: 2 libs, missing libs -, missing symbols 0
- `chat.jmp.simmanager`: 2 libs, missing libs -, missing symbols 0
- `com.adresilo.android`: 1 libs, missing libs -, missing symbols 0
- `com.aistudio.snoredetector.afkwd`: 1 libs, missing libs -, missing symbols 0
- `com.albertobonacina.wassword`: 2 libs, missing libs -, missing symbols 6
- `com.amaze.filemanager`: 1 libs, missing libs -, missing symbols 0
- `com.anopticlabs.gravel`: 4 libs, missing libs -, missing symbols 0
- `com.app.dockeep`: 2 libs, missing libs -, missing symbols 0
- `com.armanmaurya.internetradio`: 4 libs, missing libs -, missing symbols 0
- `com.arthur.arcade`: 1 libs, missing libs -, missing symbols 0
- `com.atharok.barcodescanner`: 2 libs, missing libs -, missing symbols 0
- `com.aurora.store`: 1 libs, missing libs -, missing symbols 0
- `com.ausha.receiver`: 2 libs, missing libs -, missing symbols 0
- `com.bartixxx.distancemeter`: 1 libs, missing libs -, missing symbols 0
- `com.beemdevelopment.aegis`: 2 libs, missing libs -, missing symbols 0
- `com.borodutch.meshplus`: 1 libs, missing libs -, missing symbols 0
- `com.braniik.slate`: 2 libs, missing libs -, missing symbols 0
- `com.designlife.justdo`: 1 libs, missing libs -, missing symbols 0
- `com.eanema.graph89`: 8 libs, missing libs -, missing symbols 0
- `com.elasticrock.candle`: 2 libs, missing libs -, missing symbols 0
- `com.filestech.sms`: 3 libs, missing libs -, missing symbols 0
- `com.flxrs.dankchat`: 2 libs, missing libs -, missing symbols 0
- `com.fsck.k9`: 4 libs, missing libs -, missing symbols 0
- `com.geekorum.ttrss.free`: 2 libs, missing libs -, missing symbols 0
- `com.github.umer0586.droidpad`: 2 libs, missing libs -, missing symbols 0
- `com.goofwear.file85toolkit`: 1 libs, missing libs -, missing symbols 0
- `com.hoverboardhavoc.remote`: 1 libs, missing libs -, missing symbols 0
- `com.ichi2.anki`: 2 libs, missing libs -, missing symbols 0
- `com.kbul.spicycrab`: 3 libs, missing libs -, missing symbols 0
- `com.keylesspalace.tusky`: 4 libs, missing libs -, missing symbols 0
- `com.kunzisoft.keepass.libre`: 2 libs, missing libs -, missing symbols 0
- `com.limelight`: 1 libs, missing libs -, missing symbols 3
- `com.mcsnowflake.worktimer`: 2 libs, missing libs -, missing symbols 0
- `com.mendhak.gpslogger`: 1 libs, missing libs -, missing symbols 0
- `com.mesmerverse.weatherballoon`: 2 libs, missing libs -, missing symbols 0
- `com.metallic.chiaki`: 1 libs, missing libs ['libmediandk.so'], missing symbols 21
- `com.milki.launcher`: 2 libs, missing libs -, missing symbols 0
- `com.mostafa.brickblast`: 2 libs, missing libs -, missing symbols 0
- `com.neatcode.tabgreater`: 2 libs, missing libs -, missing symbols 0
- `com.noirdraco.pixelcomfort`: 2 libs, missing libs -, missing symbols 0
- `com.omelan.cofi`: 2 libs, missing libs -, missing symbols 0
- `com.openjump.app`: 3 libs, missing libs -, missing symbols 0
- `com.pronaycoding.blankee`: 2 libs, missing libs -, missing symbols 0
- `com.rbn.qtsettings`: 1 libs, missing libs -, missing symbols 0
- `com.resonance.music`: 1 libs, missing libs -, missing symbols 0
- `com.seca.phone`: 1 libs, missing libs -, missing symbols 0
- `com.talsk.amadz`: 2 libs, missing libs -, missing symbols 0
- `com.tinnamchoi.tmtlauncher`: 1 libs, missing libs -, missing symbols 0
- `com.urik.keyboard`: 2 libs, missing libs -, missing symbols 0
- `com.viper.simplert`: 1 libs, missing libs -, missing symbols 0
- `com.vitabytes.meteoweathergr`: 2 libs, missing libs -, missing symbols 0
- `de.danoeh.antennapod`: 1 libs, missing libs -, missing symbols 0
- `de.ktran.anno1404warenrechner`: 2 libs, missing libs -, missing symbols 0
- `de.markusfisch.android.binaryeye`: 3 libs, missing libs -, missing symbols 0
- `de.noisruker.openPasskeyAuth`: 2 libs, missing libs -, missing symbols 0
- `de.rwth_aachen.phyphox`: 4 libs, missing libs -, missing symbols 0
- `dev.hloth.zaragoza_tarjeta_bus`: 1 libs, missing libs -, missing symbols 0
- `dev.itsvic.parceltracker`: 2 libs, missing libs -, missing symbols 0
- `dev.samuelq.gpx`: 2 libs, missing libs -, missing symbols 0
- `dev.samyu.compoundcalculator`: 1 libs, missing libs -, missing symbols 0
- `eu.faircode.email`: 1 libs, missing libs -, missing symbols 0
- `eu.siacs.conversations`: 2 libs, missing libs -, missing symbols 0
- `f.cking.software`: 1 libs, missing libs -, missing symbols 0
- `fm.helio`: 1 libs, missing libs -, missing symbols 0
- `fr.croustillapp`: 2 libs, missing libs -, missing symbols 0
- `im.vector.app`: 21 libs, missing libs ['libjsc.so'], missing symbols 62
- `info.tangential.cone`: 2 libs, missing libs -, missing symbols 0
- `io.github.adrian2414745.coffeelog`: 2 libs, missing libs -, missing symbols 0
- `io.github.antoinepirlot.satunes`: 2 libs, missing libs -, missing symbols 0
- `io.github.dcmcand.gymlog`: 2 libs, missing libs -, missing symbols 0
- `io.github.fseixaspt.psyjournal`: 2 libs, missing libs -, missing symbols 0
- `io.github.necrashter.natural_revenge`: 1 libs, missing libs -, missing symbols 0
- `io.homeassistant.companion.android.minimal`: 3 libs, missing libs -, missing symbols 0
- `me.lucky.silence`: 1 libs, missing libs -, missing symbols 0
- `me.timschneeberger.rootlessjamesdsp`: 4 libs, missing libs -, missing symbols 1
- `me.zhanghai.android.files`: 4 libs, missing libs -, missing symbols 0
- `net.multun.gamecounter.fdroid`: 2 libs, missing libs -, missing symbols 0
- `omnibeat.app`: 2 libs, missing libs -, missing symbols 0
- `org.bitsrc.schussel`: 1 libs, missing libs -, missing symbols 0
- `org.breezyweather`: 3 libs, missing libs -, missing symbols 0
- `org.connectbot`: 6 libs, missing libs -, missing symbols 0
- `org.fdroid.fdroid`: 1 libs, missing libs -, missing symbols 0
- `org.fossify.calendar`: 1 libs, missing libs -, missing symbols 0
- `org.fossify.gallery`: 12 libs, missing libs -, missing symbols 0
- `org.fossify.notes`: 1 libs, missing libs -, missing symbols 0
- `org.galexander.sshd`: 5 libs, missing libs -, missing symbols 0
- `org.jellyfin.mobile`: 2 libs, missing libs -, missing symbols 0
- `org.kde.kdeconnect_tp`: 1 libs, missing libs -, missing symbols 0
- `org.mattvchandler.a2050`: 1 libs, missing libs -, missing symbols 0
- `org.nktnet.middor`: 2 libs, missing libs -, missing symbols 0
- `org.schabi.newpipe`: 1 libs, missing libs -, missing symbols 0
- `org.smssecure.smssecure`: 1 libs, missing libs -, missing symbols 0
- `org.tasks`: 4 libs, missing libs -, missing symbols 0
- `org.videolan.vlc`: 4 libs, missing libs -, missing symbols 0
- `org.woheller69.tlgemma`: 9 libs, missing libs ['libvulkan.so'], missing symbols 5
- `org.xolatgames.dima.defense`: 2 libs, missing libs -, missing symbols 0
- `page.cynosure.timer`: 2 libs, missing libs -, missing symbols 0
- `tech.techlore.plexus`: 1 libs, missing libs -, missing symbols 0
- `tech.xvanturing.freeproxy`: 2 libs, missing libs -, missing symbols 0
- `threads.server`: 2 libs, missing libs -, missing symbols 0
