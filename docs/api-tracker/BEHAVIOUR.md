# Behaviour check (scripts/api-diff.py)

Reference: Android 10. 14848 members in the safe value classes: match 12688, untested 1028, differs 490, ran 314, lenient 180, tostring 144, timeout 4.
`differs` = wrong result; `lenient` = Android 10 rejects the input and we accept it (or throws another exception); `tostring` = cosmetic.
`ran` = returned without an obvious fault, NOT verified. `untested` = no instance could be built or the result is random.

| class | member | verdict | call | ours | Android 10 |
|---|---|---|---|---|---|
| android.accessibilityservice.AccessibilityServiceInfo | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode | roundtrip lost isDirectBootAware! getId! |
| android.app.ActivityManager.TaskDescription | readFromParcel | differs | readFromParcel(Parcel,)#0 | void <TaskDescription> getLabel=null getPrimaryColor=0 | void TaskDescription Label: null Icon: null IconRes: 0 IconFilename: null colorPrimary: 0  |
| android.app.ActivityOptions | toBundle | differs | toBundle()#0 | Bundle[{}] | Bundle[{android:activity.animType=0}] |
| android.app.DownloadManager.Request | setDestinationInExternalFilesDir | differs | setDestinationInExternalFilesDir(Context,String,String,)#0 | !IllegalStateException | this |
| android.app.DownloadManager.Request | setDestinationInExternalPublicDir | differs | setDestinationInExternalPublicDir(String,String,)#0 | !IllegalStateException | this |
| android.app.Notification | clone | differs | clone()#0 | Notification(pri=0 contentView=null vibrate=null sound=null defaults=0x0 flags=0x0 kind=[n | Notification(channel=null pri=0 contentView=null vibrate=null sound=null defaults=0x0 flag |
| android.app.Notification.Builder | build | differs | build()#0 | Notification(pri=0 contentView=android/0x1090092 vibrate=null sound=null defaults=0x0 flag | Notification(channel=null pri=0 contentView=android/0x109009e vibrate=null sound=null defa |
| android.app.Notification.Builder | getNotification | differs | getNotification()#0 | Notification(pri=0 contentView=android/0x1090092 vibrate=null sound=null defaults=0x0 flag | Notification(channel=null pri=0 contentView=android/0x109009e vibrate=null sound=null defa |
| android.app.Notification.Builder | setBubbleMetadata | differs | setBubbleMetadata(BubbleMetadata,)#0 | built null get null | built <BubbleMetadata> get <BubbleMetadata> |
| android.app.Notification.Builder | setLargeIcon | differs | setLargeIcon(Icon,)#0 | built Icon(typ=BITMAP_MASKABLE size=4x4) get Icon(typ=BITMAP size=4x4) | built Icon(typ=BITMAP_MASKABLE size=4x4) get Icon(typ=BITMAP_MASKABLE size=4x4) |
| android.app.Notification.Builder | setPublicVersion | differs | setPublicVersion(Notification,)#0 | built Notification(pri=0 contentView=null vibrate=null sound=null defaults=0x0 flags=0x0 k | built Notification(channel=null pri=0 contentView=null vibrate=null sound=null defaults=0x |
| android.app.Notification.Builder | setSmallIcon | differs | setSmallIcon(Icon,)#0 | built Icon(typ=BITMAP_MASKABLE size=4x4) get null | built Icon(typ=BITMAP_MASKABLE size=4x4) get Icon(typ=BITMAP_MASKABLE size=4x4) |
| android.app.admin.ConnectEvent | getInetAddress | differs | getInetAddress()#0 | !SecurityException | ip6-localhost/::1 |
| android.app.job.JobInfo.Builder | setRequiredNetwork | differs | setRequiredNetwork(NetworkRequest,)#0 | built NetworkRequest [ caps=0xe000 transports=0x0 ] get NetworkRequest [ caps=0xe000 trans | built NetworkRequest [ NONE id=0, [ Capabilities: NOT_RESTRICTED&TRUSTED&NOT_VPN Uid: 2000 |
| android.app.job.JobInfo.Builder | setRequiredNetworkType | differs | setRequiredNetworkType(int,)#1 | built 7 getBackoffPolicy=1 getClipGrantFlags=0 getEstimatedNetworkDownloadBytes=-1 getEsti | built 7 getBackoffPolicy=1 getClipGrantFlags=0 getEstimatedNetworkDownloadBytes=-1 getEsti |
| android.app.slice.SliceSpec | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode! | roundtrip lost hashCode |
| android.appwidget.AppWidgetProviderInfo | clone | differs | clone()#0 | AppWidgetProviderInfo(provider=null) | <toString!NullPointerException> |
| android.content.Intent | makeMainSelectorActivity | differs | makeMainSelectorActivity(String,String,)#0 | Intent { act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] sel={act= c | Intent { act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] sel=act= ca |
| android.content.Intent | readFromParcel | differs | readFromParcel(Parcel,)#0 | void Intent { (has extras) } getAction=null getCategories=null getComponent=null getData=n | void Intent { (has extras) u=0 } getAction=null getCategories=null getComponent=null getDa |
| android.content.Intent | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode | roundtrip lost hashCode getLaunchToken |
| android.content.pm.PackageInstaller.SessionInfo | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode | roundtrip lost isStagedSessionApplied! isStagedSessionFailed! isStagedSessionReady! getSta |
| android.content.pm.ProviderInfo | dump | differs | dump(Printer,String,)#0 | void ContentProviderInfo{name=null className=null} .authority=null .banner=0 .descriptionR | void ContentProviderInfo{name=null className=null} .authority=null .banner=0 .descriptionR |
| android.content.pm.ResolveInfo | dump | differs | dump(Printer,String,)#0 | void <toString!NullPointerException> .icon=0 .isDefault=false .isInstantAppAvailable=false | void <toString!IllegalStateException> .icon=0 .isDefault=false .isInstantAppAvailable=fals |
| android.content.pm.ResolveInfo | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode | roundtrip lost getIconResource! hashCode |
| android.content.pm.ShortcutInfo | getRank | differs | getRank()#0 | 0 | 2147483647 |
| android.content.pm.ShortcutInfo | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost hashCode | roundtrip lost getImplicitRank hashCode |
| android.content.res.Configuration | fontScale | differs | fontScale | 1.0 | 0.0 |
| android.content.res.Configuration | setLayoutDirection | differs | setLayoutDirection(Locale,)#0 | void {1.0 ?mcc?mnc ?locale ldltr ?swdp ?wdp ?hdp ?density ?lsize ?long ?orien ?uimode ?nig | void {0.0 ?mcc?mnc ?localeList ldltr ?swdp ?wdp ?hdp ?density ?lsize ?long ?ldr ?wideColor |
| android.content.res.Configuration | setLocale | differs | setLocale(Locale,)#0 | void {1.0 ?mcc?mnc hello world 42 ldltr ?swdp ?wdp ?hdp ?density ?lsize ?long ?orien ?uimo | void {0.0 ?mcc?mnc [hello world 42] ldltr ?swdp ?wdp ?hdp ?density ?lsize ?long ?ldr ?wide |
| android.content.res.Configuration | setTo | differs | setTo(Configuration,)#0 | void {1.0 ?mcc?mnc ?locale ?layoutDir ?swdp ?wdp ?hdp ?density ?lsize ?long ?orien ?uimode | void {0.0 ?mcc?mnc ?localeList ?layoutDir ?swdp ?wdp ?hdp ?density ?lsize ?long ?ldr ?wide |
| android.content.res.Configuration | setToDefaults | differs | setToDefaults()#0 | void {1.0 ?mcc?mnc ?locale ?layoutDir ?swdp ?wdp ?hdp ?density ?lsize ?long ?orien ?uimode | void {1.0 ?mcc?mnc ?localeList ?layoutDir ?swdp ?wdp ?hdp ?density ?lsize ?long ?ldr ?wide |
| android.graphics.Bitmap | recycle | differs | recycle()#0 | void <Bitmap> getAllocationByteCount=64 getByteCount=64 getConfig=ARGB_8888 getHeight=4 ge | void <Bitmap> getAllocationByteCount=0 getByteCount=0 getConfig=ARGB_8888 getHeight=4 getR |
| android.graphics.Bitmap | setColorSpace | differs | setColorSpace(ColorSpace,)#0 | set sRGB IEC61966-2.1 (Linear) (id=1, model=RGB) before sRGB IEC61966-2.1 (id=0, model=RGB | set sRGB IEC61966-2.1 (Linear) (id=1, model=RGB) before sRGB IEC61966-2.1 (id=0, model=RGB |
| android.graphics.Bitmap | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost getLayoutBounds hasMipMap getAllocationByteCount getGenerationId hashCode | roundtrip lost hasMipMap getAllocationByteCount getGenerationId hashCode getNativeInstance |
| android.graphics.Canvas | concat | differs | concat(Matrix,)#0 | void <Canvas> arg0=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getClipBounds=Rec | void <Canvas> arg0=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getClipBounds=Rec |
| android.graphics.Canvas | drawARGB | differs | drawARGB(int,int,int,int,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawArc | differs | drawArc(RectF,float,float,boolean,Paint,)#0 | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 g | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 g |
| android.graphics.Canvas | drawBitmap | differs | drawBitmap(Bitmap,Matrix,Paint,)#0 | void <Canvas> arg1=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getClipBounds=Rec | void <Canvas> arg1=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getClipBounds=Rec |
| android.graphics.Canvas | drawBitmapMesh | differs | drawBitmapMesh(Bitmap,int,int,float[],int,int[],int,Paint,)#0 | void <Canvas> arg3=0:[] arg5=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBi | void <Canvas> arg3=0:[] arg5=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBi |
| android.graphics.Canvas | drawCircle | differs | drawCircle(float,float,float,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawColor | differs | drawColor(int,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawDoubleRoundRect | differs | drawDoubleRoundRect(RectF,float,float,RectF,float,float,Paint,)#0 | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) arg3=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds= | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) arg3=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds= |
| android.graphics.Canvas | drawLine | differs | drawLine(float,float,float,float,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawLines | differs | drawLines(float[],Paint,)#0 | void <Canvas> arg0=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight | void <Canvas> arg0=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight |
| android.graphics.Canvas | drawOval | differs | drawOval(RectF,Paint,)#0 | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 g | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 g |
| android.graphics.Canvas | drawPaint | differs | drawPaint(Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawPath | differs | drawPath(Path,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawPicture | differs | drawPicture(Picture,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawPoint | differs | drawPoint(float,float,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawPoints | differs | drawPoints(float[],Paint,)#0 | void <Canvas> arg0=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight | void <Canvas> arg0=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight |
| android.graphics.Canvas | drawPosText | differs | drawPosText(String,float[],Paint,)#0 | void <Canvas> arg1=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight | void <Canvas> arg1=0:[] getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight |
| android.graphics.Canvas | drawRGB | differs | drawRGB(int,int,int,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawRect | differs | drawRect(Rect,Paint,)#0 | void <Canvas> arg0=Rect(1, 2 - 30, 40) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaxi | void <Canvas> arg0=Rect(1, 2 - 30, 40) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaxi |
| android.graphics.Canvas | drawRoundRect | differs | drawRoundRect(RectF,float,float,Paint,)#0 | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 g | void <Canvas> arg0=RectF(0.0, 0.0, 0.0, 0.0) getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 g |
| android.graphics.Canvas | drawText | differs | drawText(CharSequence,int,int,float,float,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawTextOnPath | differs | drawTextOnPath(String,Path,float,float,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawTextRun | differs | drawTextRun(CharSequence,int,int,int,int,float,float,boolean,Paint,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | drawVertices | differs | drawVertices(VertexMode,int,float[],int,float[],int,int[],int,short[],int,int,Paint,)#0 | void <Canvas> arg2=0:[] arg4=0:[] arg6=0:[] arg8=0:[] getClipBounds=Rect(0, 0 - 0, 0) getH | void <Canvas> arg2=0:[] arg4=0:[] arg6=0:[] arg8=0:[] getClipBounds=Rect(0, 0 - 0, 0) getH |
| android.graphics.Canvas | getMatrix | differs | getMatrix(Matrix,)#0 | void <Canvas> arg0=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getClipBounds=Rec | void <Canvas> arg0=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getClipBounds=Rec |
| android.graphics.Canvas | isOpaque | differs | isOpaque()#0 | true | false |
| android.graphics.Canvas | restoreToCount | differs | restoreToCount(int,)#1 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | rotate | differs | rotate(float,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | scale | differs | scale(float,float,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | skew | differs | skew(float,float,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.Canvas | translate | differs | translate(float,float,)#0 | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get | void <Canvas> getClipBounds=Rect(0, 0 - 0, 0) getHeight=0 getMaximumBitmapHeight=32766 get |
| android.graphics.ColorSpace | match | differs | match(float[],TransferParameters,)#0 | null | sRGB IEC61966-2.1 (id=0, model=RGB) |
| android.graphics.ColorSpace.Connector | transform | differs | transform(float,float,float,)#1 | 3:[1.0, 0.99999994, 0.9999999] | 3:[0.9999999, 1.0, 0.9999999] |
| android.graphics.Paint | clearShadowLayer | differs | clearShadowLayer()#0 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 |
| android.graphics.Paint | getFlags | differs | getFlags()#0 | 256 | 1282 |
| android.graphics.Paint | getStrikeThruPosition | differs | getStrikeThruPosition()#0 | -3.8964844 | -3.7619052 |
| android.graphics.Paint | getStrikeThruThickness | differs | getStrikeThruThickness()#0 | 1.0 | 0.6666667 |
| android.graphics.Paint | getTextBounds | differs | getTextBounds(CharSequence,int,int,Rect,)#0 | void <Paint> .mBidiFlags=2 arg3=Rect(0, 0 - 0, 0) getAlpha=255 getBidiFlags=2 getBlendMode | void <Paint> .mBidiFlags=2 arg3=Rect(0, 0 - 0, 0) getAlpha=255 getBidiFlags=2 getBlendMode |
| android.graphics.Paint | getTextPath | differs | getTextPath(String,int,int,float,float,Path,)#0 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 |
| android.graphics.Paint | getUnderlinePosition | differs | getUnderlinePosition()#0 | 1.1132813 | 0.87890625 |
| android.graphics.Paint | getUnderlineThickness | differs | getUnderlineThickness()#0 | 1.0 | 0.5859375 |
| android.graphics.Paint | hasGlyph | differs | hasGlyph(String,)#1 | true | false |
| android.graphics.Paint | isFilterBitmap | differs | isFilterBitmap()#0 | false | true |
| android.graphics.Paint | measureText | differs | measureText(String,)#1 | 79.0 | 80.0 |
| android.graphics.Paint | reset | differs | reset()#0 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 |
| android.graphics.Paint | set | differs | set(Paint,)#0 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 |
| android.graphics.Paint | setARGB | differs | setARGB(int,int,int,int,)#0 | void <Paint> .mBidiFlags=2 getAlpha=0 getBidiFlags=2 getBlendMode=null getColor=0 getColor | void <Paint> .mBidiFlags=2 getAlpha=0 getBidiFlags=2 getBlendMode=null getColor=0 getColor |
| android.graphics.Paint | setColor | differs | setColor(long,)#0 | void <Paint> .mBidiFlags=2 getAlpha=0 getBidiFlags=2 getBlendMode=null getColor=0 getColor | void <Paint> .mBidiFlags=2 getAlpha=0 getBidiFlags=2 getBlendMode=null getColor=0 getColor |
| android.graphics.Paint | setFilterBitmap | differs | setFilterBitmap(boolean,)#0 | set false before false after false | set false before true after false |
| android.graphics.Paint | setFlags | differs | setFlags(int,)#0 | set 0 before 256 after 0 | set 0 before 1282 after 0 |
| android.graphics.Paint | setShadowLayer | differs | setShadowLayer(float,float,float,int,)#0 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 | void <Paint> .mBidiFlags=2 getAlpha=255 getBidiFlags=2 getBlendMode=null getColor=-1677721 |
| android.graphics.Path | addRoundRect | differs | addRoundRect(RectF,float,float,Direction,)#0 | void <Path> .isSimplePath=false arg0=RectF(0.0, 0.0, 0.0, 0.0) getFillType=WINDING isConve | void <Path> .isSimplePath=false arg0=RectF(0.0, 0.0, 0.0, 0.0) getFillType=WINDING isConve |
| android.graphics.Path | offset | differs | offset(float,float,)#0 | void <Path> .isSimplePath=false getFillType=WINDING isConvex=true isEmpty=true isInverseFi | void <Path> .isSimplePath=true getFillType=WINDING isConvex=true isEmpty=true isInverseFil |
| android.graphics.RenderNode | computeApproximateMemoryUsage | differs | computeApproximateMemoryUsage()#0 | 256 | 1088 |
| android.graphics.RenderNode | getInverseMatrix | differs | getInverseMatrix(Matrix,)#0 | void <RenderNode> arg0=Matrix{[1.0, -0.0, 0.0][-0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getAlpha=1. | void <RenderNode> arg0=Matrix{[1.0, 0.0, 0.0][0.0, 1.0, 0.0][0.0, 0.0, 1.0]} getAlpha=1.0  |
| android.graphics.Typeface.Builder | setFontVariationSettings | differs | setFontVariationSettings(FontVariationAxis[],)#0 | built 0:[] getStyle=2 getWeight=400 isBold=false isItalic=true | built 0:[] getStyle=2 getWeight=7 isBold=false isItalic=true |
| android.graphics.Typeface.Builder | setTtcIndex | differs | setTtcIndex(int,)#0 | built 0 getStyle=2 getWeight=400 isBold=false isItalic=true | built 0 getStyle=2 getWeight=7 isBold=false isItalic=true |
| android.graphics.Typeface.Builder | setWeight | differs | setWeight(int,)#1 | built 7 get 400 | built 7 get 7 |
| android.graphics.drawable.AnimatedImageDrawable | clearAnimationCallbacks | differs | clearAnimationCallbacks()#0 | void <AnimatedImageDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigura | void <AnimatedImageDrawable> getAlpha=! getBounds=Rect(0, 0 - 0, 0) getChangingConfigurati |
| android.graphics.drawable.AnimatedVectorDrawable | clearAnimationCallbacks | differs | clearAnimationCallbacks()#0 | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur |
| android.graphics.drawable.AnimatedVectorDrawable | draw | differs | draw(Canvas,)#0 | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur |
| android.graphics.drawable.AnimatedVectorDrawable | reset | differs | reset()#0 | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur |
| android.graphics.drawable.AnimatedVectorDrawable | setColorFilter | differs | setColorFilter(int,Mode,)#0 | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur | void <AnimatedVectorDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigur |
| android.graphics.drawable.ColorStateListDrawable | getColorStateList | differs | getColorStateList()#0 | ColorStateList{mStateSpecs=[[]]mColors=[0]mDefaultColor=0} | ColorStateList{mThemeAttrs=nullmChangingConfigurations=0mStateSpecs=[[]]mColors=[0]mDefaul |
| android.graphics.drawable.ColorStateListDrawable | setColorStateList | differs | setColorStateList(ColorStateList,)#0 | set ColorStateList{mStateSpecs=[[0, 0], [0, 0]]mColors=[7, 7]mDefaultColor=7} before Color | set ColorStateList{mThemeAttrs=nullmChangingConfigurations=0mStateSpecs=[[0, 0], [0, 0]]mC |
| android.graphics.drawable.Drawable | setAutoMirrored | differs | setAutoMirrored(boolean,)#1 | set true before false after true | set true before false after false |
| android.graphics.drawable.DrawableContainer | draw | differs | draw(Canvas,)#0 | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration |
| android.graphics.drawable.DrawableContainer | invalidateDrawable | differs | invalidateDrawable(Drawable,)#0 | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration |
| android.graphics.drawable.DrawableContainer | scheduleDrawable | differs | scheduleDrawable(Drawable,Runnable,long,)#0 | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration |
| android.graphics.drawable.DrawableContainer | unscheduleDrawable | differs | unscheduleDrawable(Drawable,Runnable,)#0 | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration | void <DrawableContainer> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration |
| android.graphics.drawable.GradientDrawable | draw | differs | draw(Canvas,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.GradientDrawable | setColor | differs | setColor(ColorStateList,)#0 | set ColorStateList{mStateSpecs=[[0, 0], [0, 0]]mColors=[7, 7]mDefaultColor=7} before null  | set ColorStateList{mThemeAttrs=nullmChangingConfigurations=0mStateSpecs=[[0, 0], [0, 0]]mC |
| android.graphics.drawable.GradientDrawable | setColorFilter | differs | setColorFilter(int,Mode,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.GradientDrawable | setColors | differs | setColors(int[],float[],)#0 | void <GradientDrawable> arg0=0:[] arg1=0:[] getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getCh | void <GradientDrawable> arg0=0:[] arg1=0:[] getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getCh |
| android.graphics.drawable.GradientDrawable | setDither | differs | setDither(boolean,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.GradientDrawable | setGradientCenter | differs | setGradientCenter(float,float,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.GradientDrawable | setPadding | differs | setPadding(int,int,int,int,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.GradientDrawable | setSize | differs | setSize(int,int,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.GradientDrawable | setStroke | differs | setStroke(int,ColorStateList,)#0 | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations | void <GradientDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfigurations |
| android.graphics.drawable.Icon | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost getResId! hashCode getResPackage! | roundtrip lost getDataLength! getDataOffset! getResId! hashCode getResPackage! getUriStrin |
| android.graphics.drawable.LayerDrawable | setColorFilter | differs | setColorFilter(ColorFilter,)#0 | set <ColorFilter> before null after <ColorFilter> | set <ColorFilter> before null after null |
| android.graphics.drawable.NinePatchDrawable | draw | differs | draw(Canvas,)#0 | void <NinePatchDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration | void <NinePatchDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration |
| android.graphics.drawable.NinePatchDrawable | setColorFilter | differs | setColorFilter(ColorFilter,)#0 | set <ColorFilter> before null after <ColorFilter> | set <ColorFilter> before null after null |
| android.graphics.drawable.NinePatchDrawable | setDither | differs | setDither(boolean,)#0 | void <NinePatchDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration | void <NinePatchDrawable> getAlpha=255 getBounds=Rect(0, 0 - 0, 0) getChangingConfiguration |
| android.graphics.drawable.RippleDrawable | setColor | differs | setColor(ColorStateList,)#0 | void <RippleDrawable> getAlpha=0 getBottomPadding=-1 getBounds=Rect(0, 0 - 0, 0) getChangi | void <RippleDrawable> getAlpha=0 getBottomPadding=-1 getBounds=Rect(0, 0 - 0, 0) getChangi |
| android.graphics.drawable.ShapeDrawable | setColorFilter | differs | setColorFilter(ColorFilter,)#0 | set <ColorFilter> before null after <ColorFilter> | set <ColorFilter> before null after null |
| android.graphics.fonts.Font | getBuffer | differs | getBuffer()#0 | java.nio.DirectByteBuffer[pos=0 lim=5116 cap=5116] | java.nio.DirectByteBuffer[pos=0 lim=4540 cap=4540] |
| android.graphics.fonts.SystemFonts | getAvailableFonts | differs | getAvailableFonts()#0 | [<Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, <Font>, < | [Font {path=/system/fonts/CarroisGothicSC-Regular.ttf, style=FontStyle { weight=400, slant |
| android.location.Location | dump | differs | dump(Printer,String,)#0 | void Location[Hello World 42 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAl | void Location[Hello World 42 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAc |
| android.location.Location | removeAccuracy | differs | removeAccuracy()#0 | void Location[Hello World 42 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAl | void Location[Hello World 42 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAc |
| android.location.Location | removeAltitude | differs | removeAltitude()#0 | void Location[Hello World 42 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAl | void Location[Hello World 42 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAc |
| android.location.Location | removeBearing | differs | removeBearing()#0 | void Location[Hello World 42 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAl | void Location[Hello World 42 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAc |
| android.location.Location | removeSpeed | differs | removeSpeed()#0 | void Location[Hello World 42 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAl | void Location[Hello World 42 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAc |
| android.location.Location | reset | differs | reset()#0 | void Location[null 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAltitude=0.0 | void Location[null 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAcc=???] get |
| android.location.Location | set | differs | set(Location,)#0 | void Location[Hello World 42 0.000000,0.000000 acc=??? t=?!? et=?!?] getAccuracy=0.0 getAl | void Location[Hello World 42 0.000000,0.000000 hAcc=??? t=?!? et=?!? vAcc=??? sAcc=??? bAc |
| android.media.AudioTrack.Builder | setSessionId | differs | setSessionId(int,)#0 | built 0 getAudioFormat=2 getBufferCapacityInFrames=3072 getBufferSizeInFrames=3072 getChan | built 0 getAudioFormat=2 getBufferCapacityInFrames=2116 getBufferSizeInFrames=2116 getChan |
| android.media.CamcorderProfile | audioBitRate | differs | audioBitRate | 128000 | 12200 |
| android.media.CamcorderProfile | audioCodec | differs | audioCodec | 3 | 1 |
| android.media.CamcorderProfile | audioSampleRate | differs | audioSampleRate | 48000 | 8000 |
| android.media.CamcorderProfile | duration | differs | duration | 30 | 60 |
| android.media.CamcorderProfile | videoBitRate | differs | videoBitRate | 767000 | 128000 |
| android.media.MediaCodec.CryptoInfo | set | differs | set(int,int[],int[],byte[],byte[],int,)#0 | void <CryptoInfo> .mode=0 .numBytesOfClearData=0:[] .numBytesOfEncryptedData=0:[] .numSubS | void 0 subsamples, key [], iv [], clear [], encrypted [] .mode=0 .numBytesOfClearData=0:[] |
| android.media.MediaCodec.CryptoInfo | setPattern | differs | setPattern(Pattern,)#0 | void <CryptoInfo> .mode=0 .numBytesOfClearData=null .numBytesOfEncryptedData=null .numSubS | void <toString!NullPointerException> .mode=0 .numBytesOfClearData=null .numBytesOfEncrypte |
| android.media.MediaCodecInfo | getCanonicalName | differs | getCanonicalName()#0 | "OMX.MARVELL.VIDEO.HW.CODA7542DECODER" | "c2.android.aac.decoder" |
| android.media.MediaCodecInfo | getName | differs | getName()#0 | "OMX.MARVELL.VIDEO.HW.CODA7542DECODER" | "c2.android.aac.decoder" |
| android.media.MediaCodecInfo | getSupportedTypes | differs | getSupportedTypes()#0 | 6:["video/3gpp", "video/avc", "video/mjpeg", "video/mp4v-es", "video/wvc1", "video/x-ms-wm | 1:["audio/mp4a-latm"] |
| android.media.MediaCodecInfo | isHardwareAccelerated | differs | isHardwareAccelerated()#0 | true | false |
| android.media.MediaCodecInfo | isSoftwareOnly | differs | isSoftwareOnly()#0 | false | true |
| android.media.MediaCodecInfo | isVendor | differs | isVendor()#0 | true | false |
| android.media.MediaFormat | createAudioFormat | differs | createAudioFormat(String,int,int,)#0 | {channel-count=0, mime=, sample-rate=0} | {sample-rate=0, mime=, channel-count=0} |
| android.media.MediaFormat | createVideoFormat | differs | createVideoFormat(String,int,int,)#0 | {height=0, width=0, mime=} | {mime=, width=0, height=0} |
| android.media.MediaFormat | getByteBuffer | differs | getByteBuffer(String,ByteBuffer,)#0 | java.nio.ByteArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=7] |
| android.media.MediaFormat | setByteBuffer | differs | setByteBuffer(String,ByteBuffer,)#0 | void {=java.nio.ByteArrayBuffer[pos=0 lim=7 cap=7]} getFeatures=[] getKeys=[""] | void {=java.nio.HeapByteBuffer[pos=0 lim=7 cap=7]} getFeatures=[] getKeys=[""] |
| android.media.MediaFormat | setFeatureEnabled | differs | setFeatureEnabled(String,boolean,)#0 | void {feature-=0} getFeatures=[] getKeys=["feature-"] | void {feature-=0} getFeatures=[""] getKeys=[] |
| android.media.audiofx.DynamicsProcessing.Config | getPostEqByChannelIndex | differs | getPostEqByChannelIndex(int,)#0 |  Stage InUse: true  Stage Enabled: true  Band Count: 2 --->EqBands: 2   Band 0  Enabled: t |  Stage InUse: true  Stage Enabled: true  Band Count: 2 --->EqBands: 2   Band 0  Enabled: t |
| android.media.audiofx.DynamicsProcessing.Config | getPreEqByChannelIndex | differs | getPreEqByChannelIndex(int,)#0 |  Stage InUse: true  Stage Enabled: true  Band Count: 2 --->EqBands: 2   Band 0  Enabled: t |  Stage InUse: true  Stage Enabled: true  Band Count: 2 --->EqBands: 2   Band 0  Enabled: t |
| android.net.NetworkRequest.Builder | build | differs | build()#0 | NetworkRequest [ caps=0xe000 transports=0x0 ] | NetworkRequest [ NONE id=0, [ Capabilities: NOT_RESTRICTED&TRUSTED&NOT_VPN Uid: 2000] ] |
| android.net.wifi.WifiInfo | getFrequency | differs | getFrequency()#0 | 0 | -1 |
| android.net.wifi.WifiInfo | getMacAddress | differs | getMacAddress()#0 | null | "02:00:00:00:00:00" |
| android.net.wifi.WifiInfo | getRssi | differs | getRssi()#0 | -9999 | -127 |
| android.net.wifi.WifiInfo | getRxLinkSpeedMbps | differs | getRxLinkSpeedMbps()#0 | -1 | 0 |
| android.net.wifi.WifiInfo | getTxLinkSpeedMbps | differs | getTxLinkSpeedMbps()#0 | -1 | 0 |
| android.net.wifi.WifiInfo | writeToParcel | differs | writeToParcel(Parcel,int,)#0 | roundtrip lost getHiddenSSID hashCode | roundtrip lost hashCode |
| android.net.wifi.hotspot2.PasspointConfiguration | setCredential | differs | setCredential(Credential,)#0 | set <Credential> before null after <Credential> | set Realm: null CreationTime: Not specified ExpirationTime: Not specified CheckAAAServerSt |
| android.os.BaseBundle | putAll | differs | putAll(PersistableBundle,)#0 | void Bundle[{Hello World 42=v, =e}] getPairValue="v" hasFileDescriptors=false isEmpty=fals | void Bundle[{=e, Hello World 42=v}] getPairValue="e" hasFileDescriptors=false isEmpty=fals |
| android.os.BaseBundle | putBoolean | differs | putBoolean(String,boolean,)#0 | void Bundle[{Hello World 42=v, =false}] getPairValue="v" hasFileDescriptors=false isEmpty= | void Bundle[{=false, Hello World 42=v}] getPairValue=null hasFileDescriptors=false isEmpty |
| android.os.BaseBundle | putBooleanArray | differs | putBooleanArray(String,boolean[],)#0 | void Bundle[{Hello World 42=v, =[]}] arg1=0:[] getPairValue="v" hasFileDescriptors=false i | void Bundle[{=[], Hello World 42=v}] arg1=0:[] getPairValue=null hasFileDescriptors=false  |
| android.os.BaseBundle | putDouble | differs | putDouble(String,double,)#0 | void Bundle[{Hello World 42=v, =0.0}] getPairValue="v" hasFileDescriptors=false isEmpty=fa | void Bundle[{=0.0, Hello World 42=v}] getPairValue=null hasFileDescriptors=false isEmpty=f |
| android.os.BaseBundle | putDoubleArray | differs | putDoubleArray(String,double[],)#0 | void Bundle[{Hello World 42=v, =[]}] arg1=0:[] getPairValue="v" hasFileDescriptors=false i | void Bundle[{=[], Hello World 42=v}] arg1=0:[] getPairValue=null hasFileDescriptors=false  |
| android.os.BaseBundle | putInt | differs | putInt(String,int,)#0 | void Bundle[{Hello World 42=v, =0}] getPairValue="v" hasFileDescriptors=false isEmpty=fals | void Bundle[{=0, Hello World 42=v}] getPairValue=null hasFileDescriptors=false isEmpty=fal |
| android.os.BaseBundle | putIntArray | differs | putIntArray(String,int[],)#0 | void Bundle[{Hello World 42=v, =[]}] arg1=0:[] getPairValue="v" hasFileDescriptors=false i | void Bundle[{=[], Hello World 42=v}] arg1=0:[] getPairValue=null hasFileDescriptors=false  |
| android.os.BaseBundle | putLong | differs | putLong(String,long,)#0 | void Bundle[{Hello World 42=v, =0}] getPairValue="v" hasFileDescriptors=false isEmpty=fals | void Bundle[{=0, Hello World 42=v}] getPairValue=null hasFileDescriptors=false isEmpty=fal |
| android.os.BaseBundle | putLongArray | differs | putLongArray(String,long[],)#0 | void Bundle[{Hello World 42=v, =[]}] arg1=0:[] getPairValue="v" hasFileDescriptors=false i | void Bundle[{=[], Hello World 42=v}] arg1=0:[] getPairValue=null hasFileDescriptors=false  |
| android.os.BaseBundle | putString | differs | putString(String,String,)#0 | void Bundle[{Hello World 42=v, =}] getPairValue="v" hasFileDescriptors=false isEmpty=false | void Bundle[{=, Hello World 42=v}] getPairValue="" hasFileDescriptors=false isEmpty=false  |
| android.os.BaseBundle | putStringArray | differs | putStringArray(String,String[],)#0 | void Bundle[{Hello World 42=v, =[]}] arg1=0:[] getPairValue="v" hasFileDescriptors=false i | void Bundle[{=[], Hello World 42=v}] arg1=0:[] getPairValue=null hasFileDescriptors=false  |
| android.os.Bundle | deepCopy | differs | deepCopy()#0 | Bundle[mParcelledData.dataSize=4] | Bundle[{}] |
| android.os.Bundle | setClassLoader | differs | setClassLoader(ClassLoader,)#0 | set dalvik.system.PathClassLoader[DexPathList[[zip file "/data/local/tmp/apidiff/probe.jar | set dalvik.system.PathClassLoader[DexPathList[[zip file "/data/local/tmp/apidiff/probe.jar |
| android.print.PrintAttributes.MediaSize | ISO_A0 | differs | ISO_A0 | MediaSize{id: ISO_A0, label: ISO A0, packageName: null, heightMils: 46810, widthMils: 3311 | MediaSize{id: ISO_A0, label: null, packageName: android, heightMils: 46810, widthMils: 331 |
| android.print.PrintAttributes.MediaSize | ISO_A1 | differs | ISO_A1 | MediaSize{id: ISO_A1, label: ISO A1, packageName: null, heightMils: 33110, widthMils: 2339 | MediaSize{id: ISO_A1, label: null, packageName: android, heightMils: 33110, widthMils: 233 |
| android.print.PrintAttributes.MediaSize | ISO_A10 | differs | ISO_A10 | MediaSize{id: ISO_A10, label: ISO A10, packageName: null, heightMils: 1460, widthMils: 102 | MediaSize{id: ISO_A10, label: null, packageName: android, heightMils: 1460, widthMils: 102 |
| android.print.PrintAttributes.MediaSize | ISO_A2 | differs | ISO_A2 | MediaSize{id: ISO_A2, label: ISO A2, packageName: null, heightMils: 23390, widthMils: 1654 | MediaSize{id: ISO_A2, label: null, packageName: android, heightMils: 23390, widthMils: 165 |
| android.print.PrintAttributes.MediaSize | ISO_A3 | differs | ISO_A3 | MediaSize{id: ISO_A3, label: ISO A3, packageName: null, heightMils: 16540, widthMils: 1169 | MediaSize{id: ISO_A3, label: null, packageName: android, heightMils: 16540, widthMils: 116 |
| android.print.PrintAttributes.MediaSize | ISO_A4 | differs | ISO_A4 | MediaSize{id: ISO_A4, label: ISO A4, packageName: null, heightMils: 11690, widthMils: 8270 | MediaSize{id: ISO_A4, label: null, packageName: android, heightMils: 11690, widthMils: 827 |
| android.print.PrintAttributes.MediaSize | ISO_A5 | differs | ISO_A5 | MediaSize{id: ISO_A5, label: ISO A5, packageName: null, heightMils: 8270, widthMils: 5830, | MediaSize{id: ISO_A5, label: null, packageName: android, heightMils: 8270, widthMils: 5830 |
| android.print.PrintAttributes.MediaSize | ISO_A6 | differs | ISO_A6 | MediaSize{id: ISO_A6, label: ISO A6, packageName: null, heightMils: 5830, widthMils: 4130, | MediaSize{id: ISO_A6, label: null, packageName: android, heightMils: 5830, widthMils: 4130 |
| android.print.PrintAttributes.MediaSize | ISO_A7 | differs | ISO_A7 | MediaSize{id: ISO_A7, label: ISO A7, packageName: null, heightMils: 4130, widthMils: 2910, | MediaSize{id: ISO_A7, label: null, packageName: android, heightMils: 4130, widthMils: 2910 |
| android.print.PrintAttributes.MediaSize | ISO_A8 | differs | ISO_A8 | MediaSize{id: ISO_A8, label: ISO A8, packageName: null, heightMils: 2910, widthMils: 2050, | MediaSize{id: ISO_A8, label: null, packageName: android, heightMils: 2910, widthMils: 2050 |
| android.print.PrintAttributes.MediaSize | ISO_A9 | differs | ISO_A9 | MediaSize{id: ISO_A9, label: ISO A9, packageName: null, heightMils: 2050, widthMils: 1460, | MediaSize{id: ISO_A9, label: null, packageName: android, heightMils: 2050, widthMils: 1460 |
| android.print.PrintAttributes.MediaSize | ISO_B0 | differs | ISO_B0 | MediaSize{id: ISO_B0, label: ISO B0, packageName: null, heightMils: 55670, widthMils: 3937 | MediaSize{id: ISO_B0, label: null, packageName: android, heightMils: 55670, widthMils: 393 |
| android.print.PrintAttributes.MediaSize | ISO_B1 | differs | ISO_B1 | MediaSize{id: ISO_B1, label: ISO B1, packageName: null, heightMils: 39370, widthMils: 2783 | MediaSize{id: ISO_B1, label: null, packageName: android, heightMils: 39370, widthMils: 278 |
| android.print.PrintAttributes.MediaSize | ISO_B10 | differs | ISO_B10 | MediaSize{id: ISO_B10, label: ISO B10, packageName: null, heightMils: 1730, widthMils: 122 | MediaSize{id: ISO_B10, label: null, packageName: android, heightMils: 1730, widthMils: 122 |
| android.print.PrintAttributes.MediaSize | ISO_B2 | differs | ISO_B2 | MediaSize{id: ISO_B2, label: ISO B2, packageName: null, heightMils: 27830, widthMils: 1969 | MediaSize{id: ISO_B2, label: null, packageName: android, heightMils: 27830, widthMils: 196 |
| android.print.PrintAttributes.MediaSize | ISO_B3 | differs | ISO_B3 | MediaSize{id: ISO_B3, label: ISO B3, packageName: null, heightMils: 19690, widthMils: 1390 | MediaSize{id: ISO_B3, label: null, packageName: android, heightMils: 19690, widthMils: 139 |
| android.print.PrintAttributes.MediaSize | ISO_B4 | differs | ISO_B4 | MediaSize{id: ISO_B4, label: ISO B4, packageName: null, heightMils: 13900, widthMils: 9840 | MediaSize{id: ISO_B4, label: null, packageName: android, heightMils: 13900, widthMils: 984 |
| android.print.PrintAttributes.MediaSize | ISO_B5 | differs | ISO_B5 | MediaSize{id: ISO_B5, label: ISO B5, packageName: null, heightMils: 9840, widthMils: 6930, | MediaSize{id: ISO_B5, label: null, packageName: android, heightMils: 9840, widthMils: 6930 |
| android.print.PrintAttributes.MediaSize | ISO_B6 | differs | ISO_B6 | MediaSize{id: ISO_B6, label: ISO B6, packageName: null, heightMils: 6930, widthMils: 4920, | MediaSize{id: ISO_B6, label: null, packageName: android, heightMils: 6930, widthMils: 4920 |
| android.print.PrintAttributes.MediaSize | ISO_B7 | differs | ISO_B7 | MediaSize{id: ISO_B7, label: ISO B7, packageName: null, heightMils: 4920, widthMils: 3460, | MediaSize{id: ISO_B7, label: null, packageName: android, heightMils: 4920, widthMils: 3460 |
| android.print.PrintAttributes.MediaSize | ISO_B8 | differs | ISO_B8 | MediaSize{id: ISO_B8, label: ISO B8, packageName: null, heightMils: 3460, widthMils: 2440, | MediaSize{id: ISO_B8, label: null, packageName: android, heightMils: 3460, widthMils: 2440 |
| android.print.PrintAttributes.MediaSize | ISO_B9 | differs | ISO_B9 | MediaSize{id: ISO_B9, label: ISO B9, packageName: null, heightMils: 2440, widthMils: 1730, | MediaSize{id: ISO_B9, label: null, packageName: android, heightMils: 2440, widthMils: 1730 |
| android.print.PrintAttributes.MediaSize | ISO_C0 | differs | ISO_C0 | MediaSize{id: ISO_C0, label: ISO C0, packageName: null, heightMils: 51060, widthMils: 3610 | MediaSize{id: ISO_C0, label: null, packageName: android, heightMils: 51060, widthMils: 361 |
| android.print.PrintAttributes.MediaSize | ISO_C1 | differs | ISO_C1 | MediaSize{id: ISO_C1, label: ISO C1, packageName: null, heightMils: 36100, widthMils: 2551 | MediaSize{id: ISO_C1, label: null, packageName: android, heightMils: 36100, widthMils: 255 |
| android.print.PrintAttributes.MediaSize | ISO_C10 | differs | ISO_C10 | MediaSize{id: ISO_C10, label: ISO C10, packageName: null, heightMils: 1570, widthMils: 110 | MediaSize{id: ISO_C10, label: null, packageName: android, heightMils: 1570, widthMils: 110 |
| android.print.PrintAttributes.MediaSize | ISO_C2 | differs | ISO_C2 | MediaSize{id: ISO_C2, label: ISO C2, packageName: null, heightMils: 25510, widthMils: 1803 | MediaSize{id: ISO_C2, label: null, packageName: android, heightMils: 25510, widthMils: 180 |
| android.print.PrintAttributes.MediaSize | ISO_C3 | differs | ISO_C3 | MediaSize{id: ISO_C3, label: ISO C3, packageName: null, heightMils: 18030, widthMils: 1276 | MediaSize{id: ISO_C3, label: null, packageName: android, heightMils: 18030, widthMils: 127 |
| android.print.PrintAttributes.MediaSize | ISO_C4 | differs | ISO_C4 | MediaSize{id: ISO_C4, label: ISO C4, packageName: null, heightMils: 12760, widthMils: 9020 | MediaSize{id: ISO_C4, label: null, packageName: android, heightMils: 12760, widthMils: 902 |
| android.print.PrintAttributes.MediaSize | ISO_C5 | differs | ISO_C5 | MediaSize{id: ISO_C5, label: ISO C5, packageName: null, heightMils: 9020, widthMils: 6380, | MediaSize{id: ISO_C5, label: null, packageName: android, heightMils: 9020, widthMils: 6380 |
| android.print.PrintAttributes.MediaSize | ISO_C6 | differs | ISO_C6 | MediaSize{id: ISO_C6, label: ISO C6, packageName: null, heightMils: 6380, widthMils: 4490, | MediaSize{id: ISO_C6, label: null, packageName: android, heightMils: 6380, widthMils: 4490 |
| android.print.PrintAttributes.MediaSize | ISO_C7 | differs | ISO_C7 | MediaSize{id: ISO_C7, label: ISO C7, packageName: null, heightMils: 4490, widthMils: 3190, | MediaSize{id: ISO_C7, label: null, packageName: android, heightMils: 4490, widthMils: 3190 |
| android.print.PrintAttributes.MediaSize | ISO_C8 | differs | ISO_C8 | MediaSize{id: ISO_C8, label: ISO C8, packageName: null, heightMils: 3190, widthMils: 2240, | MediaSize{id: ISO_C8, label: null, packageName: android, heightMils: 3190, widthMils: 2240 |
| android.print.PrintAttributes.MediaSize | ISO_C9 | differs | ISO_C9 | MediaSize{id: ISO_C9, label: ISO C9, packageName: null, heightMils: 2240, widthMils: 1570, | MediaSize{id: ISO_C9, label: null, packageName: android, heightMils: 2240, widthMils: 1570 |
| android.print.PrintAttributes.MediaSize | JIS_B0 | differs | JIS_B0 | MediaSize{id: JIS_B0, label: JIS B0, packageName: null, heightMils: 57323, widthMils: 4055 | MediaSize{id: JIS_B0, label: null, packageName: android, heightMils: 57323, widthMils: 405 |
| android.print.PrintAttributes.MediaSize | JIS_B1 | differs | JIS_B1 | MediaSize{id: JIS_B1, label: JIS B1, packageName: null, heightMils: 40551, widthMils: 2866 | MediaSize{id: JIS_B1, label: null, packageName: android, heightMils: 40551, widthMils: 286 |
| android.print.PrintAttributes.MediaSize | JIS_B10 | differs | JIS_B10 | MediaSize{id: JIS_B10, label: JIS B10, packageName: null, heightMils: 1772, widthMils: 125 | MediaSize{id: JIS_B10, label: null, packageName: android, heightMils: 1772, widthMils: 125 |
| android.print.PrintAttributes.MediaSize | JIS_B2 | differs | JIS_B2 | MediaSize{id: JIS_B2, label: JIS B2, packageName: null, heightMils: 28661, widthMils: 2027 | MediaSize{id: JIS_B2, label: null, packageName: android, heightMils: 28661, widthMils: 202 |
| android.print.PrintAttributes.MediaSize | JIS_B3 | differs | JIS_B3 | MediaSize{id: JIS_B3, label: JIS B3, packageName: null, heightMils: 20276, widthMils: 1433 | MediaSize{id: JIS_B3, label: null, packageName: android, heightMils: 20276, widthMils: 143 |
| android.print.PrintAttributes.MediaSize | JIS_B4 | differs | JIS_B4 | MediaSize{id: JIS_B4, label: JIS B4, packageName: null, heightMils: 14331, widthMils: 1011 | MediaSize{id: JIS_B4, label: null, packageName: android, heightMils: 14331, widthMils: 101 |
| android.print.PrintAttributes.MediaSize | JIS_B5 | differs | JIS_B5 | MediaSize{id: JIS_B5, label: JIS B5, packageName: null, heightMils: 10118, widthMils: 7165 | MediaSize{id: JIS_B5, label: null, packageName: android, heightMils: 10118, widthMils: 716 |
| android.print.PrintAttributes.MediaSize | JIS_B6 | differs | JIS_B6 | MediaSize{id: JIS_B6, label: JIS B6, packageName: null, heightMils: 7165, widthMils: 5049, | MediaSize{id: JIS_B6, label: null, packageName: android, heightMils: 7165, widthMils: 5049 |
| android.print.PrintAttributes.MediaSize | JIS_B7 | differs | JIS_B7 | MediaSize{id: JIS_B7, label: JIS B7, packageName: null, heightMils: 5049, widthMils: 3583, | MediaSize{id: JIS_B7, label: null, packageName: android, heightMils: 5049, widthMils: 3583 |
| android.print.PrintAttributes.MediaSize | JIS_B8 | differs | JIS_B8 | MediaSize{id: JIS_B8, label: JIS B8, packageName: null, heightMils: 3583, widthMils: 2520, | MediaSize{id: JIS_B8, label: null, packageName: android, heightMils: 3583, widthMils: 2520 |
| android.print.PrintAttributes.MediaSize | JIS_B9 | differs | JIS_B9 | MediaSize{id: JIS_B9, label: JIS B9, packageName: null, heightMils: 2520, widthMils: 1772, | MediaSize{id: JIS_B9, label: null, packageName: android, heightMils: 2520, widthMils: 1772 |
| android.print.PrintAttributes.MediaSize | JIS_EXEC | differs | JIS_EXEC | MediaSize{id: JIS_EXEC, label: JIS Exec, packageName: null, heightMils: 12992, widthMils:  | MediaSize{id: JIS_EXEC, label: null, packageName: android, heightMils: 12992, widthMils: 8 |
| android.print.PrintAttributes.MediaSize | JPN_CHOU2 | differs | JPN_CHOU2 | MediaSize{id: JPN_CHOU2, label: Chou2, packageName: null, heightMils: 5748, widthMils: 437 | MediaSize{id: JPN_CHOU2, label: null, packageName: android, heightMils: 5748, widthMils: 4 |
| android.print.PrintAttributes.MediaSize | JPN_CHOU3 | differs | JPN_CHOU3 | MediaSize{id: JPN_CHOU3, label: Chou3, packageName: null, heightMils: 9252, widthMils: 472 | MediaSize{id: JPN_CHOU3, label: null, packageName: android, heightMils: 9252, widthMils: 4 |
| android.print.PrintAttributes.MediaSize | JPN_CHOU4 | differs | JPN_CHOU4 | MediaSize{id: JPN_CHOU4, label: Chou4, packageName: null, heightMils: 8071, widthMils: 354 | MediaSize{id: JPN_CHOU4, label: null, packageName: android, heightMils: 8071, widthMils: 3 |
| android.print.PrintAttributes.MediaSize | JPN_HAGAKI | differs | JPN_HAGAKI | MediaSize{id: JPN_HAGAKI, label: Hagaki, packageName: null, heightMils: 5827, widthMils: 3 | MediaSize{id: JPN_HAGAKI, label: null, packageName: android, heightMils: 5827, widthMils:  |
| android.print.PrintAttributes.MediaSize | JPN_KAHU | differs | JPN_KAHU | MediaSize{id: JPN_KAHU, label: Kahu, packageName: null, heightMils: 12681, widthMils: 9449 | MediaSize{id: JPN_KAHU, label: null, packageName: android, heightMils: 12681, widthMils: 9 |
| android.print.PrintAttributes.MediaSize | JPN_KAKU2 | differs | JPN_KAKU2 | MediaSize{id: JPN_KAKU2, label: Kaku2, packageName: null, heightMils: 13071, widthMils: 94 | MediaSize{id: JPN_KAKU2, label: null, packageName: android, heightMils: 13071, widthMils:  |
| android.print.PrintAttributes.MediaSize | JPN_OUFUKU | differs | JPN_OUFUKU | MediaSize{id: JPN_OUFUKU, label: Oufuku, packageName: null, heightMils: 7874, widthMils: 5 | MediaSize{id: JPN_OUFUKU, label: null, packageName: android, heightMils: 7874, widthMils:  |
| android.print.PrintAttributes.MediaSize | JPN_YOU4 | differs | JPN_YOU4 | MediaSize{id: JPN_YOU4, label: You4, packageName: null, heightMils: 9252, widthMils: 4134, | MediaSize{id: JPN_YOU4, label: null, packageName: android, heightMils: 9252, widthMils: 41 |
| android.print.PrintAttributes.MediaSize | NA_FOOLSCAP | differs | NA_FOOLSCAP | MediaSize{id: NA_FOOLSCAP, label: Foolscap, packageName: null, heightMils: 13000, widthMil | MediaSize{id: NA_FOOLSCAP, label: null, packageName: android, heightMils: 13000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_GOVT_LETTER | differs | NA_GOVT_LETTER | MediaSize{id: NA_GOVT_LETTER, label: Government Letter, packageName: null, heightMils: 105 | MediaSize{id: NA_GOVT_LETTER, label: null, packageName: android, heightMils: 10500, widthM |
| android.print.PrintAttributes.MediaSize | NA_INDEX_3X5 | differs | NA_INDEX_3X5 | MediaSize{id: NA_INDEX_3X5, label: Index Card 3x5, packageName: null, heightMils: 5000, wi | MediaSize{id: NA_INDEX_3X5, label: null, packageName: android, heightMils: 5000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_INDEX_4X6 | differs | NA_INDEX_4X6 | MediaSize{id: NA_INDEX_4X6, label: Index Card 4x6, packageName: null, heightMils: 6000, wi | MediaSize{id: NA_INDEX_4X6, label: null, packageName: android, heightMils: 6000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_INDEX_5X8 | differs | NA_INDEX_5X8 | MediaSize{id: NA_INDEX_5X8, label: Index Card 5x8, packageName: null, heightMils: 8000, wi | MediaSize{id: NA_INDEX_5X8, label: null, packageName: android, heightMils: 8000, widthMils |
| android.print.PrintAttributes.MediaSize | NA_JUNIOR_LEGAL | differs | NA_JUNIOR_LEGAL | MediaSize{id: NA_JUNIOR_LEGAL, label: Junior Legal, packageName: null, heightMils: 5000, w | MediaSize{id: NA_JUNIOR_LEGAL, label: null, packageName: android, heightMils: 5000, widthM |
| android.print.PrintAttributes.MediaSize | NA_LEDGER | differs | NA_LEDGER | MediaSize{id: NA_LEDGER, label: Ledger, packageName: null, heightMils: 11000, widthMils: 1 | MediaSize{id: NA_LEDGER, label: null, packageName: android, heightMils: 11000, widthMils:  |
| android.print.PrintAttributes.MediaSize | NA_LEGAL | differs | NA_LEGAL | MediaSize{id: NA_LEGAL, label: Legal, packageName: null, heightMils: 14000, widthMils: 850 | MediaSize{id: NA_LEGAL, label: null, packageName: android, heightMils: 14000, widthMils: 8 |
| android.print.PrintAttributes.MediaSize | NA_LETTER | differs | NA_LETTER | MediaSize{id: NA_LETTER, label: Letter, packageName: null, heightMils: 11000, widthMils: 8 | MediaSize{id: NA_LETTER, label: null, packageName: android, heightMils: 11000, widthMils:  |
| android.print.PrintAttributes.MediaSize | NA_MONARCH | differs | NA_MONARCH | MediaSize{id: NA_MONARCH, label: Monarch, packageName: null, heightMils: 10500, widthMils: | MediaSize{id: NA_MONARCH, label: null, packageName: android, heightMils: 10500, widthMils: |
| android.print.PrintAttributes.MediaSize | NA_QUARTO | differs | NA_QUARTO | MediaSize{id: NA_QUARTO, label: Quarto, packageName: null, heightMils: 10000, widthMils: 8 | MediaSize{id: NA_QUARTO, label: null, packageName: android, heightMils: 10000, widthMils:  |
| android.print.PrintAttributes.MediaSize | NA_TABLOID | differs | NA_TABLOID | MediaSize{id: NA_TABLOID, label: Tabloid, packageName: null, heightMils: 17000, widthMils: | MediaSize{id: NA_TABLOID, label: null, packageName: android, heightMils: 17000, widthMils: |
| android.print.PrintAttributes.MediaSize | OM_DAI_PA_KAI | differs | OM_DAI_PA_KAI | MediaSize{id: OM_DAI_PA_KAI, label: Dai Pa Kai, packageName: null, heightMils: 15551, widt | MediaSize{id: OM_DAI_PA_KAI, label: null, packageName: android, heightMils: 15551, widthMi |
| android.print.PrintAttributes.MediaSize | OM_JUURO_KU_KAI | differs | OM_JUURO_KU_KAI | MediaSize{id: OM_JUURO_KU_KAI, label: Jurro Ku Kai, packageName: null, heightMils: 10827,  | MediaSize{id: OM_JUURO_KU_KAI, label: null, packageName: android, heightMils: 10827, width |
| android.print.PrintAttributes.MediaSize | OM_PA_KAI | differs | OM_PA_KAI | MediaSize{id: OM_PA_KAI, label: Pa Kai, packageName: null, heightMils: 15315, widthMils: 1 | MediaSize{id: OM_PA_KAI, label: null, packageName: android, heightMils: 15315, widthMils:  |
| android.print.PrintAttributes.MediaSize | PRC_1 | differs | PRC_1 | MediaSize{id: PRC_1, label: PRC 1, packageName: null, heightMils: 6496, widthMils: 4015, l | MediaSize{id: PRC_1, label: null, packageName: android, heightMils: 6496, widthMils: 4015, |
| android.print.PrintAttributes.MediaSize | PRC_10 | differs | PRC_10 | MediaSize{id: PRC_10, label: PRC 10, packageName: null, heightMils: 18032, widthMils: 1275 | MediaSize{id: PRC_10, label: null, packageName: android, heightMils: 18032, widthMils: 127 |
| android.print.PrintAttributes.MediaSize | PRC_16K | differs | PRC_16K | MediaSize{id: PRC_16K, label: PRC 16K, packageName: null, heightMils: 8465, widthMils: 574 | MediaSize{id: PRC_16K, label: null, packageName: android, heightMils: 8465, widthMils: 574 |
| android.print.PrintAttributes.MediaSize | PRC_2 | differs | PRC_2 | MediaSize{id: PRC_2, label: PRC 2, packageName: null, heightMils: 6929, widthMils: 4015, l | MediaSize{id: PRC_2, label: null, packageName: android, heightMils: 6929, widthMils: 4015, |
| android.print.PrintAttributes.MediaSize | PRC_3 | differs | PRC_3 | MediaSize{id: PRC_3, label: PRC 3, packageName: null, heightMils: 6929, widthMils: 4921, l | MediaSize{id: PRC_3, label: null, packageName: android, heightMils: 6929, widthMils: 4921, |
| android.print.PrintAttributes.MediaSize | PRC_4 | differs | PRC_4 | MediaSize{id: PRC_4, label: PRC 4, packageName: null, heightMils: 8189, widthMils: 4330, l | MediaSize{id: PRC_4, label: null, packageName: android, heightMils: 8189, widthMils: 4330, |
| android.print.PrintAttributes.MediaSize | PRC_5 | differs | PRC_5 | MediaSize{id: PRC_5, label: PRC 5, packageName: null, heightMils: 8661, widthMils: 4330, l | MediaSize{id: PRC_5, label: null, packageName: android, heightMils: 8661, widthMils: 4330, |
| android.print.PrintAttributes.MediaSize | PRC_6 | differs | PRC_6 | MediaSize{id: PRC_6, label: PRC 6, packageName: null, heightMils: 12599, widthMils: 4724,  | MediaSize{id: PRC_6, label: null, packageName: android, heightMils: 12599, widthMils: 4724 |
| android.print.PrintAttributes.MediaSize | PRC_7 | differs | PRC_7 | MediaSize{id: PRC_7, label: PRC 7, packageName: null, heightMils: 9055, widthMils: 6299, l | MediaSize{id: PRC_7, label: null, packageName: android, heightMils: 9055, widthMils: 6299, |
| android.print.PrintAttributes.MediaSize | PRC_8 | differs | PRC_8 | MediaSize{id: PRC_8, label: PRC 8, packageName: null, heightMils: 12165, widthMils: 4724,  | MediaSize{id: PRC_8, label: null, packageName: android, heightMils: 12165, widthMils: 4724 |
| android.print.PrintAttributes.MediaSize | PRC_9 | differs | PRC_9 | MediaSize{id: PRC_9, label: PRC 9, packageName: null, heightMils: 12756, widthMils: 9016,  | MediaSize{id: PRC_9, label: null, packageName: android, heightMils: 12756, widthMils: 9016 |
| android.print.PrintAttributes.MediaSize | ROC_16K | differs | ROC_16K | MediaSize{id: ROC_16K, label: ROC 16K, packageName: null, heightMils: 10629, widthMils: 76 | MediaSize{id: ROC_16K, label: null, packageName: android, heightMils: 10629, widthMils: 76 |
| android.print.PrintAttributes.MediaSize | ROC_8K | differs | ROC_8K | MediaSize{id: ROC_8K, label: ROC 8K, packageName: null, heightMils: 15354, widthMils: 1062 | MediaSize{id: ROC_8K, label: null, packageName: android, heightMils: 15354, widthMils: 106 |
| android.print.PrintAttributes.MediaSize | UNKNOWN_LANDSCAPE | differs | UNKNOWN_LANDSCAPE | MediaSize{id: UNKNOWN_LANDSCAPE, label: Unknown landscape, packageName: null, heightMils:  | MediaSize{id: UNKNOWN_LANDSCAPE, label: null, packageName: android, heightMils: 1, widthMi |
| android.print.PrintAttributes.MediaSize | UNKNOWN_PORTRAIT | differs | UNKNOWN_PORTRAIT | MediaSize{id: UNKNOWN_PORTRAIT, label: Unknown portrait, packageName: null, heightMils: 21 | MediaSize{id: UNKNOWN_PORTRAIT, label: null, packageName: android, heightMils: 2147483647, |
| android.security.KeyPairGeneratorSpec | getEndDate | differs | getEndDate()#0 | Sun Sep 13 12:26:40 GMT+00:00 2020 | Sun Sep 13 12:26:40 UTC 2020 |
| android.security.KeyPairGeneratorSpec | getStartDate | differs | getStartDate()#0 | Fri Jul 14 02:40:00 GMT+00:00 2017 | Fri Jul 14 02:40:00 UTC 2017 |
| android.security.KeyPairGeneratorSpec.Builder | setAlias | differs | setAlias(String,)#1 | built "Hello World 42" getKeySize=-1 getKeyType=null getKeystoreAlias="Hello World 42" isE | built "Hello World 42" getKeySize=7 getKeyType=null getKeystoreAlias="Hello World 42" isEn |
| android.security.KeyPairGeneratorSpec.Builder | setEndDate | differs | setEndDate(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.KeyPairGeneratorSpec.Builder | setStartDate | differs | setStartDate(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyGenParameterSpec | getCertificateNotAfter | differs | getCertificateNotAfter()#0 | Wed Jan 01 00:00:00 GMT+00:00 2048 | Wed Jan 01 00:00:00 UTC 2048 |
| android.security.keystore.KeyGenParameterSpec | getCertificateNotBefore | differs | getCertificateNotBefore()#0 | Thu Jan 01 00:00:00 GMT+00:00 1970 | Thu Jan 01 00:00:00 UTC 1970 |
| android.security.keystore.KeyGenParameterSpec.Builder | setCertificateNotAfter | differs | setCertificateNotAfter(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyGenParameterSpec.Builder | setCertificateNotBefore | differs | setCertificateNotBefore(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyGenParameterSpec.Builder | setKeyValidityEnd | differs | setKeyValidityEnd(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 getBlockModes=0:[] getDigests=! getEncryptionPadd | built Fri Jul 14 02:40:00 UTC 2017 getBlockModes=0:[] getDigests=! getEncryptionPaddings=0 |
| android.security.keystore.KeyGenParameterSpec.Builder | setKeyValidityForConsumptionEnd | differs | setKeyValidityForConsumptionEnd(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyGenParameterSpec.Builder | setKeyValidityForOriginationEnd | differs | setKeyValidityForOriginationEnd(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyGenParameterSpec.Builder | setKeyValidityStart | differs | setKeyValidityStart(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyGenParameterSpec.Builder | setUserAuthenticationValidWhileOnBody | differs | setUserAuthenticationValidWhileOnBody(boolean,)#1 | built true get false | built true get true |
| android.security.keystore.KeyProtection.Builder | setKeyValidityEnd | differs | setKeyValidityEnd(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 getBlockModes=0:[] getDigests=! getEncryptionPadd | built Fri Jul 14 02:40:00 UTC 2017 getBlockModes=0:[] getDigests=! getEncryptionPaddings=0 |
| android.security.keystore.KeyProtection.Builder | setKeyValidityForConsumptionEnd | differs | setKeyValidityForConsumptionEnd(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyProtection.Builder | setKeyValidityForOriginationEnd | differs | setKeyValidityForOriginationEnd(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.security.keystore.KeyProtection.Builder | setKeyValidityStart | differs | setKeyValidityStart(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 get Fri Jul 14 02:40:00 GMT+00:00 2017 | built Fri Jul 14 02:40:00 UTC 2017 get Fri Jul 14 02:40:00 UTC 2017 |
| android.telephony.ServiceState | setOperatorName | differs | setOperatorName(String,String,String,)#0 | void 1 home     Unknown CSS not supported 0 0 RoamInd=0 DefRoamInd=0 EmergOnly=false getCd | void {mVoiceRegState=1(OUT_OF_SERVICE), mDataRegState=1(OUT_OF_SERVICE), mChannelNumber=0, |
| android.telephony.ServiceState | setStateOff | differs | setStateOff()#0 | void 3 home null null null  Unknown CSS not supported -1 -1 RoamInd=-1 DefRoamInd=-1 Emerg | void {mVoiceRegState=3(POWER_OFF), mDataRegState=3(POWER_OFF), mChannelNumber=-1, duplexMo |
| android.telephony.ServiceState | setStateOutOfService | differs | setStateOutOfService()#0 | void 1 home null null null  Unknown CSS not supported -1 -1 RoamInd=-1 DefRoamInd=-1 Emerg | void {mVoiceRegState=1(OUT_OF_SERVICE), mDataRegState=1(OUT_OF_SERVICE), mChannelNumber=-1 |
| android.text.BoringLayout | isBoring | differs | isBoring(CharSequence,TextPaint,)#1 | FontMetricsInt: top=-13 ascent=-11 descent=3 bottom=4 leading=0 width=79 | FontMetricsInt: top=-13 ascent=-11 descent=3 bottom=4 leading=0 width=80 |
| android.text.DynamicLayout | getLineCount | differs | getLineCount()#0 | 11 | 10 |
| android.text.DynamicLayout | getLineStart | differs | getLineStart(int,)#1 | 8 | 10 |
| android.text.DynamicLayout.Builder | setBreakStrategy | differs | setBreakStrategy(int,)#0 | built 0 getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1:[-1] getBottom | built 0 getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1:[-1] getBottomP |
| android.text.DynamicLayout.Builder | setDisplayText | differs | setDisplayText(CharSequence,)#1 | built "Hello World 42" getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1 | built "Hello World 42" getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1: |
| android.text.DynamicLayout.Builder | setEllipsize | differs | setEllipsize(TruncateAt,)#0 | built START getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1:[-1] getBo | built START getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1:[-1] getBot |
| android.text.DynamicLayout.Builder | setHyphenationFrequency | differs | setHyphenationFrequency(int,)#0 | built 0 getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1:[-1] getBottom | built 0 getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1:[-1] getBottomP |
| android.text.DynamicLayout.Builder | setIncludePad | differs | setIncludePad(boolean,)#0 | built false getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1:[-1] getBo | built false getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1:[-1] getBot |
| android.text.DynamicLayout.Builder | setJustificationMode | differs | setJustificationMode(int,)#0 | built 0 getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1:[-1] getBottom | built 0 getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1:[-1] getBottomP |
| android.text.DynamicLayout.Builder | setTextDirection | differs | setTextDirection(TextDirectionHeuristic,)#0 | built <TextDirectionHeuristicInternal> getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] g | built <TextDirectionHeuristicInternal> getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] ge |
| android.text.DynamicLayout.Builder | setUseLineSpacingFromFallbacks | differs | setUseLineSpacingFromFallbacks(boolean,)#0 | built false getAlignment=ALIGN_NORMAL getBlockEndLines=1:[10] getBlockIndices=1:[-1] getBo | built false getAlignment=ALIGN_NORMAL getBlockEndLines=1:[9] getBlockIndices=1:[-1] getBot |
| android.text.Layout | getDesiredWidth | differs | getDesiredWidth(CharSequence,TextPaint,)#1 | 79.0 | 80.0 |
| android.text.Layout | getLineMax | differs | getLineMax(int,)#0 | 79.0 | 80.0 |
| android.text.Layout | getLineRight | differs | getLineRight(int,)#0 | 79.0 | 80.0 |
| android.text.Layout | getLineWidth | differs | getLineWidth(int,)#0 | 79.0 | 80.0 |
| android.text.Layout | getPrimaryHorizontal | differs | getPrimaryHorizontal(int,)#1 | 41.0 | 42.0 |
| android.text.Layout | getSecondaryHorizontal | differs | getSecondaryHorizontal(int,)#1 | 41.0 | 42.0 |
| android.text.Selection | moveDown | differs | moveDown(Spannable,Layout,)#0 | false | true |
| android.text.Selection | moveUp | differs | moveUp(Spannable,Layout,)#0 | false | true |
| android.text.StaticLayout.Builder | setMaxLines | differs | setMaxLines(int,)#0 | built 0 getAlignment=ALIGN_NORMAL getBottomPadding=0 getEllipsizedWidth=100 getHeight=0 ge | built 0 getAlignment=ALIGN_NORMAL getBottomPadding=1 getEllipsizedWidth=100 getHeight=17 g |
| android.text.TextPaint | set | differs | set(Paint,)#0 | void <TextPaint> .baselineShift=0 .bgColor=0 .drawableState=null .linkColor=0 .mBidiFlags= | void <TextPaint> .baselineShift=0 .bgColor=0 .drawableState=null .linkColor=0 .mBidiFlags= |
| android.text.format.DateFormat | getBestDateTimePattern | differs | getBestDateTimePattern(Locale,String,)#1 | "HH" | "E, M/d/y ├'week of month': W┤, HH" |
| android.text.format.DateFormat | getDateFormat | differs | getDateFormat(Context,)#0 | !SecurityException | <SimpleDateFormat> |
| android.text.format.DateFormat | getDateFormatOrder | differs | getDateFormatOrder(Context,)#0 | !SecurityException | 3:["M", "d", "y"] |
| android.text.format.DateUtils | formatSameDayTime | differs | formatSameDayTime(long,long,int,int,)#0 | "12:00:00 AM UTC" | "12:00:00 AM Coordinated Universal Time" |
| android.text.format.DateUtils | getRelativeDateTimeString | differs | getRelativeDateTimeString(Context,long,long,long,int,)#0 | !SecurityException | "1/1/1970, 12:00 AM" |
| android.text.format.DateUtils | sameMonthTable | differs | sameMonthTable | 16:[17039465, 17039466, 17039468, 17039464, 17039457, 17039459, 17039461, 17039463, 170394 | null |
| android.text.format.DateUtils | sameYearTable | differs | sameYearTable | 16:[17039454, 17039455, 17039467, 17039469, 17039456, 17039458, 17039460, 17039462, 170394 | null |
| android.text.format.Time | setToNow | differs | setToNow()#0 | void 20261225T125318UTC(5,358,0,0,1798203198) .allDay=false .gmtoff=0 .hour=12 .isDst=0 .m | void 20261225T125010UTC(5,358,0,0,1798203010) .allDay=false .gmtoff=0 .hour=12 .isDst=0 .m |
| android.text.style.TtsSpan | getArgs | differs | getArgs()#0 | PersistableBundle[{}] | PersistableBundle[EMPTY_PARCEL] |
| android.util.EventLog | readEvents | differs | readEvents(int[],Collection,)#1 | void arg0=2:[7, 7] arg1=["b", "a", <Event>, <Event>, <Event>, <Event>, <Event>, <Event>, < | void arg0=2:[7, 7] arg1=["b", "a"] |
| android.util.EventLog | writeEvent | differs | writeEvent(int,Object[],)#0 | 7 | 4 |
| android.util.Log | d | differs | d(String,String,Throwable,)#0 | 283 | 284 |
| android.util.Log | e | differs | e(String,String,Throwable,)#0 | 283 | 284 |
| android.util.Log | getStackTraceString | differs | getStackTraceString(Throwable,)#0 | "java.lang.Throwable  at java.lang.reflect.Constructor.newInstance(Native Method)  at java | "java.lang.Throwable  at java.lang.reflect.Constructor.newInstance0(Native Method)  at jav |
| android.util.Log | i | differs | i(String,String,Throwable,)#0 | 283 | 284 |
| android.util.Log | println | differs | println(int,String,String,)#0 | 3 | -1 |
| android.util.Log | v | differs | v(String,String,Throwable,)#0 | 283 | 284 |
| android.util.Log | w | differs | w(String,String,Throwable,)#0 | 283 | 284 |
| android.util.Log | wtf | differs | wtf(String,String,Throwable,)#0 | 283 | 284 |
| android.util.StatsLog | logBinaryPushStateChanged | differs | logBinaryPushStateChanged(String,long,int,int,long[],)#0 | false | true |
| android.util.StatsLog | logEvent | differs | logEvent(int,)#0 | false | true |
| android.util.StatsLog | logStart | differs | logStart(int,)#0 | false | true |
| android.util.StatsLog | logStop | differs | logStop(int,)#0 | false | true |
| android.util.TimeUtils | getTimeZoneDatabaseVersion | differs | getTimeZoneDatabaseVersion()#0 | "2016j" | "2019b" |
| android.view.InputDevice.MotionRange | getFuzz | differs | getFuzz()#0 | 1.0 | 0.0 |
| android.view.InputDevice.MotionRange | getSource | differs | getSource()#0 | 4098 | 20482 |
| android.view.InputEvent | getDevice | differs | getDevice()#0 | Input Device -1: Virtual   Descriptor: a718a782d34bc767f4689c232d64d527998ea7fd   Generati | Input Device -1: Virtual   Descriptor: a718a782d34bc767f4689c232d64d527998ea7fd   Generati |
| android.view.KeyEvent | changeAction | differs | changeAction(KeyEvent,int,)#0 | KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_A, scanCode=0, metaState=0, flags=0x0, repe | KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_A, scanCode=0, metaState=0, flags=0x0, repe |
| android.view.KeyEvent | changeFlags | differs | changeFlags(KeyEvent,int,)#0 | KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_A, scanCode=0, metaState=0, flags=0x0, repe | KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_A, scanCode=0, metaState=0, flags=0x0, repe |
| android.view.KeyEvent | changeTimeRepeat | differs | changeTimeRepeat(KeyEvent,long,int,)#0 | KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_A, scanCode=0, metaState=0, flags=0x0, repe | KeyEvent { action=ACTION_DOWN, keyCode=KEYCODE_A, scanCode=0, metaState=0, flags=0x0, repe |
| android.view.MotionEvent | obtain | differs | obtain(MotionEvent,)#0 | MotionEvent { action=ACTION_DOWN, id[0]=0, x[0]=10.0, y[0]=20.0, toolType[0]=TOOL_TYPE_UNK | MotionEvent { action=ACTION_DOWN, actionButton=0, id[0]=0, x[0]=10.0, y[0]=20.0, toolType[ |
| android.view.MotionEvent | obtainNoHistory | differs | obtainNoHistory(MotionEvent,)#0 | MotionEvent { action=ACTION_DOWN, id[0]=0, x[0]=10.0, y[0]=20.0, toolType[0]=TOOL_TYPE_UNK | MotionEvent { action=ACTION_DOWN, actionButton=0, id[0]=0, x[0]=10.0, y[0]=20.0, toolType[ |
| android.view.SearchEvent | getInputDevice | differs | getInputDevice()#0 | null | Input Device 7: virtio_input_multi_touch_1   Descriptor: 43db9dd6fa61939c1b516cd9522f0fe93 |
| android.view.View.MeasureSpec | makeMeasureSpec | differs | makeMeasureSpec(int,int,)#1 | 7 | 14 |
| android.view.ViewConfiguration | getScaledScrollBarSize | differs | getScaledScrollBarSize()#0 | 10 | 4 |
| android.view.ViewConfiguration | getScrollBarSize | differs | getScrollBarSize()#0 | 10 | 4 |
| android.view.ViewConfiguration | getTapTimeout | differs | getTapTimeout()#0 | 180 | 100 |
| android.view.WindowInsets.Builder | setDisplayCutout | differs | setDisplayCutout(DisplayCutout,)#0 | built null get null | built DisplayCutout{insets=Rect(0, 0 - 0, 0) boundingRect={Bounds=[Rect(0, 0 - 0, 0), Rect |
| android.view.accessibility.AccessibilityEvent | appendRecord | differs | appendRecord(AccessibilityRecord,)#0 | void EventType: ; EventTime: 0; PackageName: null; MovementGranularity: 0; Action: 0 [ Cla | void EventType: ; EventTime: 0; PackageName: null; MovementGranularity: 0; Action: 0; Cont |
| android.view.accessibility.AccessibilityEvent | initFromParcel | differs | initFromParcel(Parcel,)#0 | void EventType: ; EventTime: 0; PackageName: null; MovementGranularity: 0; Action: 0 [ Cla | void EventType: ; EventTime: 0; PackageName: null; MovementGranularity: 0; Action: 0; Cont |
| android.view.accessibility.AccessibilityEvent | obtain | differs | obtain()#0 |  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemIndex: - |  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemIndex: - |
| android.view.accessibility.AccessibilityNodeInfo | addAction | differs | addAction(AccessibilityAction,)#0 | void android.view.accessibility.AccessibilityNodeInfo@#; boundsInParent: Rect(0, 0 - 0, 0) | void android.view.accessibility.AccessibilityNodeInfo@#; boundsInParent: Rect(0, 0 - 0, 0) |
| android.view.accessibility.AccessibilityNodeInfo | setBoundsInScreen | differs | setBoundsInScreen(Rect,)#0 | void android.view.accessibility.AccessibilityNodeInfo@#; boundsInParent: Rect(0, 0 - 0, 0) | set Rect(1, 2 - 30, 40) before Rect(0, 0 - 0, 0) after Rect(1, 2 - 30, 40) |
| android.view.accessibility.AccessibilityNodeInfo | setTouchDelegateInfo | differs | setTouchDelegateInfo(TouchDelegateInfo,)#0 | set <TouchDelegateInfo> before null after <TouchDelegateInfo> | set null before null after null |
| android.view.accessibility.AccessibilityRecord | obtain | differs | obtain()#0 |  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemIndex: - |  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemIndex: - |
| android.view.accessibility.AccessibilityRecord | recycle | differs | recycle()#0 | void  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemInd | void  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemInd |
| android.view.accessibility.AccessibilityRecord | setSource | differs | setSource(View,)#0 | void  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemInd | void  [ ClassName: null; Text: []; ContentDescription: null; ItemCount: -1; CurrentItemInd |
| android.view.accessibility.AccessibilityWindowInfo | getBoundsInScreen | differs | getBoundsInScreen(Rect,)#0 | void AccessibilityWindowInfo[id=-1, type=-1, layer=-1, bounds=Rect(0, 0 - 0, 0), active=fa | void AccessibilityWindowInfo[title=null, id=-1, type=<UNKNOWN>, layer=-1, bounds=Rect(0, 0 |
| android.view.accessibility.AccessibilityWindowInfo | obtain | differs | obtain()#0 | AccessibilityWindowInfo[id=-1, type=-1, layer=-1, bounds=Rect(0, 0 - 0, 0), active=false,  | AccessibilityWindowInfo[title=null, id=-1, type=<UNKNOWN>, layer=-1, bounds=Rect(0, 0 - 0, |
| android.view.accessibility.AccessibilityWindowInfo | recycle | differs | recycle()#0 | void AccessibilityWindowInfo[id=-1, type=-1, layer=-1, bounds=Rect(0, 0 - 0, 0), active=fa | void AccessibilityWindowInfo[title=null, id=-1, type=<UNKNOWN>, layer=-1, bounds=Rect(0, 0 |
| android.view.inputmethod.EditorInfo | dump | differs | dump(Printer,String,)#0 | void <EditorInfo> .actionLabel=null .contentMimeTypes=null .fieldName=null .hintText=null  | void <EditorInfo> .actionLabel=null .contentMimeTypes=null .fieldName=null .hintText=null  |
| android.view.inputmethod.InputMethodInfo | dump | differs | dump(Printer,String,)#0 | void InputMethodInfo{Hello World 42/Hello World 42, settings: Hello World 42} getComponent | void InputMethodInfo{Hello World 42/Hello World 42, settings: Hello World 42} getComponent |
| android.view.textclassifier.ConversationAction.Builder | setAction | differs | setAction(RemoteAction,)#0 | built null get null | built <RemoteAction> get <RemoteAction> |
| android.view.textclassifier.TextClassification.Builder | addAction | differs | addAction(RemoteAction,)#0 | !IllegalArgumentException | this |
| java.lang.Class | getDeclaredClasses | differs | getDeclaredClasses()#0 | 2:[java.lang.String$1, java.lang.String$CaseInsensitiveComparator] | 1:[java.lang.String$CaseInsensitiveComparator] |
| java.lang.Class | getDeclaredFields | differs | getDeclaredFields()#0 | 8:[private final int java.lang.String.count, private int java.lang.String.hashCode, privat | 5:[private final int java.lang.String.count, private int java.lang.String.hash, public sta |
| java.lang.Class | getDeclaredMethods | differs | getDeclaredMethods()#0 | 77:[void java.lang.String._getChars(int,int,char[],int), public char java.lang.String.char | 81:[public static java.lang.String java.lang.String.copyValueOf(char[]), public static jav |
| java.lang.Class | getMethods | differs | getMethods()#0 | 78:[public char java.lang.String.charAt(int), public java.util.stream.IntStream java.lang. | 78:[public native char java.lang.String.charAt(int), public default java.util.stream.IntSt |
| java.lang.Float | MIN_NORMAL | differs | MIN_NORMAL | 1.1754944E-38 | 1.17549435E-38 |
| java.lang.Package | getPackages | differs | getPackages()#0 | 1:[package Hello World 42, Unknown, version 0.0] | 4:[package android.security.net.config, Unknown, version 0.0, package java.lang, Unknown,  |
| java.lang.String | split | differs | split(String,)#0 | 15:["", "H", "e", "l", "l", "o", " ", "W", "o", "r", "l", "d", " ", "4", "2"] | 14:["H", "e", "l", "l", "o", " ", "W", "o", "r", "l", "d", " ", "4", "2"] |
| java.lang.ThreadLocal | withInitial | differs | withInitial(Supplier,)#0 | <> calls  | <SuppliedThreadLocal> calls  |
| java.lang.Throwable | getStackTrace | differs | getStackTrace()#0 | 6:[java.lang.reflect.Constructor.newInstance(Native Method), java.lang.reflect.Constructor | 6:[java.lang.reflect.Constructor.newInstance0(Native Method), java.lang.reflect.Constructo |
| java.lang.Throwable | setStackTrace | differs | setStackTrace(StackTraceElement[],)#0 | set 0:[] before 6:[java.lang.reflect.Constructor.newInstance(Native Method), java.lang.ref | set 0:[] before 6:[java.lang.reflect.Constructor.newInstance0(Native Method), java.lang.re |
| java.lang.reflect.Proxy | getProxyClass | differs | getProxyClass(ClassLoader,Class[],)#0 | $Proxy22 | $Proxy11 |
| java.nio.ByteBuffer | allocate | differs | allocate(int,)#0 | java.nio.ByteArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapByteBuffer[pos=0 lim=0 cap=0] |
| java.nio.ByteBuffer | asReadOnlyBuffer | differs | asReadOnlyBuffer()#0 | java.nio.ByteArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=7] |
| java.nio.ByteBuffer | duplicate | differs | duplicate()#0 | java.nio.ByteArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=7] |
| java.nio.ByteBuffer | slice | differs | slice()#0 | java.nio.ByteArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=7] |
| java.nio.ByteBuffer | wrap | differs | wrap(byte[],)#0 | java.nio.ByteArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapByteBuffer[pos=0 lim=0 cap=0] |
| java.nio.DoubleBuffer | allocate | differs | allocate(int,)#0 | java.nio.DoubleArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapDoubleBuffer[pos=0 lim=0 cap=0] |
| java.nio.DoubleBuffer | asReadOnlyBuffer | differs | asReadOnlyBuffer()#0 | java.nio.DoubleArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapDoubleBuffer[pos=0 lim=7 cap=7] |
| java.nio.DoubleBuffer | duplicate | differs | duplicate()#0 | java.nio.DoubleArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapDoubleBuffer[pos=0 lim=7 cap=7] |
| java.nio.DoubleBuffer | slice | differs | slice()#0 | java.nio.DoubleArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapDoubleBuffer[pos=0 lim=7 cap=7] |
| java.nio.DoubleBuffer | wrap | differs | wrap(double[],)#0 | java.nio.DoubleArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapDoubleBuffer[pos=0 lim=0 cap=0] |
| java.nio.FloatBuffer | allocate | differs | allocate(int,)#0 | java.nio.FloatArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapFloatBuffer[pos=0 lim=0 cap=0] |
| java.nio.FloatBuffer | asReadOnlyBuffer | differs | asReadOnlyBuffer()#0 | java.nio.FloatArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapFloatBuffer[pos=0 lim=7 cap=7] |
| java.nio.FloatBuffer | duplicate | differs | duplicate()#0 | java.nio.FloatArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapFloatBuffer[pos=0 lim=7 cap=7] |
| java.nio.FloatBuffer | slice | differs | slice()#0 | java.nio.FloatArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapFloatBuffer[pos=0 lim=7 cap=7] |
| java.nio.FloatBuffer | wrap | differs | wrap(float[],)#0 | java.nio.FloatArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapFloatBuffer[pos=0 lim=0 cap=0] |
| java.nio.IntBuffer | allocate | differs | allocate(int,)#0 | java.nio.IntArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapIntBuffer[pos=0 lim=0 cap=0] |
| java.nio.IntBuffer | asReadOnlyBuffer | differs | asReadOnlyBuffer()#0 | java.nio.IntArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapIntBuffer[pos=0 lim=7 cap=7] |
| java.nio.IntBuffer | duplicate | differs | duplicate()#0 | java.nio.IntArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapIntBuffer[pos=0 lim=7 cap=7] |
| java.nio.IntBuffer | slice | differs | slice()#0 | java.nio.IntArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapIntBuffer[pos=0 lim=7 cap=7] |
| java.nio.IntBuffer | wrap | differs | wrap(int[],)#0 | java.nio.IntArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapIntBuffer[pos=0 lim=0 cap=0] |
| java.nio.LongBuffer | allocate | differs | allocate(int,)#0 | java.nio.LongArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapLongBuffer[pos=0 lim=0 cap=0] |
| java.nio.LongBuffer | asReadOnlyBuffer | differs | asReadOnlyBuffer()#0 | java.nio.LongArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapLongBuffer[pos=0 lim=7 cap=7] |
| java.nio.LongBuffer | duplicate | differs | duplicate()#0 | java.nio.LongArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapLongBuffer[pos=0 lim=7 cap=7] |
| java.nio.LongBuffer | slice | differs | slice()#0 | java.nio.LongArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapLongBuffer[pos=0 lim=7 cap=7] |
| java.nio.LongBuffer | wrap | differs | wrap(long[],)#0 | java.nio.LongArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapLongBuffer[pos=0 lim=0 cap=0] |
| java.nio.ShortBuffer | allocate | differs | allocate(int,)#0 | java.nio.ShortArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapShortBuffer[pos=0 lim=0 cap=0] |
| java.nio.ShortBuffer | asReadOnlyBuffer | differs | asReadOnlyBuffer()#0 | java.nio.ShortArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapShortBuffer[pos=0 lim=7 cap=7] |
| java.nio.ShortBuffer | duplicate | differs | duplicate()#0 | java.nio.ShortArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapShortBuffer[pos=0 lim=7 cap=7] |
| java.nio.ShortBuffer | slice | differs | slice()#0 | java.nio.ShortArrayBuffer[pos=0 lim=7 cap=7] | java.nio.HeapShortBuffer[pos=0 lim=7 cap=7] |
| java.nio.ShortBuffer | wrap | differs | wrap(short[],)#0 | java.nio.ShortArrayBuffer[pos=0 lim=0 cap=0] | java.nio.HeapShortBuffer[pos=0 lim=0 cap=0] |
| java.nio.charset.Charset | encode | differs | encode(CharBuffer,)#0 | java.nio.ByteArrayBuffer[pos=0 lim=7 cap=14] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=14] |
| java.nio.charset.CharsetEncoder | encode | differs | encode(CharBuffer,)#0 | java.nio.ByteArrayBuffer[pos=0 lim=7 cap=14] | java.nio.HeapByteBuffer[pos=0 lim=7 cap=14] |
| java.text.BreakIterator | clone | differs | clone()#0 | libcore.icu.NativeBreakIterator@2a |  !!quoted_literals_only; $CR = [\p{Grapheme_Cluster_Break = CR}]; $LF = [\p{Grapheme_Clust |
| java.text.BreakIterator | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[ha_GH, sbp, ksh, nyn, rw_RW, bo_CN, af_ZA, en_TC, luo, fil, es_EA, es_EC, fr_LU, en_T |
| java.text.BreakIterator | getCharacterInstance | differs | getCharacterInstance()#0 | libcore.icu.NativeBreakIterator@2a |  !!quoted_literals_only; $CR = [\p{Grapheme_Cluster_Break = CR}]; $LF = [\p{Grapheme_Clust |
| java.text.BreakIterator | getLineInstance | differs | getLineInstance()#0 | libcore.icu.NativeBreakIterator@2a |  !!chain; !!quoted_literals_only; $AI = [:LineBreak = Ambiguous:]; $AL = [:LineBreak = Alp |
| java.text.BreakIterator | getSentenceInstance | differs | getSentenceInstance()#0 | libcore.icu.NativeBreakIterator@2a |  !!quoted_literals_only; $CR = [\p{Sentence_Break = CR}]; $LF = [\p{Sentence_Break = LF}]; |
| java.text.BreakIterator | getWordInstance | differs | getWordInstance()#0 | libcore.icu.NativeBreakIterator@2a |  !!chain; !!quoted_literals_only; $CR = [\p{Word_Break = CR}]; $LF = [\p{Word_Break = LF}] |
| java.text.BreakIterator | setText | differs | setText(String,)#0 | void libcore.icu.NativeBreakIterator@2a | void  !!quoted_literals_only; $CR = [\p{Grapheme_Cluster_Break = CR}]; $LF = [\p{Grapheme_ |
| java.text.Collator | getAvailableLocales | differs | getAvailableLocales()#0 | 96:[af, ar, as, az, be, bg, bn, bs, bs__#Cyrl, ca, chr, cs, cy, da, de, dz, ee, el, en, en | 114:[af, am, ar, as, az, be, bg, bn, bo, bs, bs__#Cyrl, ca, chr, cs, cy, da, de, de_AT, ds |
| java.text.DateFormat | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, |
| java.text.DateFormat | getTimeZone | differs | getTimeZone()#0 | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, |
| java.text.DateFormat | setNumberFormat | differs | setNumberFormat(NumberFormat,)#0 | set libcore.icu.NativeDecimalFormat["¤#,##0.00",isDecimalSeparatorAlwaysShown=false,groupi | set <DecimalFormat> before <DecimalFormat> after <DecimalFormat> |
| java.text.DateFormat | setTimeZone | differs | setTimeZone(TimeZone,)#0 | set java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYea | set java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYea |
| java.text.DateFormatSymbols | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, |
| java.text.DateFormatSymbols | getZoneStrings | differs | getZoneStrings()#0 | 592:[5:["Africa/Abidjan", "GMT+00:00", "GMT+00:00", "GMT+00:00", "GMT+00:00"], 5:["Africa/ | 592:[5:["Africa/Abidjan", "Greenwich Mean Time", "GMT+00:00", "GMT+00:00", "GMT+00:00"], 5 |
| java.text.DateFormatSymbols | setZoneStrings | differs | setZoneStrings(String[][],)#0 | set 0:[] before 592:[5:["Africa/Abidjan", "GMT+00:00", "GMT+00:00", "GMT+00:00", "GMT+00:0 | set 0:[] before 592:[5:["Africa/Abidjan", "Greenwich Mean Time", "GMT+00:00", "GMT+00:00", |
| java.text.DecimalFormat | applyLocalizedPattern | differs | applyLocalizedPattern(String,)#0 | void libcore.icu.NativeDecimalFormat["#.################################################## | void <DecimalFormat> getGroupingSize=3 getMaximumFractionDigits=340 getMaximumIntegerDigit |
| java.text.DecimalFormat | applyPattern | differs | applyPattern(String,)#0 | void libcore.icu.NativeDecimalFormat["#.################################################## | void <DecimalFormat> getGroupingSize=3 getMaximumFractionDigits=340 getMaximumIntegerDigit |
| java.text.DecimalFormat | setDecimalFormatSymbols | differs | setDecimalFormatSymbols(DecimalFormatSymbols,)#0 | set java.text.DecimalFormatSymbols[currency=XXX,currencySymbol=¤,decimalSeparator=.,digit= | set <DecimalFormatSymbols> before <DecimalFormatSymbols> after <DecimalFormatSymbols> |
| java.text.DecimalFormatSymbols | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, |
| java.text.DecimalFormatSymbols | getCurrency | differs | getCurrency()#0 | XXX | USD |
| java.text.DecimalFormatSymbols | getCurrencySymbol | differs | getCurrencySymbol()#0 | "¤" | "$" |
| java.text.DecimalFormatSymbols | getInternationalCurrencySymbol | differs | getInternationalCurrencySymbol()#0 | "XXX" | "USD" |
| java.text.DecimalFormatSymbols | setCurrency | differs | setCurrency(Currency,)#0 | set USD before XXX after USD | set USD before USD after USD |
| java.text.DecimalFormatSymbols | setCurrencySymbol | differs | setCurrencySymbol(String,)#0 | set "" before "¤" after "" | set "" before "$" after "" |
| java.text.DecimalFormatSymbols | setInternationalCurrencySymbol | differs | setInternationalCurrencySymbol(String,)#0 | set "" before "XXX" after "" | set "" before "USD" after "" |
| java.text.MessageFormat | getLocale | differs | getLocale()#0 | hello world 42 | en_US |
| java.text.MessageFormat | setFormats | differs | setFormats(Format[],)#1 | set 2:[libcore.icu.NativeDecimalFormat["#,##0.###",isDecimalSeparatorAlwaysShown=false,gro | set 2:[<DecimalFormat>, <DecimalFormat>] before 0:[] after 0:[] |
| java.text.MessageFormat | setFormatsByArgumentIndex | differs | setFormatsByArgumentIndex(Format[],)#1 | set 2:[libcore.icu.NativeDecimalFormat["#,##0.###",isDecimalSeparatorAlwaysShown=false,gro | set 2:[<DecimalFormat>, <DecimalFormat>] before 0:[] after 0:[] |
| java.text.MessageFormat | setLocale | differs | setLocale(Locale,)#0 | set hello world 42 before hello world 42 after hello world 42 | set hello world 42 before en_US after hello world 42 |
| java.text.NumberFormat | format | differs | format(double,)#0 | "¤0.00" | "$0.00" |
| java.text.NumberFormat | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, |
| java.text.NumberFormat | getCurrency | differs | getCurrency()#0 | XXX | USD |
| java.text.NumberFormat | setCurrency | differs | setCurrency(Currency,)#0 | set USD before XXX after USD | set USD before USD after USD |
| java.text.SimpleDateFormat | get2DigitYearStart | differs | get2DigitYearStart()#0 | Wed Dec 25 12:55:01 GMT+00:00 1946 | Wed Dec 25 12:50:23 UTC 1946 |
| java.text.SimpleDateFormat | set2DigitYearStart | differs | set2DigitYearStart(Date,)#0 | set Fri Jul 14 02:40:00 GMT+00:00 2017 before Wed Dec 25 12:55:01 GMT+00:00 1946 after Fri | set Fri Jul 14 02:40:00 UTC 2017 before Wed Dec 25 12:50:23 UTC 1946 after Fri Jul 14 02:4 |
| java.text.SimpleDateFormat | setDateFormatSymbols | differs | setDateFormatSymbols(DateFormatSymbols,)#0 | set java.text.DateFormatSymbols[amPmStrings=[AM, PM],eras=[BC, AD],localPatternChars=GyMdk | set <DateFormatSymbols> before <DateFormatSymbols> after <DateFormatSymbols> |
| java.time.ZoneId | getAvailableZoneIds | differs | getAvailableZoneIds()#0 | ["Africa/Abidjan", "Africa/Accra", "Africa/Addis_Ababa", "Africa/Algiers", "Africa/Asmara" | ["ACT", "AET", "AGT", "ART", "AST", "Africa/Abidjan", "Africa/Accra", "Africa/Addis_Ababa" |
| java.time.ZoneId | getDisplayName | differs | getDisplayName(TextStyle,Locale,)#0 | "GMT+00:00" | "UTC" |
| java.time.format.DateTimeFormatter | getLocale | differs | getLocale()#0 | hello world 42 | en_US |
| java.time.format.DateTimeFormatter | withLocale | differs | withLocale(Locale,)#0 | this | Localized(LONG,) |
| java.time.format.DateTimeFormatterBuilder | getLocalizedDateTimePattern | differs | getLocalizedDateTimePattern(FormatStyle,FormatStyle,Chronology,Locale,)#0 | "EEEE, MMMM d, y h:mm:ss a zzzz" | "EEEE, MMMM d, y 'at' h:mm:ss a zzzz" |
| java.time.temporal.TemporalField | getDisplayName | differs | getDisplayName(Locale,)#0 | "DayOfMonth" | "day" |
| java.time.temporal.WeekFields | dayOfWeek | differs | dayOfWeek()#0 | DayOfWeek[WeekFields[SUNDAY,1]] | DayOfWeek[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | getFirstDayOfWeek | differs | getFirstDayOfWeek()#0 | SUNDAY | MONDAY |
| java.time.temporal.WeekFields | of | differs | of(Locale,)#0 | WeekFields[SUNDAY,1] | WeekFields[MONDAY,1] |
| java.time.temporal.WeekFields | weekBasedYear | differs | weekBasedYear()#0 | WeekBasedYear[WeekFields[SUNDAY,1]] | WeekBasedYear[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | weekOfMonth | differs | weekOfMonth()#0 | WeekOfMonth[WeekFields[SUNDAY,1]] | WeekOfMonth[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | weekOfWeekBasedYear | differs | weekOfWeekBasedYear()#0 | WeekOfWeekBasedYear[WeekFields[SUNDAY,1]] | WeekOfWeekBasedYear[WeekFields[MONDAY,1]] |
| java.time.temporal.WeekFields | weekOfYear | differs | weekOfYear()#0 | WeekOfYear[WeekFields[SUNDAY,1]] | WeekOfYear[WeekFields[MONDAY,1]] |
| java.util.Base64.Encoder | encode | differs | encode(ByteBuffer,)#0 | java.nio.ByteArrayBuffer[pos=0 lim=12 cap=12] | java.nio.HeapByteBuffer[pos=0 lim=12 cap=12] |
| java.util.Calendar | add | differs | add(int,int,)#0 | void java.util.GregorianCalendar[time=1500000000000,areFieldsSet=true,lenient=true,zone=UT | void java.util.GregorianCalendar[time=1500000000000,areFieldsSet=true,areAllFieldsSet=true |
| java.util.Calendar | clear | differs | clear()#0 | void java.util.GregorianCalendar[time=?,areFieldsSet=false,lenient=true,zone=UTC,firstDayO | void java.util.GregorianCalendar[time=?,areFieldsSet=false,areAllFieldsSet=false,lenient=t |
| java.util.Calendar | clone | differs | clone()#0 | java.util.GregorianCalendar[time=1500000000000,areFieldsSet=true,lenient=true,zone=UTC,fir | java.util.GregorianCalendar[time=1500000000000,areFieldsSet=true,areAllFieldsSet=true,leni |
| java.util.Calendar | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, |
| java.util.Calendar | getDisplayNames | differs | getDisplayNames(int,int,Locale,)#0 | ["AD"=1, "BC"=0] | ["A"=1, "AD"=1, "Anno Domini"=1, "B"=0, "BC"=0, "Before Christ"=0] |
| java.util.Calendar | getTime | differs | getTime()#0 | Fri Jul 14 02:40:00 GMT+00:00 2017 | Fri Jul 14 02:40:00 UTC 2017 |
| java.util.Calendar | getTimeZone | differs | getTimeZone()#0 | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, |
| java.util.Calendar | roll | differs | roll(int,boolean,)#0 | void java.util.GregorianCalendar[time=-125770656000000,areFieldsSet=true,lenient=true,zone | void java.util.GregorianCalendar[time=?,areFieldsSet=false,areAllFieldsSet=true,lenient=tr |
| java.util.Calendar | set | differs | set(int,int,)#0 | void java.util.GregorianCalendar[time=?,areFieldsSet=false,lenient=true,zone=UTC,firstDayO | void java.util.GregorianCalendar[time=?,areFieldsSet=false,areAllFieldsSet=true,lenient=tr |
| java.util.Calendar | setTime | differs | setTime(Date,)#0 | set Fri Jul 14 02:40:00 GMT+00:00 2017 before Fri Jul 14 02:40:00 GMT+00:00 2017 after Fri | set Fri Jul 14 02:40:00 UTC 2017 before Fri Jul 14 02:40:00 UTC 2017 after Fri Jul 14 02:4 |
| java.util.Calendar | setTimeZone | differs | setTimeZone(TimeZone,)#0 | set java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYea | set java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYea |
| java.util.Calendar | setWeekDate | differs | setWeekDate(int,int,int,)#1 | void java.util.GregorianCalendar[time=-61942828800000,areFieldsSet=true,lenient=true,zone= | void java.util.GregorianCalendar[time=-61942828800000,areFieldsSet=true,areAllFieldsSet=tr |
| java.util.Calendar.Builder | build | differs | build()#0 | java.util.GregorianCalendar[time=0,areFieldsSet=false,lenient=true,zone=UTC,firstDayOfWeek | java.util.GregorianCalendar[time=?,areFieldsSet=false,areAllFieldsSet=false,lenient=true,z |
| java.util.Calendar.Builder | setInstant | differs | setInstant(Date,)#0 | built Fri Jul 14 02:40:00 GMT+00:00 2017 getCalendarType="gregory" getFirstDayOfWeek=1 get | built Fri Jul 14 02:40:00 UTC 2017 getCalendarType="gregory" getFirstDayOfWeek=1 getMinima |
| java.util.Calendar.Builder | setTimeZone | differs | setTimeZone(TimeZone,)#0 | built java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startY | built java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startY |
| java.util.Currency | getAvailableCurrencies | differs | getAvailableCurrencies()#0 | [AED, AFN, ALL, AMD, ANG, AOA, ARS, AUD, AWG, AZN, BAM, BBD, BDT, BGN, BHD, BIF, BMD, BND, | [ADP, AED, AFA, AFN, ALK, ALL, AMD, ANG, AOA, AOK, AON, AOR, ARA, ARL, ARM, ARP, ARS, ATS, |
| java.util.Currency | getDisplayName | differs | getDisplayName()#0 | "USD" | "US Dollar" |
| java.util.Currency | getSymbol | differs | getSymbol()#0 | "US$" | "$" |
| java.util.Date | clone | differs | clone()#0 | Fri Jul 14 02:40:00 GMT+00:00 2017 | Fri Jul 14 02:40:00 UTC 2017 |
| java.util.Date | from | differs | from(Instant,)#0 | Thu Jan 01 00:00:00 GMT+00:00 1970 | Thu Jan 01 00:00:00 UTC 1970 |
| java.util.Formatter | locale | differs | locale()#0 | hello world 42 | en_US |
| java.util.GregorianCalendar | add | differs | add(int,int,)#0 | void java.util.GregorianCalendar[time=1500000000000,areFieldsSet=true,lenient=true,zone=UT | void java.util.GregorianCalendar[time=1500000000000,areFieldsSet=true,areAllFieldsSet=true |
| java.util.GregorianCalendar | from | differs | from(ZonedDateTime,)#0 | java.util.GregorianCalendar[time=1577934240000,areFieldsSet=true,lenient=true,zone=UTC,fir | java.util.GregorianCalendar[time=1577934240000,areFieldsSet=true,areAllFieldsSet=true,leni |
| java.util.GregorianCalendar | getGregorianChange | differs | getGregorianChange()#0 | Fri Oct 15 00:00:00 GMT+00:00 1582 | Fri Oct 15 00:00:00 UTC 1582 |
| java.util.GregorianCalendar | roll | differs | roll(int,boolean,)#0 | void java.util.GregorianCalendar[time=-125770656000000,areFieldsSet=true,lenient=true,zone | void java.util.GregorianCalendar[time=?,areFieldsSet=false,areAllFieldsSet=true,lenient=tr |
| java.util.GregorianCalendar | setGregorianChange | differs | setGregorianChange(Date,)#0 | set Fri Jul 14 02:40:00 GMT+00:00 2017 before Fri Oct 15 00:00:00 GMT+00:00 1582 after Fri | set Fri Jul 14 02:40:00 UTC 2017 before Fri Oct 15 00:00:00 UTC 1582 after Fri Jul 14 02:4 |
| java.util.Iterator | forEachRemaining | differs | forEachRemaining(Consumer,)#0 | void <FullListIterator> hasNext=false hasPrevious=true calls accept("a",) accept("b",) | void <ListItr> hasNext=false hasPrevious=true calls accept("a",) accept("b",) |
| java.util.ListIterator | add | differs | add(Object,)#0 | void <FullListIterator> hasNext=true hasPrevious=true | void <ListItr> hasNext=true hasPrevious=true |
| java.util.Locale | getAvailableLocales | differs | getAvailableLocales()#0 | 645:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, | 734:[af, af_NA, af_ZA, agq, agq_CM, ak, ak_GH, am, am_ET, ar, ar_001, ar_AE, ar_BH, ar_DJ, |
| java.util.Locale | getDefault | differs | getDefault()#0 | hello world 42 | en_US |
| java.util.Locale | getISOLanguages | differs | getISOLanguages()#0 | 560:["aa", "ab", "ace", "ach", "ada", "ady", "ae", "af", "afa", "afh", "agq", "ain", "ak", | 595:["aa", "ab", "ace", "ach", "ada", "ady", "ae", "aeb", "af", "afh", "agq", "ain", "ak", |
| java.util.ServiceLoader | loadInstalled | differs | loadInstalled(Class,)#0 | ServiceLoader for java.lang.String | java.util.ServiceLoader[java.lang.String] |
| java.util.ServiceLoader | reload | differs | reload()#0 | void ServiceLoader for java.lang.String | void java.util.ServiceLoader[java.lang.String] |
| java.util.SimpleTimeZone | setEndRule | differs | setEndRule(int,int,int,)#0 | void java.util.SimpleTimeZone[id=Hello World 42,offset=7,dstSavings=3600000,useDaylight=fa | void java.util.SimpleTimeZone[id=Hello World 42,offset=7,dstSavings=3600000,useDaylight=fa |
| java.util.SimpleTimeZone | setStartRule | differs | setStartRule(int,int,int,)#0 | void java.util.SimpleTimeZone[id=Hello World 42,offset=7,dstSavings=3600000,useDaylight=fa | void java.util.SimpleTimeZone[id=Hello World 42,offset=7,dstSavings=3600000,useDaylight=fa |
| java.util.SimpleTimeZone | setStartYear | differs | setStartYear(int,)#0 | void java.util.SimpleTimeZone[id=Hello World 42,offset=7,dstSavings=3600000,useDaylight=fa | void java.util.SimpleTimeZone[id=Hello World 42,offset=7,dstSavings=3600000,useDaylight=fa |
| java.util.TimeZone | clone | differs | clone()#0 | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, |
| java.util.TimeZone | getDefault | differs | getDefault()#0 | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, | java.util.SimpleTimeZone[id=UTC,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, |
| java.util.TimeZone | getDisplayName | differs | getDisplayName()#0 | "GMT+00:00" | "Coordinated Universal Time" |
| java.util.TimeZone | getTimeZone | differs | getTimeZone(String,)#0 | java.util.SimpleTimeZone[id=GMT,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, | java.util.SimpleTimeZone[id=GMT,offset=0,dstSavings=3600000,useDaylight=false,startYear=0, |
| java.util.concurrent.CompletionStage | thenApplyAsync | differs | thenApplyAsync(Function,)#1 | java.util.concurrent.CompletableFuture@#[Not completed] | java.util.concurrent.CompletableFuture@#[Completed normally] |
| java.util.concurrent.CompletionStage | thenComposeAsync | differs | thenComposeAsync(Function,)#1 | java.util.concurrent.CompletableFuture@#[Not completed] | java.util.concurrent.CompletableFuture@#[Completed exceptionally] |
| java.util.concurrent.Executors | newWorkStealingPool | differs | newWorkStealingPool()#0 | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 2, size = 0, active = 0, runnin | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 4, size = 0, active = 0, runnin |
| java.util.concurrent.ForkJoinPool | commonPool | differs | commonPool()#0 | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 1, size = 0, active = 0, runnin | java.util.concurrent.ForkJoinPool@#[Running, parallelism = 3, size = 1, active = 0, runnin |
| java.util.concurrent.ForkJoinPool | getCommonPoolParallelism | differs | getCommonPoolParallelism()#0 | 1 | 3 |
| java.util.concurrent.ForkJoinPool | getParallelism | differs | getParallelism()#0 | 2 | 4 |
| java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy | rejectedExecution | differs | rejectedExecution(Runnable,ThreadPoolExecutor,)#0 | void <DiscardOldestPolicy> calls run() | void <DiscardOldestPolicy> calls  |
| java.util.concurrent.LinkedBlockingDeque | takeFirst | timeout | takeFirst()#0 | TIMEOUT |  |
| java.util.concurrent.LinkedBlockingDeque | takeLast | timeout | takeLast()#0 | TIMEOUT |  |
| java.util.concurrent.LinkedTransferQueue | transfer | timeout | transfer(Object,)#0 | TIMEOUT |  |
| java.util.concurrent.SynchronousQueue | put | timeout | put(Object,)#0 | TIMEOUT |  |
| android.accessibilityservice.AccessibilityServiceInfo | getId | lenient | getId()#0 | null | !NullPointerException |
| android.app.ActivityManager.RecentTaskInfo | readFromParcel | lenient | readFromParcel(Parcel,)#0 | void <RecentTaskInfo> | !NullPointerException |
| android.app.ActivityManager.RunningTaskInfo | readFromParcel | lenient | readFromParcel(Parcel,)#0 | void <RunningTaskInfo> | !NullPointerException |
| android.app.ActivityOptions | makeSceneTransitionAnimation | lenient | makeSceneTransitionAnimation(Activity,Pair[],)#0 | <ActivityOptions> | !NullPointerException |
| android.app.AlertDialog.Builder | setView | lenient | setView(int,)#0 | !NotFoundException | !NoSuchMethodException |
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
| android.content.ClipDescription | getMimeType | lenient | getMimeType(int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| android.content.ComponentName | createRelative | lenient | createRelative(Context,String,)#0 | ComponentInfo{android/} | !IllegalArgumentException |
| android.content.Intent | parseIntent | lenient | parseIntent(Resources,XmlPullParser,AttributeSet,)#0 | !ClassCastException | !NullPointerException |
| android.content.Intent | toUri | lenient | toUri(int,)#1 | "intent:" | !IllegalArgumentException |
| android.content.SyncRequest.Builder | build | lenient | build()#0 | <SyncRequest> | !IllegalArgumentException |
| android.content.SyncRequest.Builder | setSyncAdapter | lenient | setSyncAdapter(Account,String,)#0 | this | !IllegalArgumentException |
| android.content.pm.ComponentInfo | getBannerResource | lenient | getBannerResource()#0 | 0 | !NullPointerException |
| android.content.pm.ComponentInfo | getLogoResource | lenient | getLogoResource()#0 | 0 | !NullPointerException |
| android.content.pm.PackageInstaller.SessionInfo | getStagedSessionErrorCode | lenient | getStagedSessionErrorCode()#0 | 0 | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | getStagedSessionErrorMessage | lenient | getStagedSessionErrorMessage()#0 | null | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | isStagedSessionApplied | lenient | isStagedSessionApplied()#0 | false | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | isStagedSessionFailed | lenient | isStagedSessionFailed()#0 | false | !IllegalStateException |
| android.content.pm.PackageInstaller.SessionInfo | isStagedSessionReady | lenient | isStagedSessionReady()#0 | false | !IllegalStateException |
| android.content.pm.ResolveInfo | getIconResource | lenient | getIconResource()#0 | 0 | !IllegalStateException |
| android.content.pm.ResolveInfo | loadIcon | lenient | loadIcon(PackageManager,)#0 | !NullPointerException | !IllegalStateException |
| android.content.pm.ResolveInfo | loadLabel | lenient | loadLabel(PackageManager,)#0 | !NullPointerException | !IllegalStateException |
| android.content.pm.ResolveInfo.DisplayNameComparator | compare | lenient | compare(ResolveInfo,ResolveInfo,)#0 | !NullPointerException | !IllegalStateException |
| android.content.res.Configuration | readFromParcel | lenient | readFromParcel(Parcel,)#0 | void {0.0 ?mcc?mnc ?locale ?layoutDir ?swdp ?wdp ?hdp ?density ?lsize ?long ?orien ?uimode | !NullPointerException |
| android.database.sqlite.SQLiteQueryBuilder | update | lenient | update(SQLiteDatabase,ContentValues,String,String[],)#0 | !IllegalStateException | !NullPointerException |
| android.graphics.Bitmap | createBitmap | lenient | createBitmap(Picture,)#0 | <Bitmap> | !IllegalArgumentException |
| android.graphics.BitmapFactory | decodeResourceStream | lenient | decodeResourceStream(Resources,TypedValue,InputStream,Rect,Options,)#0 | null | !NullPointerException |
| android.graphics.Canvas | drawRenderNode | lenient | drawRenderNode(RenderNode,)#0 | void <Canvas> | !IllegalArgumentException |
| android.graphics.Color | getComponent | lenient | getComponent(int,)#1 | !IndexOutOfBoundsException | !ArrayIndexOutOfBoundsException |
| android.graphics.HardwareRenderer | setLightSourceAlpha | lenient | setLightSourceAlpha(float,float,)#1 | void <HardwareRenderer> | !IllegalArgumentException |
| android.graphics.ImageDecoder | decodeBitmap | lenient | decodeBitmap(Source,)#0 | !IllegalArgumentException | !NullPointerException |
| android.graphics.ImageDecoder | decodeDrawable | lenient | decodeDrawable(Source,)#0 | !IllegalArgumentException | !NullPointerException |
| android.graphics.ImageDecoder | setAllocator | lenient | setAllocator(int,)#1 | set 7 before 0 after 7 | !IllegalArgumentException |
| android.graphics.ImageDecoder | setTargetSampleSize | lenient | setTargetSampleSize(int,)#0 | void <ImageDecoder> | !IllegalArgumentException |
| android.graphics.ImageDecoder | setTargetSize | lenient | setTargetSize(int,int,)#0 | void <ImageDecoder> | !IllegalArgumentException |
| android.graphics.ImageDecoder.ImageInfo | getColorSpace | lenient | getColorSpace()#0 | sRGB IEC61966-2.1 (id=0, model=RGB) | !NullPointerException |
| android.graphics.ImageDecoder.ImageInfo | getMimeType | lenient | getMimeType()#0 | "image/png" | !NullPointerException |
| android.graphics.ImageDecoder.ImageInfo | isAnimated | lenient | isAnimated()#0 | false | !NullPointerException |
| android.graphics.Paint | getOffsetForAdvance | lenient | getOffsetForAdvance(char[],int,int,int,int,boolean,float,)#1 | 7 | !IndexOutOfBoundsException |
| android.graphics.Paint | getRunAdvance | lenient | getRunAdvance(char[],int,int,int,int,boolean,int,)#1 | 0.0 | !IndexOutOfBoundsException |
| android.graphics.Paint | setFontVariationSettings | lenient | setFontVariationSettings(String,)#1 | true | !IllegalArgumentException |
| android.graphics.RenderNode | endRecording | lenient | endRecording()#0 | void <RenderNode> | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | draw | lenient | draw(Canvas,)#0 | void <AnimatedImageDrawable> | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | getRepeatCount | lenient | getRepeatCount()#0 | 0 | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | isRunning | lenient | isRunning()#0 | false | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | setAlpha | lenient | setAlpha(int,)#0 | set 0 before 255 after 255 | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | setColorFilter | lenient | setColorFilter(ColorFilter,)#0 | set <ColorFilter> before null after null | !IllegalStateException |
| android.graphics.drawable.AnimatedImageDrawable | setRepeatCount | lenient | setRepeatCount(int,)#0 | set 0 before 0 after 0 | !IllegalStateException |
| android.graphics.drawable.Drawable | applyTheme | lenient | applyTheme(Theme,)#0 | void <ColorDrawable> | !NullPointerException |
| android.graphics.drawable.Drawable | createFromResourceStream | lenient | createFromResourceStream(Resources,TypedValue,InputStream,String,Options,)#0 | null | !NullPointerException |
| android.graphics.drawable.Drawable | inflate | lenient | inflate(Resources,XmlPullParser,AttributeSet,)#0 | !ClassCastException | !NullPointerException |
| android.graphics.drawable.DrawableContainer | setColorFilter | lenient | setColorFilter(ColorFilter,)#0 | set <ColorFilter> before null after <ColorFilter> | !NullPointerException |
| android.graphics.drawable.GradientDrawable | getCornerRadii | lenient | getCornerRadii()#0 | null | !NullPointerException |
| android.graphics.drawable.GradientDrawable | setCornerRadii | lenient | setCornerRadii(float[],)#0 | set 0:[] before null after 0:[] | !NullPointerException |
| android.graphics.drawable.GradientDrawable | setInnerRadiusRatio | lenient | setInnerRadiusRatio(float,)#0 | set 0.0 before 3.0 after 0.0 | !IllegalArgumentException |
| android.graphics.drawable.GradientDrawable | setThicknessRatio | lenient | setThicknessRatio(float,)#0 | set 0.0 before 9.0 after 0.0 | !IllegalArgumentException |
| android.graphics.drawable.LayerDrawable | getDrawable | lenient | getDrawable(int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| android.graphics.drawable.LayerDrawable | getId | lenient | getId(int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| android.graphics.drawable.LayerDrawable | setDrawable | lenient | setDrawable(int,Drawable,)#1 | void <LayerDrawable> | !IndexOutOfBoundsException |
| android.graphics.fonts.Font.Builder | setFontVariationSettings | lenient | setFontVariationSettings(String,)#1 | built "Hello World 42" | !IllegalArgumentException |
| android.graphics.fonts.FontFamily.Builder | addFont | lenient | addFont(Font,)#0 | this | !IllegalArgumentException |
| android.graphics.pdf.PdfDocument.PageInfo.Builder | setContentRect | lenient | setContentRect(Rect,)#0 | !NoSuchMethodException | !IllegalArgumentException |
| android.graphics.text.LineBreaker | computeLineBreaks | lenient | computeLineBreaks(MeasuredText,ParagraphConstraints,int,)#0 | <Result> | !NullPointerException |
| android.graphics.text.MeasuredText.Builder | appendReplacementRun | lenient | appendReplacementRun(Paint,int,float,)#0 | this | !IllegalArgumentException |
| android.graphics.text.MeasuredText.Builder | appendStyleRun | lenient | appendStyleRun(Paint,int,boolean,)#0 | this | !IllegalArgumentException |
| android.graphics.text.MeasuredText.Builder | build | lenient | build()#0 | <MeasuredText> | !IllegalStateException |
| android.media.AudioAttributes.Builder | setAllowedCapturePolicy | lenient | setAllowedCapturePolicy(int,)#0 | built 0 get 0 | !IllegalArgumentException |
| android.media.AudioTrack.Builder | setPerformanceMode | lenient | setPerformanceMode(int,)#1 | built 7 get 0 | !IllegalArgumentException |
| android.net.IpSecTransform.Builder | setAuthenticatedEncryption | lenient | setAuthenticatedEncryption(IpSecAlgorithm,)#0 | !NoSuchMethodException | !NullPointerException |
| android.net.IpSecTransform.Builder | setAuthentication | lenient | setAuthentication(IpSecAlgorithm,)#0 | !NoSuchMethodException | !NullPointerException |
| android.net.IpSecTransform.Builder | setEncryption | lenient | setEncryption(IpSecAlgorithm,)#0 | !NoSuchMethodException | !NullPointerException |
| android.net.IpSecTransform.Builder | setIpv4Encapsulation | lenient | setIpv4Encapsulation(UdpEncapsulationSocket,int,)#0 | this | !NullPointerException |
| android.net.NetworkRequest.Builder | setNetworkSpecifier | lenient | setNetworkSpecifier(String,)#1 | built "Hello World 42" | !IllegalStateException |
| android.net.VpnService.Builder | allowFamily | lenient | allowFamily(int,)#0 | this | !IllegalArgumentException |
| android.net.nsd.NsdServiceInfo | setAttribute | lenient | setAttribute(String,String,)#0 | void name: null, type: null, host: null, port: 0, txtRecord:  | !IllegalArgumentException |
| android.net.wifi.WifiNetworkSpecifier.Builder | build | lenient | build()#0 | null | !IllegalStateException |
| android.net.wifi.WifiNetworkSuggestion.Builder | build | lenient | build()#0 | <WifiNetworkSuggestion> | !IllegalStateException |
| android.net.wifi.p2p.WifiP2pConfig.Builder | build | lenient | build()#0 |   address: 02:00:00:00:00:00  wps:  setup: 0  BSSID: null  pin: null   groupOwnerIntent: - | !IllegalStateException |
| android.net.wifi.p2p.WifiP2pConfig.Builder | setGroupOperatingBand | lenient | setGroupOperatingBand(int,)#1 | built 7 | !IllegalArgumentException |
| android.net.wifi.p2p.WifiP2pConfig.Builder | setNetworkName | lenient | setNetworkName(String,)#0 | built "" | !IllegalArgumentException |
| android.net.wifi.p2p.WifiP2pConfig.Builder | setPassphrase | lenient | setPassphrase(String,)#0 | built "" | !IllegalArgumentException |
| android.print.PrinterCapabilitiesInfo.Builder | build | lenient | build()#0 | <PrinterCapabilitiesInfo> | !IllegalStateException |
| android.print.PrinterCapabilitiesInfo.Builder | setColorModes | lenient | setColorModes(int,int,)#0 | this | !IllegalArgumentException |
| android.print.PrinterCapabilitiesInfo.Builder | setDuplexModes | lenient | setDuplexModes(int,int,)#0 | this | !IllegalArgumentException |
| android.renderscript.Element.Builder | add | lenient | add(Element,String,)#0 | this | !NullPointerException |
| android.renderscript.Element.Builder | create | lenient | create()#0 | <Element> | !NullPointerException |
| android.renderscript.Sampler.Builder | create | lenient | create()#0 | <Sampler> | !NullPointerException |
| android.security.ConfirmationPrompt.Builder | build | lenient | build()#0 | <ConfirmationPrompt> | !IllegalArgumentException |
| android.security.keystore.KeyGenParameterSpec.Builder | setAlgorithmParameterSpec | lenient | setAlgorithmParameterSpec(AlgorithmParameterSpec,)#0 | built null get null | !NullPointerException |
| android.security.keystore.KeyGenParameterSpec.Builder | setCertificateSubject | lenient | setCertificateSubject(X500Principal,)#0 | built null get CN=fake | !NullPointerException |
| android.text.Layout | getLineDirections | lenient | getLineDirections(int,)#1 | null | !ArrayIndexOutOfBoundsException |
| android.text.PrecomputedText | getParagraphEnd | lenient | getParagraphEnd(int,)#1 | !ArrayIndexOutOfBoundsException | !IllegalArgumentException |
| android.text.PrecomputedText | getParagraphStart | lenient | getParagraphStart(int,)#1 | !ArrayIndexOutOfBoundsException | !IllegalArgumentException |
| android.text.StaticLayout | getLineDirections | lenient | getLineDirections(int,)#1 | null | !ArrayIndexOutOfBoundsException |
| android.text.TextUtils | listEllipsize | lenient | listEllipsize(Context,List,String,TextPaint,float,int,)#1 | null | !NotFoundException |
| android.text.TextUtils | makeSafeForPresentation | lenient | makeSafeForPresentation(String,int,float,int,)#1 | "" | !IllegalArgumentException |
| android.text.style.SuggestionSpan | getLocaleObject | lenient | getLocaleObject()#0 | null | !NullPointerException |
| android.util.LongSparseArray | keyAt | lenient | keyAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.LongSparseArray | removeAt | lenient | removeAt(int,)#0 | void {} | !ArrayIndexOutOfBoundsException |
| android.util.LongSparseArray | setValueAt | lenient | setValueAt(int,Object,)#0 | void {} | !ArrayIndexOutOfBoundsException |
| android.util.LongSparseArray | valueAt | lenient | valueAt(int,)#0 | null | !ArrayIndexOutOfBoundsException |
| android.util.SparseArray | keyAt | lenient | keyAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.SparseArray | removeAt | lenient | removeAt(int,)#0 | void {} | !ArrayIndexOutOfBoundsException |
| android.util.SparseArray | setValueAt | lenient | setValueAt(int,Object,)#0 | void {} | !ArrayIndexOutOfBoundsException |
| android.util.SparseArray | valueAt | lenient | valueAt(int,)#0 | null | !ArrayIndexOutOfBoundsException |
| android.util.SparseBooleanArray | keyAt | lenient | keyAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.SparseBooleanArray | setValueAt | lenient | setValueAt(int,boolean,)#0 | void {} | !ArrayIndexOutOfBoundsException |
| android.util.SparseBooleanArray | valueAt | lenient | valueAt(int,)#0 | false | !ArrayIndexOutOfBoundsException |
| android.util.SparseIntArray | keyAt | lenient | keyAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.SparseIntArray | setValueAt | lenient | setValueAt(int,int,)#0 | void {} | !ArrayIndexOutOfBoundsException |
| android.util.SparseIntArray | valueAt | lenient | valueAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.SparseLongArray | keyAt | lenient | keyAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.util.SparseLongArray | valueAt | lenient | valueAt(int,)#0 | 0 | !ArrayIndexOutOfBoundsException |
| android.view.SurfaceControl.Builder | build | lenient | build()#0 | null | !IllegalArgumentException |
| android.view.ViewConfiguration | getScaledMinimumScalingSpan | lenient | getScaledMinimumScalingSpan()#0 | 0 | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | getWindow | lenient | getWindow()#0 | null | !IllegalStateException |
| android.view.accessibility.AccessibilityNodeInfo | refreshWithExtraData | lenient | refreshWithExtraData(String,Bundle,)#0 | false | !IllegalStateException |
| android.view.contentcapture.DataRemovalRequest.Builder | build | lenient | build()#0 | <DataRemovalRequest> | !IllegalStateException |
| android.view.inputmethod.InputMethodInfo | getSubtypeAt | lenient | getSubtypeAt(int,)#0 | !IndexOutOfBoundsException | !ArrayIndexOutOfBoundsException |
| android.view.textservice.SpellCheckerInfo | loadIcon | lenient | loadIcon(PackageManager,)#0 | !NullPointerException | !IllegalStateException |
| android.widget.Magnifier.Builder | setInitialZoom | lenient | setInitialZoom(float,)#0 | built 0.0 | !IllegalArgumentException |
| android.widget.Magnifier.Builder | setSize | lenient | setSize(int,int,)#0 | this | !IllegalArgumentException |
| java.lang.Character | codePointAt | lenient | codePointAt(char[],int,)#0 | !IndexOutOfBoundsException | !ArrayIndexOutOfBoundsException |
| java.lang.Character | codePointBefore | lenient | codePointBefore(char[],int,)#0 | !IndexOutOfBoundsException | !ArrayIndexOutOfBoundsException |
| java.lang.Character | codePointCount | lenient | codePointCount(char[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.lang.Character | offsetByCodePoints | lenient | offsetByCodePoints(char[],int,int,int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.lang.Package | isSealed | lenient | isSealed(URL,)#0 | false | !NullPointerException |
| java.lang.StringBuffer | codePointCount | lenient | codePointCount(int,int,)#1 | !StringIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.lang.StringBuilder | codePointCount | lenient | codePointCount(int,int,)#1 | !StringIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.CharBuffer | get | lenient | get(char[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.CharBuffer | put | lenient | put(char[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.CharBuffer | wrap | lenient | wrap(char[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.DoubleBuffer | get | lenient | get(double[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.DoubleBuffer | put | lenient | put(double[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.FloatBuffer | get | lenient | get(float[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.FloatBuffer | put | lenient | put(float[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.IntBuffer | get | lenient | get(int[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.IntBuffer | put | lenient | put(int[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.LongBuffer | get | lenient | get(long[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.LongBuffer | put | lenient | put(long[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.ShortBuffer | get | lenient | get(short[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.nio.ShortBuffer | put | lenient | put(short[],int,int,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.text.AttributedString | addAttributes | lenient | addAttributes(Map,int,int,)#1 | !ClassCastException | !IllegalArgumentException |
| java.text.Bidi | getRunLevel | lenient | getRunLevel(int,)#1 | 0 | !IllegalArgumentException |
| java.text.Bidi | getRunLimit | lenient | getRunLimit(int,)#1 | 14 | !IllegalArgumentException |
| java.text.Bidi | getRunStart | lenient | getRunStart(int,)#1 | 0 | !IllegalArgumentException |
| java.text.Bidi | reorderVisually | lenient | reorderVisually(byte[],int,Object[],int,int,)#0 | void | !IllegalArgumentException |
| java.text.ChoiceFormat | format | lenient | format(double,)#0 | "" | !ArrayIndexOutOfBoundsException |
| java.text.DecimalFormat | setMultiplier | lenient | setMultiplier(int,)#0 | set 0 before 1 after 1 | !IllegalArgumentException |
| java.util.Arrays | copyOfRange | lenient | copyOfRange(Object[],int,int,Class,)#1 | !ArrayIndexOutOfBoundsException | !NullPointerException |
| java.util.Locale | getUnicodeLocaleType | lenient | getUnicodeLocaleType(String,)#0 | null | !IllegalArgumentException |
| java.util.Locale.Builder | setLanguageTag | lenient | setLanguageTag(String,)#0 | built "" | !IllformedLocaleException |
| java.util.Locale.LanguageRange | parse | lenient | parse(String,)#0 | [] | !IllegalArgumentException |
| java.util.Properties | loadFromXML | lenient | loadFromXML(InputStream,)#0 | void [] | !NullPointerException |
| java.util.Scanner | hasNextBigInteger | lenient | hasNextBigInteger(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | hasNextByte | lenient | hasNextByte(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | hasNextInt | lenient | hasNextInt(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | hasNextLong | lenient | hasNextLong(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | hasNextShort | lenient | hasNextShort(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | nextBigInteger | lenient | nextBigInteger(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | nextByte | lenient | nextByte(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | nextInt | lenient | nextInt(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | nextLong | lenient | nextLong(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Scanner | nextShort | lenient | nextShort(int,)#0 | !IllegalArgumentException | !StringIndexOutOfBoundsException |
| java.util.Vector | lastIndexOf | lenient | lastIndexOf(Object,int,)#0 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.util.concurrent.CopyOnWriteArrayList | add | lenient | add(int,Object,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.util.concurrent.CopyOnWriteArrayList | addAll | lenient | addAll(int,Collection,)#1 | !ArrayIndexOutOfBoundsException | !IndexOutOfBoundsException |
| java.util.concurrent.CopyOnWriteArrayList | lastIndexOf | lenient | lastIndexOf(Object,int,)#0 | -1 | !ArrayIndexOutOfBoundsException |
| java.util.jar.Pack200 | newPacker | lenient | newPacker()#0 | !Error | !NullPointerException |
| java.util.jar.Pack200 | newUnpacker | lenient | newUnpacker()#0 | !Error | !NullPointerException |
| java.util.zip.Deflater | deflate | lenient | deflate(byte[],int,int,int,)#1 | !IllegalArgumentException | !ArrayIndexOutOfBoundsException |
| android.app.ActivityManager.TaskDescription | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.app.Notification.BubbleMetadata | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.app.Notification.Builder | createContentView | tostring | createContentView()#0 | <RemoteViews> | <BuilderRemoteViews> |
| android.app.NotificationManager.Policy | CREATOR | tostring | CREATOR | <JbrCreator> | <> |
| android.app.slice.Slice.Builder | build | tostring | build()#0 | <Slice> |  |
| android.content.IntentFilter | actionsIterator | tostring | actionsIterator()#0 | <ArrayListIterator> | <Itr> |
| android.drm.DrmSupportInfo | getFileSuffixIterator | tostring | getFileSuffixIterator()#0 | <ArrayListIterator> | <Itr> |
| android.drm.DrmSupportInfo | getMimeTypeIterator | tostring | getMimeTypeIterator()#0 | <ArrayListIterator> | <Itr> |
| android.graphics.ColorSpace.Rgb | getEotf | tostring | getEotf()#0 | <> | <lambda> |
| android.graphics.ColorSpace.Rgb | getOetf | tostring | getOetf()#0 | <> | <lambda> |
| android.graphics.ImageDecoder | createSource | tostring | createSource(ContentResolver,Uri,)#0 | <UriSource> | <ContentResolverSource> |
| android.graphics.Picture | beginRecording | tostring | beginRecording(int,int,)#0 | <RecordingCanvas> | <PictureCanvas> |
| android.graphics.drawable.Icon | loadDrawable | tostring | loadDrawable(Context,)#0 | <BitmapDrawable> | <AdaptiveIconDrawable> |
| android.graphics.fonts.Font.Builder | build | tostring | build()#0 | <Font> | Font {path=/system/fonts/AndroidClock.ttf, style=FontStyle { weight=400, slant=0}, ttcInde |
| android.graphics.fonts.FontFamily | getFont | tostring | getFont(int,)#0 | <Font> | Font {path=/system/fonts/AndroidClock.ttf, style=FontStyle { weight=400, slant=0}, ttcInde |
| android.media.AudioFormat.Builder | build | tostring | build()#0 | <AudioFormat> | AudioFormat: props=0 enc=0 chan=0x0 chan_index=0x0 rate=0 |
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
| android.media.VolumeShaper.Configuration | CUBIC_RAMP | tostring | CUBIC_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.media.VolumeShaper.Configuration | LINEAR_RAMP | tostring | LINEAR_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.media.VolumeShaper.Configuration | SCURVE_RAMP | tostring | SCURVE_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.media.VolumeShaper.Configuration | SINE_RAMP | tostring | SINE_RAMP | <Configuration> | VolumeShaper.Configuration{mType = 1, mId = -1, mOptionFlags = 0x2, mDurationMs = 1000.0,  |
| android.print.PrintAttributes.Builder | build | tostring | build()#0 | <PrintAttributes> | PrintAttributes{mediaSize: null, orientation: null, resolution: null, minMargins: null, co |
| android.print.PrintJobInfo.Builder | build | tostring | build()#0 | <PrintJobInfo> | PrintJobInfo{label: null, id: null, state: STATE_UNKNOWN, printer: null, tag: null, creati |
| android.service.notification.ZenPolicy.Builder | build | tostring | build()#0 | <ZenPolicy> | ZenPolicy{priorityCategories=[], visualEffects=[], priorityCalls=unset, priorityMessages=u |
| android.text.PrecomputedText | getParams | tostring | getParams()#0 | <Params> | {textSize=12.0, textScaleX=1.0, textSkewX=0.0, letterSpacing=0.0, textLocale=[en_US], type |
| android.text.PrecomputedText.Params.Builder | build | tostring | build()#0 | <Params> | {textSize=12.0, textScaleX=1.0, textSkewX=0.0, letterSpacing=0.0, textLocale=[en_US], type |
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
| java.lang.Iterable | iterator | tostring | iterator()#0 | <ArrayListIterator> | <Itr> |
| java.lang.Iterable | spliterator | tostring | spliterator()#0 | <IteratorSpliterator> | <ArrayListSpliterator> |
| java.text.AttributedString | getIterator | tostring | getIterator()#0 | <AttributedIterator> | <AttributedStringIterator> |
| java.text.DateFormat | getNumberFormat | tostring | getNumberFormat()#0 | libcore.icu.NativeDecimalFormat["#0.###",isDecimalSeparatorAlwaysShown=false,groupingSize= | <DecimalFormat> |
| java.text.DateFormatSymbols | clone | tostring | clone()#0 | java.text.DateFormatSymbols[amPmStrings=[AM, PM],eras=[BC, AD],localPatternChars=GyMdkHmsS | <DateFormatSymbols> |
| java.text.DateFormatSymbols | getInstance | tostring | getInstance()#0 | java.text.DateFormatSymbols[amPmStrings=[AM, PM],eras=[BC, AD],localPatternChars=GyMdkHmsS | <DateFormatSymbols> |
| java.text.DecimalFormat | getDecimalFormatSymbols | tostring | getDecimalFormatSymbols()#0 | java.text.DecimalFormatSymbols[currency=XXX,currencySymbol=¤,decimalSeparator=.,digit=#,ex | <DecimalFormatSymbols> |
| java.text.DecimalFormatSymbols | clone | tostring | clone()#0 | java.text.DecimalFormatSymbols[currency=XXX,currencySymbol=¤,decimalSeparator=.,digit=#,ex | <DecimalFormatSymbols> |
| java.text.DecimalFormatSymbols | getInstance | tostring | getInstance()#0 | java.text.DecimalFormatSymbols[currency=XXX,currencySymbol=¤,decimalSeparator=.,digit=#,ex | <DecimalFormatSymbols> |
| java.text.Format | clone | tostring | clone()#0 | libcore.icu.NativeDecimalFormat["#,##0.###",isDecimalSeparatorAlwaysShown=false,groupingSi | <DecimalFormat> |
| java.text.NumberFormat | getCurrencyInstance | tostring | getCurrencyInstance()#0 | libcore.icu.NativeDecimalFormat["¤#,##0.00",isDecimalSeparatorAlwaysShown=false,groupingSi | <DecimalFormat> |
| java.text.NumberFormat | getInstance | tostring | getInstance()#0 | libcore.icu.NativeDecimalFormat["#,##0.###",isDecimalSeparatorAlwaysShown=false,groupingSi | <DecimalFormat> |
| java.text.NumberFormat | getIntegerInstance | tostring | getIntegerInstance()#0 | libcore.icu.NativeDecimalFormat["#,##0",isDecimalSeparatorAlwaysShown=false,groupingSize=3 | <DecimalFormat> |
| java.text.NumberFormat | getNumberInstance | tostring | getNumberInstance()#0 | libcore.icu.NativeDecimalFormat["#,##0.###",isDecimalSeparatorAlwaysShown=false,groupingSi | <DecimalFormat> |
| java.text.NumberFormat | getPercentInstance | tostring | getPercentInstance()#0 | libcore.icu.NativeDecimalFormat["#,##0%",isDecimalSeparatorAlwaysShown=false,groupingSize= | <DecimalFormat> |
| java.text.SimpleDateFormat | getDateFormatSymbols | tostring | getDateFormatSymbols()#0 | java.text.DateFormatSymbols[amPmStrings=[AM, PM],eras=[BC, AD],localPatternChars=GyMdkHmsS | <DateFormatSymbols> |
| java.util.AbstractList | iterator | tostring | iterator()#0 | <ArrayListIterator> | <Itr> |
| java.util.AbstractList | listIterator | tostring | listIterator()#0 | <FullListIterator> | <ListItr> |
| java.util.Collection | iterator | tostring | iterator()#0 | <ArrayListIterator> | <Itr> |
| java.util.Collection | spliterator | tostring | spliterator()#0 | <IteratorSpliterator> | <ArrayListSpliterator> |
| java.util.Collections | emptyEnumeration | tostring | emptyEnumeration()#0 | <> | <EmptyEnumeration> |
| java.util.Collections | emptyIterator | tostring | emptyIterator()#0 | <> | <EmptyIterator> |
| java.util.Collections | emptyListIterator | tostring | emptyListIterator()#0 | <FullListIterator> | <EmptyListIterator> |
| java.util.Dictionary | elements | tostring | elements()#0 | <ValueEnumeration> | <Enumerator> |
| java.util.Dictionary | keys | tostring | keys()#0 | <KeyEnumeration> | <Enumerator> |
| java.util.Hashtable | elements | tostring | elements()#0 | <ValueEnumeration> | <EmptyEnumeration> |
| java.util.Hashtable | keys | tostring | keys()#0 | <KeyEnumeration> | <EmptyEnumeration> |
| java.util.LinkedList | descendingIterator | tostring | descendingIterator()#0 | <ReverseLinkIterator> | <DescendingIterator> |
| java.util.List | listIterator | tostring | listIterator()#0 | <FullListIterator> | <ListItr> |
| java.util.NavigableSet | descendingIterator | tostring | descendingIterator()#0 | <> | <DescendingSubMapKeyIterator> |
| java.util.PriorityQueue | iterator | tostring | iterator()#0 | <PriorityIterator> | <Itr> |
| java.util.PriorityQueue | spliterator | tostring | spliterator()#0 | <ArraySpliterator> | <PriorityQueueSpliterator> |
| java.util.Properties | propertyNames | tostring | propertyNames()#0 | <KeyEnumeration> | <EmptyEnumeration> |
| java.util.PropertyResourceBundle | getKeys | tostring | getKeys()#0 | <KeyEnumeration> | <ResourceBundleEnumeration> |
| java.util.Random | doubles | tostring | doubles(long,)#0 | <> | <Head> |
| java.util.Random | ints | tostring | ints(long,)#0 | <> | <Head> |
| java.util.Random | longs | tostring | longs(long,)#0 | <> | <Head> |
| java.util.ResourceBundle | getKeys | tostring | getKeys()#0 | <> | <ResourceBundleEnumeration> |
| java.util.ServiceLoader | iterator | tostring | iterator()#0 | <ServiceIterator> | <> |
| java.util.TreeSet | descendingIterator | tostring | descendingIterator()#0 | <> | <DescendingSubMapKeyIterator> |
| java.util.TreeSet | iterator | tostring | iterator()#0 | <> | <KeyIterator> |
| java.util.concurrent.CopyOnWriteArrayList | iterator | tostring | iterator()#0 | <CowIterator> | <COWIterator> |
| java.util.concurrent.CopyOnWriteArrayList | listIterator | tostring | listIterator()#0 | <CowIterator> | <COWIterator> |
| java.util.concurrent.CopyOnWriteArraySet | iterator | tostring | iterator()#0 | <CowIterator> | <COWIterator> |
| java.util.regex.Pattern | asPredicate | tostring | asPredicate()#0 | <> | <lambda> |
| java.util.zip.ZipFile | entries | tostring | entries()#0 | <> | <ZipEntryIterator> |
| org.json.JSONObject | keys | tostring | keys()#0 | <KeyIterator> | <LinkedKeyIterator> |
