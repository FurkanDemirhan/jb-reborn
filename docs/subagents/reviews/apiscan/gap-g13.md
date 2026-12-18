# apiscan gap-g13
summary: 220 items; ADD-REAL 179 (H 2 / M 46 / L 131); ADD-STUB 9; SKIP 32

Basis: A10 values from `ref/android-10/frameworks/base/api/current.txt` (copied, not retyped). OsConstants values from the A10 libcore native init (`ref/android-10/libcore/luni/src/main/native/android_system_OsConstants.cpp`) plus A10 bionic/kernel headers. Paths are relative to `aosp-art/`. Read-only: no source edited, no build run.

Read first (affects how the priorities should be used):
- javac inlines `static final` primitive and String constants with literal initializers. An app built against A10 never reads those fields at run time, so a missing literal constant does not throw. Only these throw: non-literal fields (OsConstants uses `placeholder()`, so apps GETSTATIC them; StructStat `st_*tim` are instance fields), and missing classes or methods. Literal constants are still ADD-REAL (cheap, own code and reflection), but the "constants are HIGH" premise holds only for OsConstants and StructStat. H/M/L below follow the brief's "apps likely to touch it" definition.
- Several target files carry `jbr-stubgen` markers (e.g. `Html.java`). Re-running `scripts/api-stubgen.py` overwrites hand edits inside the markers. Put method bodies in `scripts/api-stubgen.impl` for those files. Constants sit outside the markers and are safe to hand-edit.
- The 16 OsConstants native lines need a libcore native rebuild (container build via `scripts/dsh`).
- The name-level scan does not see overloads (see Notes).

## ADD-REAL / ADD-STUB

### android.speech.tts.TextToSpeech.Engine -> frameworks/base/core/java/android/speech/tts/TextToSpeech.java (inside `public class Engine`, line 173)   [L]
- constants (L):
```java
public static final String EXTRA_SAMPLE_TEXT = "sampleText";
public static final String KEY_FEATURE_NETWORK_RETRIES_COUNT = "networkRetriesCount";
public static final String KEY_FEATURE_NETWORK_TIMEOUT_MS = "networkTimeoutMs";
public static final String KEY_FEATURE_NOT_INSTALLED = "notInstalled";
public static final String KEY_PARAM_SESSION_ID = "sessionId";
```

### android.system.Int64Ref -> NEW FILE libcore/luni/src/main/java/android/system/Int64Ref.java   [L]
- class (L): copy verbatim from `ref/android-10/libcore/luni/src/main/java/android/system/Int64Ref.java` (8 lines, plain Java: `public class Int64Ref { public long value; public Int64Ref(long value) {...} }`). Needed by the `Os.sendfile` overload in Notes.

### android.system.StructTimespec -> NEW FILE libcore/luni/src/main/java/android/system/StructTimespec.java   [L]
- class (L): copy verbatim from `ref/android-10/libcore/luni/src/main/java/android/system/StructTimespec.java`. It uses `libcore.util.Objects`, which exists in our tree (`libcore/luni/src/main/java/libcore/util/Objects.java`). The `999_999_999` literal is valid javac 7.

### android.system.StructStat -> libcore/luni/src/main/java/android/system/StructStat.java   [L]
- fields (L): `public final StructTimespec st_atim;` | `public final StructTimespec st_ctim;` | `public final StructTimespec st_mtim;` (A10 `android.system.StructStat` declares all three as `public final android.system.StructTimespec`).
- sketch: declare the three fields, then in the existing 13-long constructor (the one `makeStructStat` calls via JNI, signature `(JJIJIIJJJJJJJ)V`) add:
```java
// shortcut: sub-second part forced to 0 because makeStructStat passes whole seconds, upgrade = pass tv_nsec through the JNI ctor
this.st_atim = new StructTimespec(st_atime, 0L);
this.st_ctim = new StructTimespec(st_ctime, 0L);
this.st_mtim = new StructTimespec(st_mtime, 0L);
```
- Needs `StructTimespec` (above). The A10 13-arg ctor that takes `StructTimespec` is not in the input (ctor scan is `scripts/ctor-gap.py`).

### android.system.Os -> libcore/luni/src/main/java/android/system/Os.java   [L]
- methods:
  - `public static int if_nametoindex(String)` | L | ADD-REAL: interface index, 0 when unknown (C semantics) | sketch:
