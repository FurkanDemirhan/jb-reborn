# spec.json (jni.py) -> spec.tsv (A64.java)
import json,sys
# asset cookies are small indices cast to void* in C++, not handles; openNonAsset(int cookie, ...) is public API
COOKIES={('addAssetPath','R'),('openNonAssetNative','0'),('openNonAssetFdNative','0'),('openXmlAssetNative','0'),('getCookieName','0')}
s=json.load(open(sys.argv[1]))
with open(sys.argv[2],'w') as w:
    for e in s['entries']:
        pos=[p for p in map(str,e['pos']) if not (e['file'].endswith('android_util_AssetManager.cpp') and (e['name'],p) in COOKIES)]
        w.write('M\t%s:%s\t%s\t%s\t%s\t%s\n'%(e['file'],e['table'],e['name'],e['sig'],','.join(pos),e['hint'] or ''))
    for f in s['fields']:
        if f['handle'] and f['field']!='assetCookie': w.write('F\t%s\t%s\t%s\n'%(f['file'],f['field'],f['clazz'] or ''))
