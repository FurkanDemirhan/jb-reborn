# Behaviour check (scripts/api-diff.py)

Reference: Android 10. 6550 members in the safe value classes: match 5029, ran 658, untested 479, tostring 208, lenient 102, differs 70, crash 3, timeout 1.
`differs` = wrong result; `lenient` = Android 10 rejects the input and we accept it (or throws another exception); `tostring` = cosmetic.
`ran` = returned without an obvious fault, NOT verified. `untested` = no instance could be built or the result is random.

| class | member | verdict | call | ours | Android 10 |
|---|---|---|---|---|---|
| android.view.MotionEvent | getActionButton | crash | getActionButton | CRASH |  |
| android.view.MotionEvent | getClassification | crash | getClassification | CRASH |  |
| android.view.MotionEvent | isButtonPressed | crash | isButtonPressed | CRASH |  |
| android.app.Notification.Builder | setBubbleMetadata | differs | setBubbleMetadata(BubbleMetadata,)#0 | built <BubbleMetadata> get <BubbleMetadata> | built null get null |
| android.app.admin.ConnectEvent | getInetAddress | differs | getInetAddress()#0 | !SecurityException | ip6-localhost/::1 |
| android.app.job.JobInfo.Builder | setRequiredNetwork | differs | setRequiredNetwork(NetworkRequest,)#0 | built NetworkRequest [ caps=0xe000 transports=0x0 ] get NetworkRequest [ caps=0xe000 trans | built NetworkRequest [ LISTEN id=7, legacyType=7, [ Capabilities: NOT_RESTRICTED&TRUSTED&N |
| android.app.slice.SliceSpec | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode! | roundtrip lost hashCode |
| android.content.ClipData | addItem | differs | addItem(ContentResolver,Item,)#0 | void ClipData { text/vnd.android.intent "Hello World 42" {NULL} {I:} } | void ClipData { text/vnd.android.intent "Hello World 42" {NULL} {NULL} } |
| android.content.pm.PackageInstaller.SessionInfo | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode | roundtrip lost isStagedSessionApplied! isStagedSessionFailed! isStagedSessionReady! getSta |
| android.graphics.ColorSpace.Connector | transform | differs | transform(float,float,float,)#1 | 3:[1.0, 0.99999994, 0.9999999] | 3:[0.9999999, 1.0, 0.9999999] |
| android.graphics.ImageDecoder | setMemorySizePolicy | differs | setMemorySizePolicy(int,)#1 | set 7 before 1 after 7 | set 7 before 1 after 1 |
| android.graphics.Paint | getStrikeThruPosition | differs | getStrikeThruPosition()#0 | -3.8964844 | -3.7619052 |
| android.graphics.Paint | getStrikeThruThickness | differs | getStrikeThruThickness()#0 | 1.0 | 0.6666667 |
| android.graphics.RenderNode | computeApproximateMemoryUsage | differs | computeApproximateMemoryUsage()#0 | 256 | 1088 |
| android.graphics.drawable.ColorStateListDrawable | getColorStateList | differs | getColorStateList()#0 | ColorStateList{mStateSpecs=[[]]mColors=[0]mDefaultColor=0} | ColorStateList{mThemeAttrs=nullmChangingConfigurations=0mStateSpecs=[[]]mColors=[0]mDefaul |
| android.graphics.drawable.ColorStateListDrawable | setColorStateList | differs | setColorStateList(ColorStateList,)#0 | set ColorStateList{mStateSpecs=[[0, 0], [0, 0]]mColors=[7, 7]mDefaultColor=7} before Color | set ColorStateList{mThemeAttrs=nullmChangingConfigurations=0mStateSpecs=[[0, 0], [0, 0]]mC |
| android.graphics.drawable.Drawable | setAutoMirrored | differs | setAutoMirrored(boolean,)#1 | set true before false after true | set true before false after false |
| android.graphics.drawable.GradientDrawable | setColor | differs | setColor(ColorStateList,)#0 | set ColorStateList{mStateSpecs=[[0, 0], [0, 0]]mColors=[7, 7]mDefaultColor=7} before null  | set ColorStateList{mThemeAttrs=nullmChangingConfigurations=0mStateSpecs=[[0, 0], [0, 0]]mC |
| android.graphics.fonts.Font | getBuffer | differs | getBuffer()#0 | java.nio.DirectByteBuffer[position=0,limit=5116,capacity=5116] | java.nio.DirectByteBuffer[pos=0 lim=4540 cap=4540] |
| android.graphics.fonts.SystemFonts | getAvailableFonts | differs | getAvailableFonts()#0 | [<Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, < | [Font {path=/system/fonts/CarroisGothicSC-Regular.ttf, style=FontStyle { weight=400, slant |
| android.media.MediaCodecInfo | getCanonicalName | differs | getCanonicalName()#0 | "OMX.MARVELL.VIDEO.HW.CODA7542DECODER" | "c2.android.aac.decoder" |
| android.media.MediaCodecInfo | isHardwareAccelerated | differs | isHardwareAccelerated()#0 | true | false |
| android.media.MediaCodecInfo | isSoftwareOnly | differs | isSoftwareOnly()#0 | false | true |
| android.media.MediaCodecInfo | isVendor | differs | isVendor()#0 | true | false |
| android.media.MediaFormat | getByteBuffer | differs | getByteBuffer(String,ByteBuffer,)#0 | java.nio.ByteArrayBuffer[position=0,limit=7,capacity=7] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=7] |
| android.net.NetworkRequest.Builder | build | differs | build()#0 | NetworkRequest [ caps=0xe000 transports=0x0 ] | NetworkRequest [ NONE id=0, [ Capabilities: NOT_RESTRICTED&TRUSTED&NOT_VPN Uid: 2000] ] |
| android.net.wifi.hotspot2.PasspointConfiguration | setCredential | differs | setCredential(Credential,)#0 | set <Credential> before null after <Credential> | set Realm: null CreationTime: Not specified ExpirationTime: Not specified CheckAAAServerSt |
| android.os.Bundle | deepCopy | differs | deepCopy()#0 | Bundle[mParcelledData.dataSize=4] | Bundle[{}] |
| android.print.PrintAttributes.Builder | setMediaSize | differs | setMediaSize(MediaSize,)#0 | built <MediaSize> get <MediaSize> | built MediaSize{id: Hello World 42, label: Hello World 42, packageName: null, heightMils:  |
| android.print.PrintAttributes.Builder | setMinMargins | differs | setMinMargins(Margins,)#0 | built <Margins> get <Margins> | built Margins{leftMils: 7, topMils: 7, rightMils: 7, bottomMils: 7} get Margins{leftMils:  |
| android.print.PrintAttributes.Builder | setResolution | differs | setResolution(Resolution,)#0 | built <Resolution> get <Resolution> | built Resolution{id: Hello World 42, label: Hello World 42, horizontalDpi: 7, verticalDpi: |
| android.security.KeyPairGeneratorSpec | getEndDate | differs | getEndDate()#0 | Sun Sep 13 12:26:40 GMT+00:00 2020 | Sun Sep 13 12:26:40 UTC 2020 |
| android.security.KeyPairGeneratorSpec | getStartDate | differs | getStartDate()#0 | Fri Jul 14 02:40:00 GMT+00:00 2017 | Fri Jul 14 02:40:00 UTC 2017 |
| android.security.KeyPairGeneratorSpec.Builder | setEndDate | differs | setEndDate(Date,)#0 | built Fri Dec 18 10:54:41 GMT+00:00 2026 get Fri Dec 18 10:54:41 GMT+00:00 2026 | built Thu Dec 17 02:10:59 UTC 2026 get Thu Dec 17 02:10:59 UTC 2026 |
| android.security.keystore.KeyGenParameterSpec | getCertificateNotAfter | differs | getCertificateNotAfter()#0 | Wed Jan 01 00:00:00 GMT+00:00 2048 | Wed Jan 01 00:00:00 UTC 2048 |
| android.security.keystore.KeyGenParameterSpec | getCertificateNotBefore | differs | getCertificateNotBefore()#0 | Thu Jan 01 00:00:00 GMT+00:00 1970 | Thu Jan 01 00:00:00 UTC 1970 |
| android.security.keystore.KeyProtection.Builder | setKeyValidityForConsumptionEnd | differs | setKeyValidityForConsumptionEnd(Date,)#0 | built Fri Dec 18 10:54:44 GMT+00:00 2026 get Fri Dec 18 10:54:44 GMT+00:00 2026 | built Thu Dec 17 02:10:59 UTC 2026 get Thu Dec 17 02:10:59 UTC 2026 |
| android.security.keystore.KeyProtection.Builder | setKeyValidityForOriginationEnd | differs | setKeyValidityForOriginationEnd(Date,)#0 | built Fri Dec 18 10:54:44 GMT+00:00 2026 get Fri Dec 18 10:54:44 GMT+00:00 2026 | built Thu Dec 17 02:10:59 UTC 2026 get Thu Dec 17 02:10:59 UTC 2026 |
| android.security.keystore.KeyProtection.Builder | setKeyValidityStart | differs | setKeyValidityStart(Date,)#0 | built Fri Dec 18 10:54:44 GMT+00:00 2026 get Fri Dec 18 10:54:44 GMT+00:00 2026 | built Thu Dec 17 02:10:59 UTC 2026 get Thu Dec 17 02:10:59 UTC 2026 |
| android.text.format.DateFormat | getBestDateTimePattern | differs | getBestDateTimePattern(Locale,String,)#1 | "d HH" | "E, M/d/y ├'week of month': W┤, HH" |
| android.text.style.BulletSpan | getBulletRadius | differs | getBulletRadius()#0 | 3 | 4 |
| android.text.style.LineBackgroundSpan.Standard | getSpanTypeId | differs | getSpanTypeId()#0 | 0 | 27 |
| android.text.style.LineHeightSpan.Standard | getSpanTypeId | differs | getSpanTypeId()#0 | 0 | 28 |
| android.text.style.TtsSpan | getArgs | differs | getArgs()#0 | PersistableBundle[{}] | PersistableBundle[EMPTY_PARCEL] |
| android.util.EventLog | writeEvent | differs | writeEvent(int,Object[],)#0 | 7 | 4 |
| android.util.StatsLog | logBinaryPushStateChanged | differs | logBinaryPushStateChanged(String,long,int,int,long[],)#0 | false | true |
| android.util.StatsLog | logEvent | differs | logEvent(int,)#0 | false | true |
| android.util.StatsLog | logStart | differs | logStart(int,)#0 | false | true |
| android.util.StatsLog | logStop | differs | logStop(int,)#0 | false | true |
| android.util.TimeUtils | getTimeZoneIdsForCountryCode | differs | getTimeZoneIdsForCountryCode(String,)#0 | [] | null |
| android.view.SearchEvent | getInputDevice | differs | getInputDevice()#0 | null | Input Device 7: virtio_input_multi_touch_1   Descriptor: 43db9dd6fa61939c1b516cd9522f0fe93 |
| android.view.WindowInsets.Builder | setDisplayCutout | differs | setDisplayCutout(DisplayCutout,)#0 | built null get null | built DisplayCutout{insets=Rect(0, 0 - 0, 0) boundingRect={Bounds=[Rect(0, 0 - 0, 0), Rect |
| android.view.accessibility.AccessibilityNodeInfo | setTouchDelegateInfo | differs | setTouchDelegateInfo(TouchDelegateInfo,)#0 | set <TouchDelegateInfo> before null after <TouchDelegateInfo> | set null before null after null |
| android.view.textclassifier.TextLinks.TextLinkSpan | onClick | differs | onClick(View,)#0 | !NullPointerException | void <TextLinkSpan> |
| java.time.ZoneId | getAvailableZoneIds | differs | getAvailableZoneIds()#0 | ["Africa/Abidjan", "Africa/Accra", "Africa/Addis_Ababa", "Africa/Algiers", "Africa/Asmara" | ["ACT", "AET", "AGT", "ART", "AST", "Africa/Abidjan", "Africa/Accra", "Africa/Addis_Ababa" |
| java.time.ZoneId | getDisplayName | differs | getDisplayName(TextStyle,Locale,)#0 | "GMT+00:00" | "UTC" |
| java.time.format.DateTimeFormatterBuilder | getLocalizedDateTimePattern | differs | getLocalizedDateTimePattern(FormatStyle,FormatStyle,Chronology,Locale,)#0 | "EEEE, MMMM d, y h:mm:ss a zzzz" | "EEEE, MMMM d, y 'at' h:mm:ss a zzzz" |
| java.time.temporal.TemporalField | getDisplayName | differs | getDisplayName(Locale,)#0 | "DayOfMonth" | "day" |
| java.time.temporal.WeekFields | dayOfWeek | differs | dayOfWeek()#0 | DayOfWeek[WeekFields[SUNDAY,1]] | DayOfWeek[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | getFirstDayOfWeek | differs | getFirstDayOfWeek()#0 | SUNDAY | MONDAY |
| java.time.temporal.WeekFields | of | differs | of(Locale,)#0 | WeekFields[SUNDAY,1] | WeekFields[MONDAY,1] |
| java.time.temporal.WeekFields | weekBasedYear | differs | weekBasedYear()#0 | WeekBasedYear[WeekFields[SUNDAY,1]] | WeekBasedYear[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | weekOfMonth | differs | weekOfMonth()#0 | WeekOfMonth[WeekFields[SUNDAY,1]] | WeekOfMonth[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | weekOfWeekBasedYear | differs | weekOfWeekBasedYear()#0 | WeekOfWeekBasedYear[WeekFields[SUNDAY,1]] | WeekOfWeekBasedYear[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | weekOfYear | differs | weekOfYear()#0 | WeekOfYear[WeekFields[SUNDAY,1]] | WeekOfYear[WeekFields[MONDAY,1]] |
| java.util.Base64.Encoder | encode | differs | encode(ByteBuffer,)#0 | java.nio.ByteArrayBuffer[position=0,limit=12,capacity=12] | java.nio.HeapByteBuffer[pos=0 lim=12 cap=12] |
| java.util.Calendar.Builder | setTimeZone | differs | setTimeZone(TimeZone,)#0 | built java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startY | built java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startY |
| java.util.Currency | getAvailableCurrencies | differs | getAvailableCurrencies()#0 | [AED, AFN, ALL, AMD, ANG, AOA, ARS, AUD, AWG, AZN, BAM, BBD, BDT, BGN, BHD, BIF, BMD, BND, | [ADP, AED, AFA, AFN, ALK, ALL, AMD, ANG, AOA, AOK, AON, AOR, ARA, ARL, ARM, ARP, ARS, ATS, |
| java.util.GregorianCalendar | from | differs | from(ZonedDateTime,)#0 | java.util.GregorianCalendar[time=1577934240000,areFieldsSet=true,lenient=true,zone=UTC,fir | java.util.GregorianCalendar[time=1577934240000,areFieldsSet=true,areAllFieldsSet=true,leni |
| java.util.concurrent.Executors | newWorkStealingPool | differs | newWorkStealingPool()#0 | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 2, size = 0, active = 0, runnin | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 4, size = 0, active = 0, runnin |
| java.util.concurrent.ForkJoinPool | commonPool | differs | commonPool()#0 | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 1, size = 0, active = 0, runnin | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 3, size = 2, active = 0, runnin |
| java.util.concurrent.ForkJoinPool | getCommonPoolParallelism | differs | getCommonPoolParallelism()#0 | 1 | 3 |
| java.util.concurrent.ForkJoinPool | getParallelism | differs | getParallelism()#0 | 2 | 4 |
| java.util.concurrent.LinkedTransferQueue | transfer | timeout | transfer(Object,)#0 | TIMEOUT |  |
| android.app.ActivityOptions | makeSceneTransitionAnimation | lenient | makeSceneTransitionAnimation(Activity,Pair[],)#0 | <ActivityOptions> | !NullPointerException |
| android.app.Notification.Action.Builder | extend | lenient | extend(Extender,)#0 | this | !NullPointerException |
| android.app.Notification.BubbleMetadata.Builder | build | lenient | build()#0 | <BubbleMetadata> | !IllegalStateException |
| android.app.Notification.BubbleMetadata.Builder | setIntent | lenient | setIntent(PendingIntent,)#0 | built null get null | !IllegalArgumentException |
| android.app.Notification.Builder | extend | lenient | extend(Extender,)#0 | this | !NullPointerException |
| android.app.admin.SystemUpdatePolicy | setFreezePeriods | lenient | setFreezePeriods(List,)#1 | this | !ClassCastException |
| android.app.slice.Slice.Builder | addAction | lenient | addAction(PendingIntent,Slice,String,)#0 | this | !NullPointerException |
| android.appwidget.AppWidgetProviderInfo | getProfile | lenient | getProfile()#0 | UserHandle{0} | !NullPointerException |
| android.appwidget.AppWidgetProviderInfo | loadLabel | lenient | loadLabel(PackageManager,)#0 | null | !NullPointerException |
| android.appwidget.AppWidgetProviderInfo | loadPreviewImage | lenient | loadPreviewImage(Context,int,)#0 | null | !NullPointerException |
| android.bluetooth.le.ScanFilter.Builder | setDeviceAddress | lenient | setDeviceAddress(String,)#0 | built "" get "" | !IllegalArgumentException |
| android.content.ComponentName | createRelative | lenient | createRelative(Context,String,)#0 | ComponentInfo{android/} | !IllegalArgumentException |
| android.content.SyncRequest.Builder | build | lenient | build()#0 | null | !IllegalArgumentException |
| android.content.SyncRequest.Builder | setSyncAdapter | lenient | setSyncAdapter(Account,String,)#0 | this | !IllegalArgumentException |
| android.content.pm.ComponentInfo | getBannerResource | lenient | getBannerResource()#0 | 0 | !NullPointerException |
| android.content.pm.ComponentInfo | getLogoResource | lenient | getLogoResource()#0 | 0 | !NullPointerException |
| android.content.pm.PackageInstaller.SessionInfo | getStagedSessionErrorCode | lenient | getStagedSessionErrorCode()#0 | 0 | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | getStagedSessionErrorMessage | lenient | getStagedSessionErrorMessage()#0 | null | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | isStagedSessionApplied | lenient | isStagedSessionApplied()#0 | false | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | isStagedSessionFailed | lenient | isStagedSessionFailed()#0 | false | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | isStagedSessionReady | lenient | isStagedSessionReady()#0 | false | !IllegalStateException |
| android.content.pm.ProviderInfo | dump | lenient | dump(Printer,String,)#0 | void ContentProviderInfo{name=null className=null} | !NullPointerException |
| android.database.sqlite.SQLiteQueryBuilder | update | lenient | update(SQLiteDatabase,ContentValues,String,String[],)#0 | !IllegalStateException | !NullPointerException |
| android.graphics.Canvas | drawDoubleRoundRect | lenient | drawDoubleRoundRect(RectF,float[],RectF,float[],Paint,)#0 | !ArrayIndexOutOfBoundsException | !IllegalArgumentException |
| android.graphics.Canvas | drawRenderNode | lenient | drawRenderNode(RenderNode,)#0 | void <Canvas> | !IllegalArgumentException |
| android.graphics.Canvas | drawTextRun | lenient | drawTextRun(MeasuredText,int,int,int,int,float,float,boolean,Paint,)#0 | void <Canvas> | !NullPointerException |
| android.graphics.Color | getComponent | lenient | getComponent(int,)#1 | !IndexOutOfBoundsException | !ArrayIndexOutOfBoundsException |
| android.graphics.HardwareRenderer | setLightSourceAlpha | lenient | setLightSourceAlpha(float,float,)#1 | void <HardwareRenderer> | !IllegalArgumentException |
| android.graphics.HardwareRenderer | setSurface | lenient | setSurface(Surface,)#0 | void <HardwareRenderer> | !IllegalArgumentException |
| android.graphics.ImageDecoder | decodeBitmap | lenient | decodeBitmap(Source,)#0 | !IllegalArgumentException | !NullPointerException |
| android.graphics.ImageDecoder | decodeDrawable | lenient | decodeDrawable(Source,)#0 | !IllegalArgumentException | !NullPointerException |
| android.graphics.ImageDecoder | setAllocator | lenient | setAllocator(int,)#1 | set 7 before 0 after 7 | !IllegalArgumentException |
| android.graphics.ImageDecoder | setTargetSampleSize | lenient | setTargetSampleSize(int,)#0 | void <ImageDecoder> | !IllegalArgumentException |
| android.graphics.ImageDecoder | setTargetSize | lenient | setTargetSize(int,int,)#0 | void <ImageDecoder> | !IllegalArgumentException |
| android.graphics.ImageDecoder.ImageInfo | getColorSpace | lenient | getColorSpace()#0 | sRGB IEC61966-2.1 (id=0, model=RGB) | !NullPointerException |
| android.graphics.ImageDecoder.ImageInfo | getMimeType | lenient | getMimeType()#0 | "image/png" | !NullPointerException |
| android.graphics.ImageDecoder.ImageInfo | isAnimated | lenient | isAnimated()#0 | false | !NullPointerException |
| android.graphics.Paint | getRunAdvance | lenient | getRunAdvance(char[],int,int,int,int,boolean,int,)#1 | 0.0 | !IndexOutOfBoundsException |
| android.graphics.Paint | getTextRunAdvances | lenient | getTextRunAdvances(char[],int,int,int,int,boolean,float[],int,)#1 | 0.0 | !IndexOutOfBoundsException |
| android.graphics.Paint | setFontVariationSettings | lenient | setFontVariationSettings(String,)#1 | true | !IllegalArgumentException |
| android.graphics.RenderNode | endRecording | lenient | endRecording()#0 | void <RenderNode> | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | draw | lenient | draw(Canvas,)#0 | void <AnimatedImageDrawable> | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | getRepeatCount | lenient | getRepeatCount()#0 | 0 | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | isRunning | lenient | isRunning()#0 | false | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | setAlpha | lenient | setAlpha(int,)#0 | set 0 before 255 after 255 | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | setColorFilter | lenient | setColorFilter(ColorFilter,)#0 | set <ColorFilter> before null after null | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | setRepeatCount | lenient | setRepeatCount(int,)#0 | set 0 before 0 after 0 | !IllegalStateException |
| android.graphics.drawable.Drawable | applyTheme | lenient | applyTheme(Theme,)#0 | void <ColorDrawable> | !NullPointerException |
| android.graphics.drawable.GradientDrawable | getCornerRadii | lenient | getCornerRadii()#0 | null | !NullPointerException |
| android.graphics.drawable.GradientDrawable | setInnerRadiusRatio | lenient | setInnerRadiusRatio(float,)#0 | set 0.0 before 3.0 after 0.0 | !IllegalArgumentException |
| android.graphics.drawable.GradientDrawable | setThicknessRatio | lenient | setThicknessRatio(float,)#0 | set 0.0 before 9.0 after 0.0 | !IllegalArgumentException |
| android.graphics.drawable.LayerDrawable | setDrawable | lenient | setDrawable(int,Drawable,)#1 | void <LayerDrawable> | !IndexOutOfBoundsException |
| android.graphics.fonts.FontFamily.Builder | addFont | lenient | addFont(Font,)#0 | this | !IllegalArgumentException |
| android.graphics.pdf.PdfDocument | writeTo | lenient | writeTo(OutputStream,)#0 | void <PdfDocument> | !IllegalArgumentException |
| android.graphics.pdf.PdfDocument.PageInfo.Builder | setContentRect | lenient | setContentRect(Rect,)#0 | !NoSuchMethodException | !IllegalArgumentException |
| android.graphics.text.MeasuredText.Builder | appendReplacementRun | lenient | appendReplacementRun(Paint,int,float,)#0 | this | !IllegalArgumentException |
| android.graphics.text.MeasuredText.Builder | appendStyleRun | lenient | appendStyleRun(Paint,int,boolean,)#0 | this | !IllegalArgumentException |
| android.graphics.text.MeasuredText.Builder | build | lenient | build()#0 | null | !IllegalStateException |
| android.media.AudioAttributes.Builder | setAllowedCapturePolicy | lenient | setAllowedCapturePolicy(int,)#0 | built 0 get 0 | !IllegalArgumentException |
| android.media.AudioRecord.Builder | build | lenient | build()#0 | <AudioRecord> | !UnsupportedOperationException |
| android.media.AudioTrack.Builder | setPerformanceMode | lenient | setPerformanceMode(int,)#1 | built 7 get 0 | !IllegalArgumentException |
| android.media.MediaController2.Builder | build | lenient | build()#0 | null | !SecurityException |
| android.media.MediaController2.Builder | setControllerCallback | lenient | setControllerCallback(Executor,ControllerCallback,)#0 | this | !IllegalArgumentException |
| android.net.IpSecTransform.Builder | buildTransportModeTransform | lenient | buildTransportModeTransform(InetAddress,SecurityParameterIndex,)#0 | null | !NullPointerException |
| android.net.IpSecTransform.Builder | setAuthenticatedEncryption | lenient | setAuthenticatedEncryption(IpSecAlgorithm,)#0 | !NoSuchMethodException | !NullPointerException |
| android.net.IpSecTransform.Builder | setAuthentication | lenient | setAuthentication(IpSecAlgorithm,)#0 | !NoSuchMethodException | !NullPointerException |
| android.net.IpSecTransform.Builder | setEncryption | lenient | setEncryption(IpSecAlgorithm,)#0 | !NoSuchMethodException | !NullPointerException |
| android.net.IpSecTransform.Builder | setIpv4Encapsulation | lenient | setIpv4Encapsulation(UdpEncapsulationSocket,int,)#0 | this | !NullPointerException |
| android.net.VpnService.Builder | allowFamily | lenient | allowFamily(int,)#0 | this | !IllegalArgumentException |
| android.net.nsd.NsdServiceInfo | setAttribute | lenient | setAttribute(String,String,)#0 | void name: null, type: null, host: null, port: 0, txtRecord: = | !IllegalArgumentException |
| android.net.wifi.WifiNetworkSpecifier.Builder | build | lenient | build()#0 | null | !IllegalStateException |
| android.net.wifi.WifiNetworkSuggestion.Builder | build | lenient | build()#0 | <WifiNetworkSuggestion> | !IllegalStateException |
| android.net.wifi.p2p.WifiP2pConfig.Builder | build | lenient | build()#0 | null | !IllegalStateException |
| android.os.StrictMode.ThreadPolicy.Builder | penaltyListener | lenient | penaltyListener(Executor,OnThreadViolationListener,)#0 | this | !NullPointerException |
| android.os.StrictMode.VmPolicy.Builder | penaltyListener | lenient | penaltyListener(Executor,OnVmViolationListener,)#0 | this | !NullPointerException |
| android.print.PrinterCapabilitiesInfo.Builder | build | lenient | build()#0 | <PrinterCapabilitiesInfo> | !IllegalStateException |
| android.print.PrinterCapabilitiesInfo.Builder | setColorModes | lenient | setColorModes(int,int,)#0 | this | !IllegalArgumentException |
| android.print.PrinterCapabilitiesInfo.Builder | setDuplexModes | lenient | setDuplexModes(int,int,)#0 | this | !IllegalArgumentException |
| android.security.ConfirmationPrompt.Builder | build | lenient | build()#0 | null | !IllegalArgumentException |
| android.telephony.PhoneNumberUtils | addTtsSpan | lenient | addTtsSpan(Spannable,int,int,)#0 | void | !NullPointerException |
| android.text.BidiFormatter | unicodeWrap | lenient | unicodeWrap(CharSequence,TextDirectionHeuristic,)#0 |  | !NullPointerException |
| android.text.PrecomputedText | create | lenient | create(CharSequence,Params,)#1 | Hello World 42 | !NullPointerException |
| android.text.TextUtils | makeSafeForPresentation | lenient | makeSafeForPresentation(String,int,float,int,)#1 | "Hello World 42" | !IllegalArgumentException |
| android.text.style.SuggestionSpan | getLocaleObject | lenient | getLocaleObject()#0 | null | !NullPointerException |
| android.util.SparseBooleanArray | setValueAt | lenient | setValueAt(int,boolean,)#0 | void <SparseBooleanArray> | !ArrayIndexOutOfBoundsException |
| android.util.SparseIntArray | setValueAt | lenient | setValueAt(int,int,)#0 | void <SparseIntArray> | !ArrayIndexOutOfBoundsException |
| android.util.SparseLongArray | keyAt | lenient | keyAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.SparseLongArray | valueAt | lenient | valueAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.view.SurfaceControl.Builder | build | lenient | build()#0 | null | !IllegalArgumentException |
| android.view.ViewConfiguration | getScaledMinimumScalingSpan | lenient | getScaledMinimumScalingSpan()#0 | 0 | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | findAccessibilityNodeInfosByViewId | lenient | findAccessibilityNodeInfosByViewId(String,)#0 | [] | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | getTraversalAfter | lenient | getTraversalAfter()#0 | null | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | getTraversalBefore | lenient | getTraversalBefore()#0 | null | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | getWindow | lenient | getWindow()#0 | null | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | refresh | lenient | refresh()#0 | false | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | refreshWithExtraData | lenient | refreshWithExtraData(String,Bundle,)#0 | false | !IllegalStateException |
| android.view.accessibility.AccessibilityWindowInfo | getChild | lenient | getChild(int,)#0 | this | !IndexOutOfBoundsException |
| android.view.contentcapture.DataRemovalRequest.Builder | build | lenient | build()#0 | null | !IllegalStateException |
| android.widget.Magnifier.Builder | setSize | lenient | setSize(int,int,)#0 | this | !IllegalArgumentException |
| java.lang.StringBuffer | codePointCount | lenient | codePointCount(int,int,)#1 | !StringIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.util.Locale | getUnicodeLocaleType | lenient | getUnicodeLocaleType(String,)#0 | null | !IllegalArgumentException |
| java.util.Locale.LanguageRange | parse | lenient | parse(String,)#0 | [] | !IllegalArgumentException |
| android.app.ActivityManager.TaskDescription | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.app.ActivityManager.TaskDescription | readFromParcel | tostring | readFromParcel(Parcel,)#0 | void <TaskDescription> | void TaskDescription Label: null Icon: null IconRes: 0 IconFilename: null colorPrimary: 0  |
| android.app.Notification.Action.WearableExtender | clone | tostring | clone()#0 | this | <WearableExtender> |
| android.app.Notification.Action.WearableExtender | extend | tostring | extend(Builder,)#0 | null | <Builder> |
| android.app.Notification.BubbleMetadata | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.app.Notification.Builder | createContentView | tostring | createContentView()#0 | <RemoteViews> | <BuilderRemoteViews> |
| android.app.Notification.WearableExtender | clone | tostring | clone()#0 | this | <WearableExtender> |
| android.app.NotificationManager.Policy | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.app.slice.Slice.Builder | build | tostring | build()#0 | <Slice> |  |
| android.graphics.ColorSpace.Rgb | getEotf | tostring | getEotf()#0 | <> | <lambda> |
| android.graphics.ColorSpace.Rgb | getOetf | tostring | getOetf()#0 | <> | <lambda> |
| android.graphics.HardwareRenderer | createRenderRequest | tostring | createRenderRequest()#0 | null | <FrameRenderRequest> |
| android.graphics.ImageDecoder | createSource | tostring | createSource(ContentResolver,Uri,)#0 | <UriSource> | <ContentResolverSource> |
| android.graphics.RenderNode | beginRecording | tostring | beginRecording()#0 | null | <RecordingCanvas> |
| android.graphics.fonts.Font.Builder | build | tostring | build()#0 | <Font> | Font {path=/system/fonts/AndroidClock.ttf, style=FontStyle { weight=400, slant=0}, ttcInde |
| android.graphics.fonts.FontFamily | getFont | tostring | getFont(int,)#0 | <Font> | Font {path=/system/fonts/AndroidClock.ttf, style=FontStyle { weight=400, slant=0}, ttcInde |
| android.graphics.text.LineBreaker.Builder | build | tostring | build()#0 | null | <LineBreaker> |
| android.media.AudioFormat.Builder | build | tostring | build()#0 | <AudioFormat> | AudioFormat: props=0 enc=0 chan=0x0 chan_index=0x0 rate=0 |
| android.media.MediaCodec.CryptoInfo | setPattern | tostring | setPattern(Pattern,)#0 | void <CryptoInfo> | void <toString!NullPointerException> |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_100 | tostring | FHD_100 | <PerformancePoint> | PerformancePoint(1920x1088@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_120 | tostring | FHD_120 | <PerformancePoint> | PerformancePoint(1920x1088@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_200 | tostring | FHD_200 | <PerformancePoint> | PerformancePoint(1920x1088@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_24 | tostring | FHD_24 | <PerformancePoint> | PerformancePoint(1920x1088@24) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_240 | tostring | FHD_240 | <PerformancePoint> | PerformancePoint(1920x1088@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_25 | tostring | FHD_25 | <PerformancePoint> | PerformancePoint(1920x1088@25) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_30 | tostring | FHD_30 | <PerformancePoint> | PerformancePoint(1920x1088@30) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_50 | tostring | FHD_50 | <PerformancePoint> | PerformancePoint(1920x1088@50) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | FHD_60 | tostring | FHD_60 | <PerformancePoint> | PerformancePoint(1920x1088@60) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_100 | tostring | HD_100 | <PerformancePoint> | PerformancePoint(1280x720@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_120 | tostring | HD_120 | <PerformancePoint> | PerformancePoint(1280x720@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_200 | tostring | HD_200 | <PerformancePoint> | PerformancePoint(1280x720@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_24 | tostring | HD_24 | <PerformancePoint> | PerformancePoint(1280x720@24) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_240 | tostring | HD_240 | <PerformancePoint> | PerformancePoint(1280x720@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_25 | tostring | HD_25 | <PerformancePoint> | PerformancePoint(1280x720@25) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_30 | tostring | HD_30 | <PerformancePoint> | PerformancePoint(1280x720@30) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_50 | tostring | HD_50 | <PerformancePoint> | PerformancePoint(1280x720@50) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | HD_60 | tostring | HD_60 | <PerformancePoint> | PerformancePoint(1280x720@60) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | SD_24 | tostring | SD_24 | <PerformancePoint> | PerformancePoint(720x480@24) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | SD_25 | tostring | SD_25 | <PerformancePoint> | PerformancePoint(720x576@25) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | SD_30 | tostring | SD_30 | <PerformancePoint> | PerformancePoint(720x480@30) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | SD_48 | tostring | SD_48 | <PerformancePoint> | PerformancePoint(720x480@48) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | SD_50 | tostring | SD_50 | <PerformancePoint> | PerformancePoint(720x576@50) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | SD_60 | tostring | SD_60 | <PerformancePoint> | PerformancePoint(720x480@60) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_100 | tostring | UHD_100 | <PerformancePoint> | PerformancePoint(3840x2160@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_120 | tostring | UHD_120 | <PerformancePoint> | PerformancePoint(3840x2160@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_200 | tostring | UHD_200 | <PerformancePoint> | PerformancePoint(3840x2160@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_24 | tostring | UHD_24 | <PerformancePoint> | PerformancePoint(3840x2160@24) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_240 | tostring | UHD_240 | <PerformancePoint> | PerformancePoint(3840x2160@#) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_25 | tostring | UHD_25 | <PerformancePoint> | PerformancePoint(3840x2160@25) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_30 | tostring | UHD_30 | <PerformancePoint> | PerformancePoint(3840x2160@30) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_50 | tostring | UHD_50 | <PerformancePoint> | PerformancePoint(3840x2160@50) |
| android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint | UHD_60 | tostring | UHD_60 | <PerformancePoint> | PerformancePoint(3840x2160@60) |
| android.media.MicrophoneInfo | ORIENTATION_UNKNOWN | tostring | ORIENTATION_UNKNOWN | null | <Coordinate3F> |
| android.media.MicrophoneInfo | POSITION_UNKNOWN | tostring | POSITION_UNKNOWN | null | <Coordinate3F> |
| android.media.VolumeShaper.Configuration | CUBIC_RAMP | tostring | CUBIC_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.media.VolumeShaper.Configuration | LINEAR_RAMP | tostring | LINEAR_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.media.VolumeShaper.Configuration | SCURVE_RAMP | tostring | SCURVE_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.media.VolumeShaper.Configuration | SINE_RAMP | tostring | SINE_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.print.PrintAttributes.Builder | build | tostring | build()#0 | <PrintAttributes> | PrintAttributes{mediaSize: null, orientation: null, resolution: null, minMargins: null, co |
| android.print.PrintAttributes.Margins | NO_MARGINS | tostring | NO_MARGINS | <Margins> | Margins{leftMils: 0, topMils: 0, rightMils: 0, bottomMils: 0} |
| android.print.PrintAttributes.MediaSize | ISO_A0 | tostring | ISO_A0 | <MediaSize> | MediaSize{id: ISO_A0, label: null, packageName: android, heightMils: 46810, widthMils: 331 |
| android.print.PrintAttributes.MediaSize | ISO_A1 | tostring | ISO_A1 | <MediaSize> | MediaSize{id: ISO_A1, label: null, packageName: android, heightMils: 33110, widthMils: 233 |
| android.print.PrintAttributes.MediaSize | ISO_A10 | tostring | ISO_A10 | <MediaSize> | MediaSize{id: ISO_A10, label: null, packageName: android, heightMils: 1460, widthMils: 102 |
| android.print.PrintAttributes.MediaSize | ISO_A2 | tostring | ISO_A2 | <MediaSize> | MediaSize{id: ISO_A2, label: null, packageName: android, heightMils: 23390, widthMils: 165 |
| android.print.PrintAttributes.MediaSize | ISO_A3 | tostring | ISO_A3 | <MediaSize> | MediaSize{id: ISO_A3, label: null, packageName: android, heightMils: 16540, widthMils: 116 |
| android.print.PrintAttributes.MediaSize | ISO_A4 | tostring | ISO_A4 | <MediaSize> | MediaSize{id: ISO_A4, label: null, packageName: android, heightMils: 11690, widthMils: 827 |
| android.print.PrintAttributes.MediaSize | ISO_A5 | tostring | ISO_A5 | <MediaSize> | MediaSize{id: ISO_A5, label: null, packageName: android, heightMils: 8270, widthMils: 5830 |
| android.print.PrintAttributes.MediaSize | ISO_A6 | tostring | ISO_A6 | <MediaSize> | MediaSize{id: ISO_A6, label: null, packageName: android, heightMils: 5830, widthMils: 4130 |
| android.print.PrintAttributes.MediaSize | ISO_A7 | tostring | ISO_A7 | <MediaSize> | MediaSize{id: ISO_A7, label: null, packageName: android, heightMils: 4130, widthMils: 2910 |
| android.print.PrintAttributes.MediaSize | ISO_A8 | tostring | ISO_A8 | <MediaSize> | MediaSize{id: ISO_A8, label: null, packageName: android, heightMils: 2910, widthMils: 2050 |
| android.print.PrintAttributes.MediaSize | ISO_A9 | tostring | ISO_A9 | <MediaSize> | MediaSize{id: ISO_A9, label: null, packageName: android, heightMils: 2050, widthMils: 1460 |
| android.print.PrintAttributes.MediaSize | ISO_B0 | tostring | ISO_B0 | <MediaSize> | MediaSize{id: ISO_B0, label: null, packageName: android, heightMils: 55670, widthMils: 393 |
| android.print.PrintAttributes.MediaSize | ISO_B1 | tostring | ISO_B1 | <MediaSize> | MediaSize{id: ISO_B1, label: null, packageName: android, heightMils: 39370, widthMils: 278 |
| android.print.PrintAttributes.MediaSize | ISO_B10 | tostring | ISO_B10 | <MediaSize> | MediaSize{id: ISO_B10, label: null, packageName: android, heightMils: 1730, widthMils: 122 |
| android.print.PrintAttributes.MediaSize | ISO_B2 | tostring | ISO_B2 | <MediaSize> | MediaSize{id: ISO_B2, label: null, packageName: android, heightMils: 27830, widthMils: 196 |
| android.print.PrintAttributes.MediaSize | ISO_B3 | tostring | ISO_B3 | <MediaSize> | MediaSize{id: ISO_B3, label: null, packageName: android, heightMils: 19690, widthMils: 139 |
| android.print.PrintAttributes.MediaSize | ISO_B4 | tostring | ISO_B4 | <MediaSize> | MediaSize{id: ISO_B4, label: null, packageName: android, heightMils: 13900, widthMils: 984 |
| android.print.PrintAttributes.MediaSize | ISO_B5 | tostring | ISO_B5 | <MediaSize> | MediaSize{id: ISO_B5, label: null, packageName: android, heightMils: 9840, widthMils: 6930 |
| android.print.PrintAttributes.MediaSize | ISO_B6 | tostring | ISO_B6 | <MediaSize> | MediaSize{id: ISO_B6, label: null, packageName: android, heightMils: 6930, widthMils: 4920 |
| android.print.PrintAttributes.MediaSize | ISO_B7 | tostring | ISO_B7 | <MediaSize> | MediaSize{id: ISO_B7, label: null, packageName: android, heightMils: 4920, widthMils: 3460 |
| android.print.PrintAttributes.MediaSize | ISO_B8 | tostring | ISO_B8 | <MediaSize> | MediaSize{id: ISO_B8, label: null, packageName: android, heightMils: 3460, widthMils: 2440 |
| android.print.PrintAttributes.MediaSize | ISO_B9 | tostring | ISO_B9 | <MediaSize> | MediaSize{id: ISO_B9, label: null, packageName: android, heightMils: 2440, widthMils: 1730 |
| android.print.PrintAttributes.MediaSize | ISO_C0 | tostring | ISO_C0 | <MediaSize> | MediaSize{id: ISO_C0, label: null, packageName: android, heightMils: 51060, widthMils: 361 |
| android.print.PrintAttributes.MediaSize | ISO_C1 | tostring | ISO_C1 | <MediaSize> | MediaSize{id: ISO_C1, label: null, packageName: android, heightMils: 36100, widthMils: 255 |
| android.print.PrintAttributes.MediaSize | ISO_C10 | tostring | ISO_C10 | <MediaSize> | MediaSize{id: ISO_C10, label: null, packageName: android, heightMils: 1570, widthMils: 110 |
| android.print.PrintAttributes.MediaSize | ISO_C2 | tostring | ISO_C2 | <MediaSize> | MediaSize{id: ISO_C2, label: null, packageName: android, heightMils: 25510, widthMils: 180 |
| android.print.PrintAttributes.MediaSize | ISO_C3 | tostring | ISO_C3 | <MediaSize> | MediaSize{id: ISO_C3, label: null, packageName: android, heightMils: 18030, widthMils: 127 |
| android.print.PrintAttributes.MediaSize | ISO_C4 | tostring | ISO_C4 | <MediaSize> | MediaSize{id: ISO_C4, label: null, packageName: android, heightMils: 12760, widthMils: 902 |
| android.print.PrintAttributes.MediaSize | ISO_C5 | tostring | ISO_C5 | <MediaSize> | MediaSize{id: ISO_C5, label: null, packageName: android, heightMils: 9020, widthMils: 6380 |
| android.print.PrintAttributes.MediaSize | ISO_C6 | tostring | ISO_C6 | <MediaSize> | MediaSize{id: ISO_C6, label: null, packageName: android, heightMils: 6380, widthMils: 4490 |
| android.print.PrintAttributes.MediaSize | ISO_C7 | tostring | ISO_C7 | <MediaSize> | MediaSize{id: ISO_C7, label: null, packageName: android, heightMils: 4490, widthMils: 3190 |
| android.print.PrintAttributes.MediaSize | ISO_C8 | tostring | ISO_C8 | <MediaSize> | MediaSize{id: ISO_C8, label: null, packageName: android, heightMils: 3190, widthMils: 2240 |
| android.print.PrintAttributes.MediaSize | ISO_C9 | tostring | ISO_C9 | <MediaSize> | MediaSize{id: ISO_C9, label: null, packageName: android, heightMils: 2240, widthMils: 1570 |
| android.print.PrintAttributes.MediaSize | JIS_B0 | tostring | JIS_B0 | <MediaSize> | MediaSize{id: JIS_B0, label: null, packageName: android, heightMils: 57323, widthMils: 405 |
| android.print.PrintAttributes.MediaSize | JIS_B1 | tostring | JIS_B1 | <MediaSize> | MediaSize{id: JIS_B1, label: null, packageName: android, heightMils: 40551, widthMils: 286 |
| android.print.PrintAttributes.MediaSize | JIS_B10 | tostring | JIS_B10 | <MediaSize> | MediaSize{id: JIS_B10, label: null, packageName: android, heightMils: 1772, widthMils: 125 |
| android.print.PrintAttributes.MediaSize | JIS_B2 | tostring | JIS_B2 | <MediaSize> | MediaSize{id: JIS_B2, label: null, packageName: android, heightMils: 28661, widthMils: 202 |
| android.print.PrintAttributes.MediaSize | JIS_B3 | tostring | JIS_B3 | <MediaSize> | MediaSize{id: JIS_B3, label: null, packageName: android, heightMils: 20276, widthMils: 143 |
| android.print.PrintAttributes.MediaSize | JIS_B4 | tostring | JIS_B4 | <MediaSize> | MediaSize{id: JIS_B4, label: null, packageName: android, heightMils: 14331, widthMils: 101 |
| android.print.PrintAttributes.MediaSize | JIS_B5 | tostring | JIS_B5 | <MediaSize> | MediaSize{id: JIS_B5, label: null, packageName: android, heightMils: 10118, widthMils: 716 |
| android.print.PrintAttributes.MediaSize | JIS_B6 | tostring | JIS_B6 | <MediaSize> | MediaSize{id: JIS_B6, label: null, packageName: android, heightMils: 7165, widthMils: 5049 |
| android.print.PrintAttributes.MediaSize | JIS_B7 | tostring | JIS_B7 | <MediaSize> | MediaSize{id: JIS_B7, label: null, packageName: android, heightMils: 5049, widthMils: 3583 |
| android.print.PrintAttributes.MediaSize | JIS_B8 | tostring | JIS_B8 | <MediaSize> | MediaSize{id: JIS_B8, label: null, packageName: android, heightMils: 3583, widthMils: 2520 |
| android.print.PrintAttributes.MediaSize | JIS_B9 | tostring | JIS_B9 | <MediaSize> | MediaSize{id: JIS_B9, label: null, packageName: android, heightMils: 2520, widthMils: 1772 |
| android.print.PrintAttributes.MediaSize | JIS_EXEC | tostring | JIS_EXEC | <MediaSize> | MediaSize{id: JIS_EXEC, label: null, packageName: android, heightMils: 12992, widthMils: 8 |
| android.print.PrintAttributes.MediaSize | JPN_CHOU2 | tostring | JPN_CHOU2 | <MediaSize> | MediaSize{id: JPN_CHOU2, label: null, packageName: android, heightMils: 5748, widthMils: 4 |
| android.print.PrintAttributes.MediaSize | JPN_CHOU3 | tostring | JPN_CHOU3 | <MediaSize> | MediaSize{id: JPN_CHOU3, label: null, packageName: android, heightMils: 9252, widthMils: 4 |
| android.print.PrintAttributes.MediaSize | JPN_CHOU4 | tostring | JPN_CHOU4 | <MediaSize> | MediaSize{id: JPN_CHOU4, label: null, packageName: android, heightMils: 8071, widthMils: 3 |
| android.print.PrintAttributes.MediaSize | JPN_HAGAKI | tostring | JPN_HAGAKI | <MediaSize> | MediaSize{id: JPN_HAGAKI, label: null, packageName: android, heightMils: 5827, widthMils:  |
| android.print.PrintAttributes.MediaSize | JPN_KAHU | tostring | JPN_KAHU | <MediaSize> | MediaSize{id: JPN_KAHU, label: null, packageName: android, heightMils: 12681, widthMils: 9 |
| android.print.PrintAttributes.MediaSize | JPN_KAKU2 | tostring | JPN_KAKU2 | <MediaSize> | MediaSize{id: JPN_KAKU2, label: null, packageName: android, heightMils: 13071, widthMils:  |
| android.print.PrintAttributes.MediaSize | JPN_OUFUKU | tostring | JPN_OUFUKU | <MediaSize> | MediaSize{id: JPN_OUFUKU, label: null, packageName: android, heightMils: 7874, widthMils:  |
| android.print.PrintAttributes.MediaSize | JPN_YOU4 | tostring | JPN_YOU4 | <MediaSize> | MediaSize{id: JPN_YOU4, label: null, packageName: android, heightMils: 9252, widthMils: 41 |
| android.print.PrintAttributes.MediaSize | NA_FOOLSCAP | tostring | NA_FOOLSCAP | <MediaSize> | MediaSize{id: NA_FOOLSCAP, label: null, packageName: android, heightMils: 13000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_GOVT_LETTER | tostring | NA_GOVT_LETTER | <MediaSize> | MediaSize{id: NA_GOVT_LETTER, label: null, packageName: android, heightMils: 10500, widthM |
| android.print.PrintAttributes.MediaSize | NA_INDEX_3X5 | tostring | NA_INDEX_3X5 | <MediaSize> | MediaSize{id: NA_INDEX_3X5, label: null, packageName: android, heightMils: 5000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_INDEX_4X6 | tostring | NA_INDEX_4X6 | <MediaSize> | MediaSize{id: NA_INDEX_4X6, label: null, packageName: android, heightMils: 6000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_INDEX_5X8 | tostring | NA_INDEX_5X8 | <MediaSize> | MediaSize{id: NA_INDEX_5X8, label: null, packageName: android, heightMils: 8000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_JUNIOR_LEGAL | tostring | NA_JUNIOR_LEGAL | <MediaSize> | MediaSize{id: NA_JUNIOR_LEGAL, label: null, packageName: android, heightMils: 5000, widthM |
| android.print.PrintAttributes.MediaSize | NA_LEDGER | tostring | NA_LEDGER | <MediaSize> | MediaSize{id: NA_LEDGER, label: null, packageName: android, heightMils: 11000, widthMils:  |
| android.print.PrintAttributes.MediaSize | NA_LEGAL | tostring | NA_LEGAL | <MediaSize> | MediaSize{id: NA_LEGAL, label: null, packageName: android, heightMils: 14000, widthMils: 8 |
| android.print.PrintAttributes.MediaSize | NA_LETTER | tostring | NA_LETTER | <MediaSize> | MediaSize{id: NA_LETTER, label: null, packageName: android, heightMils: 11000, widthMils:  |
| android.print.PrintAttributes.MediaSize | NA_MONARCH | tostring | NA_MONARCH | <MediaSize> | MediaSize{id: NA_MONARCH, label: null, packageName: android, heightMils: 10500, widthMils: |
| android.print.PrintAttributes.MediaSize | NA_QUARTO | tostring | NA_QUARTO | <MediaSize> | MediaSize{id: NA_QUARTO, label: null, packageName: android, heightMils: 10000, widthMils:  |
| android.print.PrintAttributes.MediaSize | NA_TABLOID | tostring | NA_TABLOID | <MediaSize> | MediaSize{id: NA_TABLOID, label: null, packageName: android, heightMils: 17000, widthMils: |
| android.print.PrintAttributes.MediaSize | OM_DAI_PA_KAI | tostring | OM_DAI_PA_KAI | <MediaSize> | MediaSize{id: OM_DAI_PA_KAI, label: null, packageName: android, heightMils: 15551, widthMi |
| android.print.PrintAttributes.MediaSize | OM_JUURO_KU_KAI | tostring | OM_JUURO_KU_KAI | <MediaSize> | MediaSize{id: OM_JUURO_KU_KAI, label: null, packageName: android, heightMils: 10827, width |
| android.print.PrintAttributes.MediaSize | OM_PA_KAI | tostring | OM_PA_KAI | <MediaSize> | MediaSize{id: OM_PA_KAI, label: null, packageName: android, heightMils: 15315, widthMils:  |
| android.print.PrintAttributes.MediaSize | PRC_1 | tostring | PRC_1 | <MediaSize> | MediaSize{id: PRC_1, label: null, packageName: android, heightMils: 6496, widthMils: 4015, |
| android.print.PrintAttributes.MediaSize | PRC_10 | tostring | PRC_10 | <MediaSize> | MediaSize{id: PRC_10, label: null, packageName: android, heightMils: 18032, widthMils: 127 |
| android.print.PrintAttributes.MediaSize | PRC_16K | tostring | PRC_16K | <MediaSize> | MediaSize{id: PRC_16K, label: null, packageName: android, heightMils: 8465, widthMils: 574 |
| android.print.PrintAttributes.MediaSize | PRC_2 | tostring | PRC_2 | <MediaSize> | MediaSize{id: PRC_2, label: null, packageName: android, heightMils: 6929, widthMils: 4015, |
| android.print.PrintAttributes.MediaSize | PRC_3 | tostring | PRC_3 | <MediaSize> | MediaSize{id: PRC_3, label: null, packageName: android, heightMils: 6929, widthMils: 4921, |
| android.print.PrintAttributes.MediaSize | PRC_4 | tostring | PRC_4 | <MediaSize> | MediaSize{id: PRC_4, label: null, packageName: android, heightMils: 8189, widthMils: 4330, |
| android.print.PrintAttributes.MediaSize | PRC_5 | tostring | PRC_5 | <MediaSize> | MediaSize{id: PRC_5, label: null, packageName: android, heightMils: 8661, widthMils: 4330, |
| android.print.PrintAttributes.MediaSize | PRC_6 | tostring | PRC_6 | <MediaSize> | MediaSize{id: PRC_6, label: null, packageName: android, heightMils: 12599, widthMils: 4724 |
| android.print.PrintAttributes.MediaSize | PRC_7 | tostring | PRC_7 | <MediaSize> | MediaSize{id: PRC_7, label: null, packageName: android, heightMils: 9055, widthMils: 6299, |
| android.print.PrintAttributes.MediaSize | PRC_8 | tostring | PRC_8 | <MediaSize> | MediaSize{id: PRC_8, label: null, packageName: android, heightMils: 12165, widthMils: 4724 |
| android.print.PrintAttributes.MediaSize | PRC_9 | tostring | PRC_9 | <MediaSize> | MediaSize{id: PRC_9, label: null, packageName: android, heightMils: 12756, widthMils: 9016 |
| android.print.PrintAttributes.MediaSize | ROC_16K | tostring | ROC_16K | <MediaSize> | MediaSize{id: ROC_16K, label: null, packageName: android, heightMils: 10629, widthMils: 76 |
| android.print.PrintAttributes.MediaSize | ROC_8K | tostring | ROC_8K | <MediaSize> | MediaSize{id: ROC_8K, label: null, packageName: android, heightMils: 15354, widthMils: 106 |
| android.print.PrintAttributes.MediaSize | UNKNOWN_LANDSCAPE | tostring | UNKNOWN_LANDSCAPE | <MediaSize> | MediaSize{id: UNKNOWN_LANDSCAPE, label: null, packageName: android, heightMils: 1, widthMi |
| android.print.PrintAttributes.MediaSize | UNKNOWN_PORTRAIT | tostring | UNKNOWN_PORTRAIT | <MediaSize> | MediaSize{id: UNKNOWN_PORTRAIT, label: null, packageName: android, heightMils: 2147483647, |
| android.print.PrintAttributes.MediaSize | asLandscape | tostring | asLandscape()#0 | <MediaSize> | MediaSize{id: Hello World 42, label: Hello World 42, packageName: null, heightMils: 7, wid |
| android.print.PrintJobInfo.Builder | build | tostring | build()#0 | <PrintJobInfo> | PrintJobInfo{label: null, id: null, state: STATE_UNKNOWN, printer: null, tag: null, creati |
| android.service.notification.ZenPolicy.Builder | build | tostring | build()#0 | <ZenPolicy> | ZenPolicy{priorityCategories=[], visualEffects=[], priorityCalls=unset, priorityMessages=u |
| android.text.DynamicLayout.Builder | obtain | tostring | obtain(CharSequence,TextPaint,int,)#0 | null | <Builder> |
| android.text.PrecomputedText.Params.Builder | build | tostring | build()#0 | <Params> | {textSize=12.0, textScaleX=1.0, textSkewX=0.0, letterSpacing=0.0, textLocale=[en_US], type |
| android.util.SparseArray | removeAtRange | tostring | removeAtRange(int,int,)#0 | void <SparseArray> | void {} |
| android.util.SparseLongArray | append | tostring | append(int,long,)#0 | void <SparseLongArray> | void {0=0} |
| android.util.SparseLongArray | clear | tostring | clear()#0 | void <SparseLongArray> | void {} |
| android.util.SparseLongArray | clone | tostring | clone()#0 | <SparseLongArray> | {} |
| android.util.SparseLongArray | put | tostring | put(int,long,)#0 | void <SparseLongArray> | void {0=0} |
| android.view.Display.HdrCapabilities | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_ACCESSIBILITY_FOCUS | tostring | ACTION_ACCESSIBILITY_FOCUS | <AccessibilityAction> | AccessibilityAction: ACTION_ACCESSIBILITY_FOCUS - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_CLEAR_ACCESSIBILITY_FOCUS | tostring | ACTION_CLEAR_ACCESSIBILITY_FOCUS | <AccessibilityAction> | AccessibilityAction: ACTION_CLEAR_ACCESSIBILITY_FOCUS - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_CLEAR_FOCUS | tostring | ACTION_CLEAR_FOCUS | <AccessibilityAction> | AccessibilityAction: ACTION_CLEAR_FOCUS - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_CLEAR_SELECTION | tostring | ACTION_CLEAR_SELECTION | <AccessibilityAction> | AccessibilityAction: ACTION_CLEAR_SELECTION - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_CLICK | tostring | ACTION_CLICK | <AccessibilityAction> | AccessibilityAction: ACTION_CLICK - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_COLLAPSE | tostring | ACTION_COLLAPSE | <AccessibilityAction> | AccessibilityAction: ACTION_COLLAPSE - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_CONTEXT_CLICK | tostring | ACTION_CONTEXT_CLICK | <AccessibilityAction> | AccessibilityAction: ACTION_CONTEXT_CLICK - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_COPY | tostring | ACTION_COPY | <AccessibilityAction> | AccessibilityAction: ACTION_COPY - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_CUT | tostring | ACTION_CUT | <AccessibilityAction> | AccessibilityAction: ACTION_CUT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_DISMISS | tostring | ACTION_DISMISS | <AccessibilityAction> | AccessibilityAction: ACTION_DISMISS - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_EXPAND | tostring | ACTION_EXPAND | <AccessibilityAction> | AccessibilityAction: ACTION_EXPAND - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_FOCUS | tostring | ACTION_FOCUS | <AccessibilityAction> | AccessibilityAction: ACTION_FOCUS - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_HIDE_TOOLTIP | tostring | ACTION_HIDE_TOOLTIP | <AccessibilityAction> | AccessibilityAction: ACTION_HIDE_TOOLTIP - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_LONG_CLICK | tostring | ACTION_LONG_CLICK | <AccessibilityAction> | AccessibilityAction: ACTION_LONG_CLICK - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_MOVE_WINDOW | tostring | ACTION_MOVE_WINDOW | <AccessibilityAction> | AccessibilityAction: ACTION_UNKNOWN - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_NEXT_AT_MOVEMENT_GRANULARITY | tostring | ACTION_NEXT_AT_MOVEMENT_GRANULARITY | <AccessibilityAction> | AccessibilityAction: ACTION_NEXT_AT_MOVEMENT_GRANULARITY - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_NEXT_HTML_ELEMENT | tostring | ACTION_NEXT_HTML_ELEMENT | <AccessibilityAction> | AccessibilityAction: ACTION_NEXT_HTML_ELEMENT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PAGE_DOWN | tostring | ACTION_PAGE_DOWN | <AccessibilityAction> | AccessibilityAction: ACTION_PAGE_DOWN - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PAGE_LEFT | tostring | ACTION_PAGE_LEFT | <AccessibilityAction> | AccessibilityAction: ACTION_PAGE_LEFT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PAGE_RIGHT | tostring | ACTION_PAGE_RIGHT | <AccessibilityAction> | AccessibilityAction: ACTION_PAGE_RIGHT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PAGE_UP | tostring | ACTION_PAGE_UP | <AccessibilityAction> | AccessibilityAction: ACTION_PAGE_UP - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PASTE | tostring | ACTION_PASTE | <AccessibilityAction> | AccessibilityAction: ACTION_PASTE - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PREVIOUS_AT_MOVEMENT_GRANULARITY | tostring | ACTION_PREVIOUS_AT_MOVEMENT_GRANULARITY | <AccessibilityAction> | AccessibilityAction: ACTION_PREVIOUS_AT_MOVEMENT_GRANULARITY - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_PREVIOUS_HTML_ELEMENT | tostring | ACTION_PREVIOUS_HTML_ELEMENT | <AccessibilityAction> | AccessibilityAction: ACTION_PREVIOUS_HTML_ELEMENT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_BACKWARD | tostring | ACTION_SCROLL_BACKWARD | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_BACKWARD - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_DOWN | tostring | ACTION_SCROLL_DOWN | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_DOWN - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_FORWARD | tostring | ACTION_SCROLL_FORWARD | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_FORWARD - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_LEFT | tostring | ACTION_SCROLL_LEFT | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_LEFT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_RIGHT | tostring | ACTION_SCROLL_RIGHT | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_RIGHT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_TO_POSITION | tostring | ACTION_SCROLL_TO_POSITION | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_TO_POSITION - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SCROLL_UP | tostring | ACTION_SCROLL_UP | <AccessibilityAction> | AccessibilityAction: ACTION_SCROLL_UP - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SELECT | tostring | ACTION_SELECT | <AccessibilityAction> | AccessibilityAction: ACTION_SELECT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SET_PROGRESS | tostring | ACTION_SET_PROGRESS | <AccessibilityAction> | AccessibilityAction: ACTION_SET_PROGRESS - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SET_SELECTION | tostring | ACTION_SET_SELECTION | <AccessibilityAction> | AccessibilityAction: ACTION_SET_SELECTION - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SET_TEXT | tostring | ACTION_SET_TEXT | <AccessibilityAction> | AccessibilityAction: ACTION_SET_TEXT - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SHOW_ON_SCREEN | tostring | ACTION_SHOW_ON_SCREEN | <AccessibilityAction> | AccessibilityAction: ACTION_SHOW_ON_SCREEN - null |
| android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction | ACTION_SHOW_TOOLTIP | tostring | ACTION_SHOW_TOOLTIP | <AccessibilityAction> | AccessibilityAction: ACTION_SHOW_TOOLTIP - null |
| android.view.accessibility.AccessibilityNodeInfo.TouchDelegateInfo | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.view.accessibility.AccessibilityWindowInfo | getBoundsInScreen | tostring | getBoundsInScreen(Rect,)#0 | void <AccessibilityWindowInfo> | void AccessibilityWindowInfo[title=null, id=-1, type=<UNKNOWN>, layer=-1, bounds=Rect(0, 0 |
| android.view.accessibility.AccessibilityWindowInfo | obtain | tostring | obtain()#0 | <AccessibilityWindowInfo> | AccessibilityWindowInfo[title=null, id=-1, type=<UNKNOWN>, layer=-1, bounds=Rect(0, 0 - 0, |
| android.view.accessibility.AccessibilityWindowInfo | recycle | tostring | recycle()#0 | void <AccessibilityWindowInfo> | void AccessibilityWindowInfo[title=null, id=-1, type=<UNKNOWN>, layer=-1, bounds=Rect(0, 0 |
| android.view.inputmethod.InputMethodSubtype.InputMethodSubtypeBuilder | build | tostring | build()#0 | null | <InputMethodSubtype> |
| android.widget.RemoteViews.RemoteResponse | fromFillInIntent | tostring | fromFillInIntent(Intent,)#0 | null | <RemoteResponse> |
| android.widget.RemoteViews.RemoteResponse | fromPendingIntent | tostring | fromPendingIntent(PendingIntent,)#0 | null | <RemoteResponse> |
| java.lang.Iterable | spliterator | tostring | spliterator()#0 | <IteratorSpliterator> | <ArrayListSpliterator> |
| java.util.Collection | spliterator | tostring | spliterator()#0 | <IteratorSpliterator> | <ArrayListSpliterator> |
| java.util.Collections | emptyEnumeration | tostring | emptyEnumeration()#0 | <> | <EmptyEnumeration> |
| java.util.Collections | emptyIterator | tostring | emptyIterator()#0 | <> | <EmptyIterator> |
| java.util.Collections | emptyListIterator | tostring | emptyListIterator()#0 | <FullListIterator> | <EmptyListIterator> |
| java.util.PriorityQueue | spliterator | tostring | spliterator()#0 | <ArraySpliterator> | <PriorityQueueSpliterator> |
| java.util.Random | doubles | tostring | doubles(long,)#0 | <> | <Head> |
| java.util.Random | ints | tostring | ints(long,)#0 | <> | <Head> |
| java.util.Random | longs | tostring | longs(long,)#0 | <> | <Head> |
| java.util.regex.Pattern | asPredicate | tostring | asPredicate()#0 | <> | <lambda> |