```java
public static int if_nametoindex(String name) {
    try {
        java.net.NetworkInterface ni = java.net.NetworkInterface.getByName(name);
        return ni == null ? 0 : ni.getIndex();
    } catch (java.net.SocketException e) {
        return 0;
    }
}
```
  - `public static byte[] getxattr(String, String) throws ErrnoException` | L | ADD-STUB: report ENOTSUP, which is an honest answer on this fs; apps that catch ErrnoException keep running | `throw new ErrnoException("getxattr", OsConstants.ENOTSUP); // shortcut: xattr unsupported, upgrade = JNI getxattr in libcore_io_Posix.cpp`
  - `public static String[] listxattr(String) throws ErrnoException` | L | ADD-STUB ENOTSUP | `throw new ErrnoException("listxattr", OsConstants.ENOTSUP); // shortcut: as getxattr`
  - `public static void removexattr(String, String) throws ErrnoException` | L | ADD-STUB ENOTSUP | `throw new ErrnoException("removexattr", OsConstants.ENOTSUP); // shortcut: as getxattr`
  - `public static void setxattr(String, String, byte[], int) throws ErrnoException` | L | ADD-STUB ENOTSUP | `throw new ErrnoException("setxattr", OsConstants.ENOTSUP); // shortcut: as getxattr`

### android.system.OsConstants -> libcore/luni/src/main/java/android/system/OsConstants.java + libcore/luni/src/main/native/android_system_OsConstants.cpp   [M]
- Priority: M for O_CLOEXEC, O_DSYNC, F_DUPFD_CLOEXEC, SOCK_CLOEXEC, SOCK_NONBLOCK (file-handling code). L for the other 24.
- Why two forms: our OsConstants uses `placeholder()` plus native `initConstant`, so apps GETSTATIC these fields. Names whose macro our bionic defines keep that form. Names our bionic does not define (`F_DUPFD_CLOEXEC`, `SOCK_*`, `ST_*`, `TCP_USER_TIMEOUT`; the native line would fail to compile or silently stay 0) use literal values from the A10 headers. Those values are fixed Linux ABI values. `F_DUPFD_CLOEXEC` = F_LINUX_SPECIFIC_BASE 1024 + 6; `SOCK_*` = O_CLOEXEC / O_NONBLOCK; `ST_*` from A10 `sys/statvfs.h`; `TCP_USER_TIMEOUT` from A10 `linux/tcp.h`.
- Java, native-backed (16), paste into OsConstants.java:
```java
public static final int AF_NETLINK = placeholder();
public static final int AF_PACKET = placeholder();
public static final int ARPHRD_ETHER = placeholder();
public static final int ETH_P_ALL = placeholder();
public static final int ETH_P_ARP = placeholder();
public static final int ETH_P_IP = placeholder();
public static final int ETH_P_IPV6 = placeholder();
public static final int ICMP6_ECHO_REPLY = placeholder();
public static final int ICMP6_ECHO_REQUEST = placeholder();
public static final int ICMP_ECHO = placeholder();
public static final int ICMP_ECHOREPLY = placeholder();
public static final int NETLINK_INET_DIAG = placeholder();
public static final int NETLINK_ROUTE = placeholder();
public static final int O_CLOEXEC = placeholder();
public static final int O_DSYNC = placeholder();
public static final int RTMGRP_NEIGH = placeholder();
```
- Native (16), paste into `initConstants()` in android_system_OsConstants.cpp (exact A10 text):
```c
initConstant(env, c, "AF_NETLINK", AF_NETLINK);
initConstant(env, c, "AF_PACKET", AF_PACKET);
initConstant(env, c, "ARPHRD_ETHER", ARPHRD_ETHER);
initConstant(env, c, "ETH_P_ALL", ETH_P_ALL);
initConstant(env, c, "ETH_P_ARP", ETH_P_ARP);
initConstant(env, c, "ETH_P_IP", ETH_P_IP);
initConstant(env, c, "ETH_P_IPV6", ETH_P_IPV6);
initConstant(env, c, "ICMP6_ECHO_REPLY", ICMP6_ECHO_REPLY);
initConstant(env, c, "ICMP6_ECHO_REQUEST", ICMP6_ECHO_REQUEST);
initConstant(env, c, "ICMP_ECHO", ICMP_ECHO);
initConstant(env, c, "ICMP_ECHOREPLY", ICMP_ECHOREPLY);
initConstant(env, c, "NETLINK_INET_DIAG", NETLINK_INET_DIAG);
initConstant(env, c, "NETLINK_ROUTE", NETLINK_ROUTE);
initConstant(env, c, "O_CLOEXEC", O_CLOEXEC);
initConstant(env, c, "O_DSYNC", O_DSYNC);
initConstant(env, c, "RTMGRP_NEIGH", RTMGRP_NEIGH);
```
- Literal (13), paste into OsConstants.java (values verified against A10 headers):
```java
public static final int F_DUPFD_CLOEXEC = 1030;
public static final int SOCK_CLOEXEC = 524288;
public static final int SOCK_NONBLOCK = 2048;
public static final int ST_MANDLOCK = 64;
public static final int ST_NOATIME = 1024;
public static final int ST_NODEV = 4;
public static final int ST_NODIRATIME = 2048;
public static final int ST_NOEXEC = 8;
public static final int ST_NOSUID = 2;
public static final int ST_RDONLY = 1;
public static final int ST_RELATIME = 4096;
public static final int ST_SYNCHRONOUS = 16;
public static final int TCP_USER_TIMEOUT = 18;
```
- Verified: ENOTSUP (already native-initialised in our file, line 184) is what the xattr stubs throw.

