"""Open every activity of com.android.settings once on the phone (root adb) and report crashes. Only opens, never presses anything."""
import subprocess,re
S=[l.split()[0] for l in subprocess.run(['adb','devices'],capture_output=True,text=True).stdout.split('\n')[1:] if l.strip().endswith('device') and not l.startswith('emulator')][0]
def sh(c,t=60):
    try: return subprocess.run(['adb','-s',S,'shell',c],capture_output=True,text=True,timeout=t,errors='replace').stdout
    except subprocess.TimeoutExpired: return ''
m=open('/Volumes/Android-Source/aosp-art/packages/apps/Settings/AndroidManifest.xml').read()
m=re.sub(r'<!--.*?-->','',m,flags=re.S)
acts=list(dict.fromkeys(re.findall(r'<activity(?:-alias)?\b[^>]*?android:name="([^"]+)"',m,re.S)))
skip=re.compile(r'CryptKeeper|MasterClear|FallbackHome|AirplaneMode|RadioInfo|TetherProvision|Reboot|Shortcut')   # these act by themselves
import sys
START=int(sys.argv[1]) if len(sys.argv)>1 else 0
bad=0;n=0
sh('input keyevent 82')
for a in acts:
    if skip.search(a): continue
    n+=1; full='com.android.settings/'+(a if a.startswith('.') or '.' in a else '.'+a)
    if n<=START: continue
    o=sh("logcat -c; am start -n '%s' >/dev/null 2>&1; sleep 2; logcat -d -v brief | grep -A12 'FATAL EXC' | grep -E 'Process|Exception|Error|Caused' | busybox head -n 4"%full,20)
    if o.strip(): bad+=1; print(a,'|',re.sub(r'E/AndroidRuntime\(\s*\d+\): ','',o.strip()).replace('\n',' || ')[:330],flush=True)
    for k in range(4):   # close "has stopped": the first key only leaves touch mode
        if 'Application Error' not in sh('dumpsys window | busybox grep -m1 mCurrentFocus',15): break
        sh('input keyevent 20; input keyevent 23; sleep 1',15)
    if n%25==0: print('at',n,a,flush=True)
print('opened',n,'crashed',bad); sh('input keyevent 3')
