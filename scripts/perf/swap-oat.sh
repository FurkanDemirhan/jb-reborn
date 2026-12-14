#!/bin/bash
# swap-oat.sh LOCAL_OAT|device:/path  -> install it as ChatGPT's oat (phone)
O=data@app@com.openai.chatgpt-2.apk@classes.dex
adb shell "am force-stop com.openai.chatgpt" >/dev/null 2>&1
case "$1" in device:*) adb shell "cp ${1#device:} /data/dalvik-cache/arm/$O";; *) adb push "$1" /data/local/tmp/swap.oat >/dev/null 2>&1; adb shell "cp /data/local/tmp/swap.oat /data/dalvik-cache/arm/$O";; esac