### android.telephony.CellInfo -> frameworks/base/telephony/java/android/telephony/CellInfo.java   [M]
- constants (M):
```java
public static final int CONNECTION_NONE = 0;
public static final int CONNECTION_PRIMARY_SERVING = 1;
public static final int CONNECTION_SECONDARY_SERVING = 2;
public static final int CONNECTION_UNKNOWN = 2147483647;
public static final int UNAVAILABLE = 2147483647;
public static final long UNAVAILABLE_LONG = 9223372036854775807L;
```

### android.telephony.PhoneNumberUtils -> frameworks/base/telephony/java/android/telephony/PhoneNumberUtils.java   [L]
- constants (L):
```java
public static final int BCD_EXTENDED_TYPE_CALLED_PARTY = 2;
public static final int BCD_EXTENDED_TYPE_EF_ADN = 1;
```

### android.telephony.PhoneStateListener -> frameworks/base/telephony/java/android/telephony/PhoneStateListener.java   [L]
- constants (L). Bits 0x80000, 0x400000, 0x1000000 do not collide with ours (ours tops out at LISTEN_CELL_INFO = 0x400):
```java
public static final int LISTEN_ACTIVE_DATA_SUBSCRIPTION_ID_CHANGE = 4194304;
public static final int LISTEN_EMERGENCY_NUMBER_LIST = 16777216;
public static final int LISTEN_USER_MOBILE_DATA_STATE = 524288;
```

### android.telephony.ServiceState -> frameworks/base/telephony/java/android/telephony/ServiceState.java   [L]
- constants (L):
```java
public static final int DUPLEX_MODE_FDD = 1;
public static final int DUPLEX_MODE_TDD = 2;
public static final int DUPLEX_MODE_UNKNOWN = 0;
public static final int UNKNOWN_ID = -1;
```

### android.telephony.SmsManager.FinancialSmsCallback -> frameworks/opt/telephony/src/java/android/telephony/SmsManager.java (nested class, beside the other SmsManager members)   [L]
- class (L): A10 `public abstract static class SmsManager.FinancialSmsCallback { ctor public; method public abstract void onFinancialSmsMessages(android.database.CursorWindow); }`. Our tree has `android/database/CursorWindow.java`. Sketch:
```java
public abstract static class FinancialSmsCallback {
    public abstract void onFinancialSmsMessages(android.database.CursorWindow messages);
}
```

