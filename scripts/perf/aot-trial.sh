#!/bin/bash
# one bisect trial: compile ChatGPT with a method include/exclude list (paths relative to the repo root, seen as /w/... in docker), push the oat, start the app, report OK/CRASH
# usage: aot-trial.sh INCLUDE_FILE|- EXCLUDE_FILE|-  [FILTER=balanced]
R=$(cd "$(dirname "$0")/../.." && pwd); cd $R
[ "$1" != "-" ] && export JBR_COMPILE_INCLUDE=/w/$1; [ "$2" != "-" ] && export JBR_COMPILE_EXCLUDE=/w/$2
F=${3:-balanced}; DEV=/data/app/com.openai.chatgpt-2.apk; O=data@app@com.openai.chatgpt-2.apk@classes.dex
scripts/art/aot-app.sh artifacts/scratch/chatgpt-dl/com.openai.chatgpt-1.apk $DEV $F artifacts/aot/trial > /tmp/aot-trial.log 2>&1 || { echo "compile failed"; exit 2; }
adb shell "am force-stop com.openai.chatgpt; true" >/dev/null 2>&1
adb push artifacts/aot/trial/$O /data/local/tmp/trial.oat >/dev/null 2>&1
adb shell "cp /data/local/tmp/trial.oat /data/dalvik-cache/arm/$O; logcat -c; am start -n com.openai.chatgpt/.MainActivity" >/dev/null 2>&1
sleep 25
if adb logcat -d | grep -q "FATAL EXCEPTION"; then echo CRASH; else echo OK; fi
