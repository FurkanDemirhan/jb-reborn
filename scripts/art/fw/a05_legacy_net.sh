#!/bin/sh
# A05 (ART framework port): build jbr-legacy-net.jar = the 4.2.2 JSSE/HTTP/cert stack (org.apache.harmony.xnet.*, org.apache.harmony.security.provider.cert.*,
# libcore.net.http.*, libcore.net.RawSocket, java.net.{ExtendedResponseCache,ResponseSource}, libcore.util.MutableInt, ... whatever else the closure needs) compiled against
# the 5.1 core. Sources are copied from the 4.2.2 libcore (aosp-art/libcore/luni) and patched mechanically (libcore.io.* -> android.system.*, Charsets -> StandardCharsets).
# Run: docker run --rm -v $PWD:/w -w /w jbr-builder /w/scripts/art/fw/a05_legacy_net.sh
set -e
S=/w/aosp-art/libcore/luni/src/main.4.2.2/java; O=/tmp/legacynet; rm -rf $O; mkdir -p $O/src $O/classes
cd $S
for d in org/apache/harmony/xnet org/apache/harmony/security/provider/cert libcore/net/http libcore/net/RawSocket.java java/net/ExtendedResponseCache.java java/net/ResponseSource.java libcore/io/DiskLruCache.java libcore/util/MutableBoolean.java libcore/util/MutableByte.java libcore/util/MutableChar.java libcore/util/MutableDouble.java libcore/util/MutableFloat.java libcore/util/MutableInt.java libcore/util/MutableLong.java libcore/util/MutableShort.java; do mkdir -p $O/src/$(dirname $d); cp -R $d $O/src/$(dirname $d)/; done
cd $O/src
find . -name '*.java' | xargs sed -i -E 's/\blibcore\.io\.(OsConstants|ErrnoException|StructStatFs|StructStat|StructTimeval|StructPollfd|StructUtsname|StructLinger|StructGroupReq|StructPasswd|StructAddrinfo|StructFlock)\b/android.system.\1/g; s/import java\.nio\.charset\.Charsets;/import java.nio.charset.StandardCharsets;/; s/([^A-Za-z.])Charsets\.(UTF_8|US_ASCII|ISO_8859_1|UTF_16)/\1StandardCharsets.\2/g'
sed -i 's/^public class OpenSSLSocketImpl\b/&/' org/apache/harmony/xnet/provider/jsse/NativeCrypto.java
# the natives live in libjbrnet.so (built by scripts/art/run-legacynet-build.sh)
sed -i '0,/^public final class NativeCrypto {/s//public final class NativeCrypto {\n    static { System.loadLibrary("jbrnet"); }/' org/apache/harmony/xnet/provider/jsse/NativeCrypto.java
sed -i '0,/^public class RawSocket implements Closeable {/s//public class RawSocket implements Closeable {\n    static { System.loadLibrary("jbrnet"); }/' libcore/net/RawSocket.java
sed -i 's/valueOfBasicConstrains/valueOfBasicConstraints/' org/apache/harmony/security/provider/cert/X509CertImpl.java
sed -i 's/^package libcore.io;/package libcore.io;\nimport android.system.ErrnoException;\nimport android.system.OsConstants;/' libcore/io/DiskLruCache.java
sed -i 's/IoBridge.closeSocket(fd)/IoBridge.closeAndSignalBlockedThreads(fd)/' libcore/net/RawSocket.java
find org/apache/harmony/xnet org/apache/harmony/security/provider/cert libcore/net/http libcore/net/RawSocket.java java/net/ExtendedResponseCache.java java/net/ResponseSource.java libcore/io/DiskLruCache.java libcore/util/MutableBoolean.java libcore/util/MutableByte.java libcore/util/MutableChar.java libcore/util/MutableDouble.java libcore/util/MutableFloat.java libcore/util/MutableInt.java libcore/util/MutableLong.java libcore/util/MutableShort.java -name '*.java' > $O/list.txt
wc -l $O/list.txt
CP=/w/artifacts/art/in/core-libart-classes.jar:/w/artifacts/scratch/cp/bouncycastle.jar
javac -J-Xmx2g -nowarn -source 1.7 -target 1.7 -encoding UTF-8 -Xmaxerrs 3000 -bootclasspath $CP -sourcepath $O/src:$S -d $O/classes @$O/list.txt > /w/artifacts/logs/legacy-net-javac.log 2>&1 || true
grep -c "error:" /w/artifacts/logs/legacy-net-javac.log || true
# only keep classes that the 5.1 core does not already define
cd $O/classes && find . -name '*.class' | wc -l
# drop every class the 5.1 core already defines (HttpDate, ...), they must not be duplicated on the boot class path
unzip -Z1 /w/artifacts/art/in/core-libart-classes.jar | grep '\.class$' | sort > $O/core.txt
(cd $O/classes && find . -name '*.class' | sed 's#^\./##' | sort > $O/mine.txt && comm -12 $O/mine.txt $O/core.txt | xargs -r rm -f)
# jar of classes + dex jar for the boot image
jar cf /w/artifacts/art/in/jbr-legacy-net-classes.jar -C $O/classes .
/out/host/linux-x86/bin/dx -JXmx2g --dex --core-library --output=/w/artifacts/art/in/jbr-legacy-net.jar $O/classes 2>&1 | tail -3
ls -la /w/artifacts/art/in/jbr-legacy-net*.jar
# export the exact sources behind the jar so the ART tree can build module jbr-legacy-net with the normal make rules (A06)
D=/w/aosp-art/libcore/jbr-legacy-net/src/main/java; rm -rf $D; mkdir -p $D
cd $O/classes && find . -name '*.class' | sed 's#^\./##; s#\$.*#.java#; s#\.class$#.java#' | sort -u | while read f; do
  if [ -f $O/src/$f ]; then s=$O/src/$f; else s=$S/$f; fi
  mkdir -p $D/$(dirname $f); cp $s $D/$f
done
find $D -name '*.java' | wc -l
# annotation the 5.1 API stubs (java.lang.Class) mention; its class is not in the 5.1 core jar
mkdir -p $D/sun/reflect
cat > $D/sun/reflect/CallerSensitive.java <<'EOA'
package sun.reflect;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
public @interface CallerSensitive {}
EOA