### android.telephony.SmsManager -> frameworks/opt/telephony/src/java/android/telephony/SmsManager.java   [M]
- constants M (10):
```java
public static final String EXTRA_MMS_DATA = "android.telephony.extra.MMS_DATA";
public static final String EXTRA_MMS_HTTP_STATUS = "android.telephony.extra.MMS_HTTP_STATUS";
public static final int MMS_ERROR_CONFIGURATION_ERROR = 7;
public static final int MMS_ERROR_HTTP_FAILURE = 4;
public static final int MMS_ERROR_INVALID_APN = 2;
public static final int MMS_ERROR_IO_ERROR = 5;
public static final int MMS_ERROR_NO_DATA_NETWORK = 8;
public static final int MMS_ERROR_RETRY = 6;
public static final int MMS_ERROR_UNABLE_CONNECT_MMS = 3;
public static final int MMS_ERROR_UNSPECIFIED = 1;
```
- constants L (33): `MMS_CONFIG_*` (31 keys, A10 string values):
```java
public static final String MMS_CONFIG_ALIAS_ENABLED = "aliasEnabled";
public static final String MMS_CONFIG_ALIAS_MAX_CHARS = "aliasMaxChars";
public static final String MMS_CONFIG_ALIAS_MIN_CHARS = "aliasMinChars";
public static final String MMS_CONFIG_ALLOW_ATTACH_AUDIO = "allowAttachAudio";
public static final String MMS_CONFIG_APPEND_TRANSACTION_ID = "enabledTransID";
public static final String MMS_CONFIG_EMAIL_GATEWAY_NUMBER = "emailGatewayNumber";
public static final String MMS_CONFIG_GROUP_MMS_ENABLED = "enableGroupMms";
public static final String MMS_CONFIG_HTTP_PARAMS = "httpParams";
public static final String MMS_CONFIG_HTTP_SOCKET_TIMEOUT = "httpSocketTimeout";
public static final String MMS_CONFIG_MAX_IMAGE_HEIGHT = "maxImageHeight";
public static final String MMS_CONFIG_MAX_IMAGE_WIDTH = "maxImageWidth";
public static final String MMS_CONFIG_MAX_MESSAGE_SIZE = "maxMessageSize";
public static final String MMS_CONFIG_MESSAGE_TEXT_MAX_SIZE = "maxMessageTextSize";
public static final String MMS_CONFIG_MMS_DELIVERY_REPORT_ENABLED = "enableMMSDeliveryReports";
public static final String MMS_CONFIG_MMS_ENABLED = "enabledMMS";
public static final String MMS_CONFIG_MMS_READ_REPORT_ENABLED = "enableMMSReadReports";
public static final String MMS_CONFIG_MULTIPART_SMS_ENABLED = "enableMultipartSMS";
public static final String MMS_CONFIG_NAI_SUFFIX = "naiSuffix";
public static final String MMS_CONFIG_NOTIFY_WAP_MMSC_ENABLED = "enabledNotifyWapMMSC";
public static final String MMS_CONFIG_RECIPIENT_LIMIT = "recipientLimit";
public static final String MMS_CONFIG_SEND_MULTIPART_SMS_AS_SEPARATE_MESSAGES = "sendMultipartSmsAsSeparateMessages";
public static final String MMS_CONFIG_SHOW_CELL_BROADCAST_APP_LINKS = "config_cellBroadcastAppLinks";
public static final String MMS_CONFIG_SMS_DELIVERY_REPORT_ENABLED = "enableSMSDeliveryReports";
public static final String MMS_CONFIG_SMS_TO_MMS_TEXT_LENGTH_THRESHOLD = "smsToMmsTextLengthThreshold";
public static final String MMS_CONFIG_SMS_TO_MMS_TEXT_THRESHOLD = "smsToMmsTextThreshold";
public static final String MMS_CONFIG_SUBJECT_MAX_LENGTH = "maxSubjectLength";
public static final String MMS_CONFIG_SUPPORT_HTTP_CHARSET_HEADER = "supportHttpCharsetHeader";
public static final String MMS_CONFIG_SUPPORT_MMS_CONTENT_DISPOSITION = "supportMmsContentDisposition";
public static final String MMS_CONFIG_UA_PROF_TAG_NAME = "uaProfTagName";
public static final String MMS_CONFIG_UA_PROF_URL = "uaProfUrl";
public static final String MMS_CONFIG_USER_AGENT = "userAgent";
```
  plus (L):
