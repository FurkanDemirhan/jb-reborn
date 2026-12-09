import sys,time,re
sys.path.insert(0,'/Volumes/Android-Source/artifacts/scratch/jv2')
from run_guest import private_qemu
p,send=private_qemu('/Volumes/Android-Source/artifacts/scratch/jv3')
print(send('id; mkdir -p /data/local/tmp/t/dalvik-cache; cat /mnt/corpus/T.jar > /data/local/tmp/t/T.jar; ls -la /data/local/tmp/t',4))
print(send('ls /mnt/corpus; mount | grep corpus',3))
o=send('ANDROID_DATA=/data/local/tmp/t dalvikvm -cp /data/local/tmp/t/T.jar T 2>&1',40)
print(o)
p.kill()
