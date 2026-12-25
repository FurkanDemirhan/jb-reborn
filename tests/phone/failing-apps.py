import json,subprocess,os,re,time
R='/Volumes/Android-Source/'
L=json.load(open(R+'corpus/run-art139.json')); L=L if isinstance(L,list) else (L.get('apps') or L.get('results') or L)
if isinstance(L,dict): L=list(L.values())
S=[l.split()[0] for l in subprocess.run(['adb','devices'],capture_output=True,text=True).stdout.split('\n')[1:] if l.strip().endswith('device') and not l.startswith('emulator')][0]
def sh(c,t=60):
    try: return subprocess.run(['adb','-s',S,'shell',c],capture_output=True,text=True,timeout=t,errors='replace').stdout
    except subprocess.TimeoutExpired: return 'TIMEOUT'
out=[]
have=sh('pm list packages')
for r in L:
    if not (r.get('fatal') or r.get('install')!='OK'): continue
    p=r['pkg']
    if 'package:'+p+'\r' in have or 'package:'+p+'\n' in have: print('already there, skipped',p); continue
    apk=R+'corpus/apks/'+r['apk']
    try: i=subprocess.run(['adb','-s',S,'install',apk],capture_output=True,text=True,timeout=240).stdout
    except subprocess.TimeoutExpired: i='TIMEOUT'
    if 'Success' not in i: print('INSTALL',p,re.sub(r'\s+',' ',i)[-90:],flush=True); continue
    sh('input keyevent 82; logcat -c; monkey -p %s -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 14'%p)
    f=sh('dumpsys window | busybox grep -m1 mCurrentFocus'); log=sh("logcat -d -v brief | grep -v TEL_AT")
    fatal=re.search(r'FATAL EXCEPTION[^\n]*\n[^\n]*\n[^\n]*?: ([^\n]*)',log); sig='signal 11' in log or 'signal 6' in log
    cause=re.findall(r'Caused by: ([^\n]*)',log)
    st='CRASH' if fatal else 'NATIVE' if sig else 'ok' if p in f else 'other window'
    det=''
    if fatal: det=fatal.group(1)[:130]+' || '+(cause[-1][:170] if cause else '')
    elif sig: det=' / '.join(re.findall(r'#0[0-3]\s+pc \w+\s+([^\n]*)',log)[:4])[:260]
    print(st,p,'|',det,flush=True)
    sh('am force-stop %s; pm uninstall %s; input keyevent 3'%(p,p))