```java
public static final int RESULT_ERROR_SHORT_CODE_NEVER_ALLOWED = 8;
public static final int RESULT_ERROR_SHORT_CODE_NOT_ALLOWED = 7;
```
- methods:
  - `String createAppSpecificSmsToken(android.app.PendingIntent)` | L | ADD-STUB: no SMS-token service on this device | `return null; // shortcut: no token service, upgrade when an SMS-consent flow needs a token`
  - `String createAppSpecificSmsTokenWithPackageInfo(String, android.app.PendingIntent)` | L | ADD-STUB, as above | `return null;`
  - `android.os.Bundle getCarrierConfigValues()` | L | ADD-STUB: empty bundle, so callers fall back to their own defaults | `return new android.os.Bundle();`
  - `int getSubscriptionId()` | L | ADD-REAL delegation to the existing helper (0 on this single-SIM device) | `return getDefaultSmsSubscriptionId();`
  - `void injectSmsPdu(byte[], String, android.app.PendingIntent)` | L | ADD-STUB: no SMS stack to inject into; fail the caller's intent so it does not wait | sketch:
```java
public void injectSmsPdu(byte[] pdu, String format, android.app.PendingIntent receivedIntent) {
    // shortcut: no SMS stack to inject into, upgrade = real injection through the SMS service
    if (receivedIntent == null) return;
    try { receivedIntent.send(RESULT_ERROR_GENERIC_FAILURE); } catch (android.app.PendingIntent.CanceledException e) { }
}
```
  (`RESULT_ERROR_GENERIC_FAILURE` exists in our file at line 569; `PendingIntent.send(int)` is already used by `sendMmsFailure`.)

### android.telephony.TelephonyManager -> frameworks/base/telephony/java/android/telephony/TelephonyManager.java   [M]
- constants M (8):
```java
public static final int NETWORK_TYPE_GSM = 16;
public static final int NETWORK_TYPE_TD_SCDMA = 17;
public static final int NETWORK_TYPE_IWLAN = 18;
public static final int NETWORK_TYPE_NR = 20;
public static final int SIM_STATE_CARD_IO_ERROR = 8;
public static final int SIM_STATE_CARD_RESTRICTED = 9;
public static final int SIM_STATE_NOT_READY = 6;
public static final int SIM_STATE_PERM_DISABLED = 7;
```
- constants L (51):
```java
public static final String ACTION_CARRIER_MESSAGING_CLIENT_SERVICE = "android.telephony.action.CARRIER_MESSAGING_CLIENT_SERVICE";
public static final String ACTION_CONFIGURE_VOICEMAIL = "android.telephony.action.CONFIGURE_VOICEMAIL";
public static final String ACTION_NETWORK_COUNTRY_CHANGED = "android.telephony.action.NETWORK_COUNTRY_CHANGED";
public static final String ACTION_RESPOND_VIA_MESSAGE = "android.intent.action.RESPOND_VIA_MESSAGE";
public static final String ACTION_SECRET_CODE = "android.telephony.action.SECRET_CODE";
public static final String ACTION_SHOW_VOICEMAIL_NOTIFICATION = "android.telephony.action.SHOW_VOICEMAIL_NOTIFICATION";
public static final String ACTION_SUBSCRIPTION_CARRIER_IDENTITY_CHANGED = "android.telephony.action.SUBSCRIPTION_CARRIER_IDENTITY_CHANGED";
public static final String ACTION_SUBSCRIPTION_SPECIFIC_CARRIER_IDENTITY_CHANGED = "android.telephony.action.SUBSCRIPTION_SPECIFIC_CARRIER_IDENTITY_CHANGED";
public static final int APPTYPE_CSIM = 4;
public static final int APPTYPE_ISIM = 5;
public static final int APPTYPE_RUIM = 3;
public static final int APPTYPE_SIM = 1;
public static final int APPTYPE_USIM = 2;
public static final int AUTHTYPE_EAP_AKA = 129;
public static final int AUTHTYPE_EAP_SIM = 128;
public static final int CDMA_ROAMING_MODE_AFFILIATED = 1;
public static final int CDMA_ROAMING_MODE_ANY = 2;
public static final int CDMA_ROAMING_MODE_HOME = 0;
public static final int CDMA_ROAMING_MODE_RADIO_DEFAULT = -1;
public static final String EXTRA_CALL_VOICEMAIL_INTENT = "android.telephony.extra.CALL_VOICEMAIL_INTENT";
public static final String EXTRA_CARRIER_ID = "android.telephony.extra.CARRIER_ID";
public static final String EXTRA_CARRIER_NAME = "android.telephony.extra.CARRIER_NAME";
public static final String EXTRA_HIDE_PUBLIC_SETTINGS = "android.telephony.extra.HIDE_PUBLIC_SETTINGS";
public static final String EXTRA_IS_REFRESH = "android.telephony.extra.IS_REFRESH";
public static final String EXTRA_LAUNCH_VOICEMAIL_SETTINGS_INTENT = "android.telephony.extra.LAUNCH_VOICEMAIL_SETTINGS_INTENT";
public static final String EXTRA_NETWORK_COUNTRY = "android.telephony.extra.NETWORK_COUNTRY";
public static final String EXTRA_NOTIFICATION_COUNT = "android.telephony.extra.NOTIFICATION_COUNT";
public static final String EXTRA_PHONE_ACCOUNT_HANDLE = "android.telephony.extra.PHONE_ACCOUNT_HANDLE";
public static final String EXTRA_SPECIFIC_CARRIER_ID = "android.telephony.extra.SPECIFIC_CARRIER_ID";
public static final String EXTRA_SPECIFIC_CARRIER_NAME = "android.telephony.extra.SPECIFIC_CARRIER_NAME";
public static final String EXTRA_SUBSCRIPTION_ID = "android.telephony.extra.SUBSCRIPTION_ID";
public static final String EXTRA_VOICEMAIL_NUMBER = "android.telephony.extra.VOICEMAIL_NUMBER";
public static final String METADATA_HIDE_VOICEMAIL_SETTINGS_MENU = "android.telephony.HIDE_VOICEMAIL_SETTINGS_MENU";
public static final int MULTISIM_ALLOWED = 0;
public static final int MULTISIM_NOT_SUPPORTED_BY_CARRIER = 2;
public static final int MULTISIM_NOT_SUPPORTED_BY_HARDWARE = 1;
public static final int SET_OPPORTUNISTIC_SUB_INACTIVE_SUBSCRIPTION = 2;
public static final int SET_OPPORTUNISTIC_SUB_SUCCESS = 0;
public static final int SET_OPPORTUNISTIC_SUB_VALIDATION_FAILED = 1;
public static final int UNINITIALIZED_CARD_ID = -2;
public static final int UNKNOWN_CARRIER_ID = -1;
public static final int UNSUPPORTED_CARD_ID = -1;
public static final int UPDATE_AVAILABLE_NETWORKS_ABORTED = 2;
public static final int UPDATE_AVAILABLE_NETWORKS_INVALID_ARGUMENTS = 3;
public static final int UPDATE_AVAILABLE_NETWORKS_NO_CARRIER_PRIVILEGE = 4;
public static final int UPDATE_AVAILABLE_NETWORKS_SUCCESS = 0;
public static final int UPDATE_AVAILABLE_NETWORKS_UNKNOWN_FAILURE = 1;
public static final int USSD_ERROR_SERVICE_UNAVAIL = -2;
public static final int USSD_RETURN_FAILURE = -1;
public static final String VVM_TYPE_CVVM = "vvm_type_cvvm";
public static final String VVM_TYPE_OMTP = "vvm_type_omtp";
```

