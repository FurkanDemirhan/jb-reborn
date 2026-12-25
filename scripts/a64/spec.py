# spec.json (jni.py) -> spec.tsv (A64.java)
import json,sys
s=json.load(open(sys.argv[1]))
with open(sys.argv[2],'w') as w:
    for e in s['entries']:
        w.write('M\t%s:%s\t%s\t%s\t%s\t%s\n'%(e['file'],e['table'],e['name'],e['sig'],','.join(map(str,e['pos'])),e['hint'] or ''))
    for f in s['fields']:
        if f['handle']: w.write('F\t%s\t%s\t%s\n'%(f['file'],f['field'],f['clazz'] or ''))