### android.text.Html -> frameworks/base/core/java/android/text/Html.java   [H]
- constants H (the two modes apps pass to `fromHtml(String,int)`):
```java
public static final int FROM_HTML_MODE_COMPACT = 63;
public static final int FROM_HTML_MODE_LEGACY = 0;
```
- constants M:
```java
public static final int FROM_HTML_OPTION_USE_CSS_COLORS = 256;
public static final int FROM_HTML_SEPARATOR_LINE_BREAK_BLOCKQUOTE = 32;
public static final int FROM_HTML_SEPARATOR_LINE_BREAK_DIV = 16;
public static final int FROM_HTML_SEPARATOR_LINE_BREAK_HEADING = 2;
public static final int FROM_HTML_SEPARATOR_LINE_BREAK_LIST = 8;
public static final int FROM_HTML_SEPARATOR_LINE_BREAK_LIST_ITEM = 4;
public static final int FROM_HTML_SEPARATOR_LINE_BREAK_PARAGRAPH = 1;
public static final int TO_HTML_PARAGRAPH_LINES_CONSECUTIVE = 0;
public static final int TO_HTML_PARAGRAPH_LINES_INDIVIDUAL = 1;
```
- `fromHtml(String,int)` already has a real body in `scripts/api-stubgen.impl` (line 152, legacy behaviour, flags ignored). `toHtml(Spanned,int)` is a bad stub, see Notes.

### android.text.Layout -> frameworks/base/core/java/android/text/Layout.java   [M]
- constants M (`TextView.setBreakStrategy`, `setHyphenationFrequency` and `setJustificationMode` already exist in our `TextView.java`, lines 9142/9192/9202, so these values reach a working setter):
```java
public static final int BREAK_STRATEGY_BALANCED = 2;
public static final int BREAK_STRATEGY_HIGH_QUALITY = 1;
public static final int BREAK_STRATEGY_SIMPLE = 0;
public static final int HYPHENATION_FREQUENCY_FULL = 2;
public static final int HYPHENATION_FREQUENCY_NONE = 0;
public static final int HYPHENATION_FREQUENCY_NORMAL = 1;
public static final int JUSTIFICATION_MODE_INTER_WORD = 1;
public static final int JUSTIFICATION_MODE_NONE = 0;
```
- constants L:
```java
public static final float DEFAULT_LINESPACING_ADDITION = 0.0f;
public static final float DEFAULT_LINESPACING_MULTIPLIER = 1.0f;
```

## SKIP (one line per class)
- android.telephony.MbmsDownloadSession (10 methods: addProgressListener, addStatusListener, cancelDownload, create, download, listPendingDownloads, removeProgressListener, removeStatusListener, requestDownloadState, resetDownloadKnowledge): carrier-privileged MBMS middleware, no such service on this device; signatures use `android.telephony.mbms.*`, which `api-stubgen-classes.py` excludes and our tree lacks. Our class is an empty generated shell.
- android.telephony.MbmsGroupCallSession (create, startGroupCall): same reason as MbmsDownloadSession.
- android.telephony.MbmsStreamingSession (create, startStreaming): same reason.
- android.telephony.SubscriptionPlan (cycleIterator): needs java.time (ZonedDateTime, Period). Not in our tree, and framework code must stay javac 7.
- android.telephony.SubscriptionPlan.Builder (createNonrecurring, createRecurring): java.time, as above.
- android.telephony.TelephonyManager (setPreferredOpportunisticDataSubscription, updateAvailableNetworks): system/carrier-privileged; signatures use java.util.function.Consumer (javac 7 rule) and AvailableNetworkInfo (absent).
- Annotation artifacts, no member to add (13 items, `m:@...` tokens parsed as members): CellIdentityNr; CellSignalStrength, CellSignalStrengthCdma, CellSignalStrengthGsm, CellSignalStrengthLte, CellSignalStrengthNr, CellSignalStrengthTdscdma, CellSignalStrengthWcdma; PrecomputedText (2); SmsManager, SubscriptionManager, TelephonyManager (`@RequiresPermission`).

## Notes (outside the input list, for the owner)
1. Overloads are invisible to the name-level scan. `Os.sendfile(FileDescriptor, FileDescriptor, android.system.Int64Ref, long) throws ErrnoException` is missing; ours has only the `android.util.MutableLong` overload. Sketch, after adding Int64Ref:
```java
public static long sendfile(FileDescriptor outFd, FileDescriptor inFd, Int64Ref inOffset, long byteCount) throws ErrnoException {
    if (inOffset == null) return sendfile(outFd, inFd, (MutableLong) null, byteCount);
    MutableLong off = new MutableLong(inOffset.value);
    long n = sendfile(outFd, inFd, off, byteCount);
    inOffset.value = off.value;
    return n;
}
```
2. Bad generated stub: `Html.toHtml(Spanned,int)` returns null (`frameworks/base/core/java/android/text/Html.java`, line 472, inside the jbr-stubgen markers). Apps that call it get null. Fix in `scripts/api-stubgen.impl`: `android.text.Html#toHtml(Spanned,int)` TAB `return toHtml(p0);   /* shortcut: CONSECUTIVE only; INDIVIDUAL differs, upgrade when a real paragraph mode is needed */`.
3. Missing, not in input: `SmsManager.getSmsMessagesForFinancialApp(android.os.Bundle, java.util.concurrent.Executor, SmsManager.FinancialSmsCallback)` (`@RequiresPermission SMS_FINANCIAL_TRANSACTIONS`, which our manifest does not define). A no-op stub is harmless.
4. Missing, not in input: the StructStat ctor that takes three StructTimespec values (see the StructStat section for the stub approach).
5. Scan noise: `m:@IntRange`, `m:@RequiresPermission`, `m:@FloatRange` come from annotation tokens. Fix the generator to drop `@`-prefixed names. 13 items were affected.
