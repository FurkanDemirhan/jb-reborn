import os,sys,time,subprocess,re,threading
R='/Volumes/Android-Source'; A=R+'/artifacts/qemu_arm'; K=R+'/kernel/out'; D=R+'/artifacts/scratch/jv2'
def private_qemu(extra_drive_dir=None):
    cmd=['qemu-system-arm','-M','vexpress-a9','-m','1024','-smp','2','-kernel',K+'/zImage','-dtb',K+'/vexpress-v2p-ca9.dtb','-initrd',A+'/ramdisk.img']
    if extra_drive_dir: cmd+=['-drive','file=fat:ro:%s,format=raw,if=none,id=corp,readonly=on'%extra_drive_dir,'-device','virtio-blk-device,drive=corp']
    cmd+=['-drive','file=%s/userdata.raw.img,if=none,id=data,format=raw,snapshot=on,file.locking=off'%A,'-device','virtio-blk-device,drive=data',
     '-drive','file=%s/system.raw.img,if=none,id=sys,format=raw,snapshot=on,file.locking=off'%A,'-device','virtio-blk-device,drive=sys',
     '-netdev','user,id=n0','-device','virtio-net-device,netdev=n0','-nographic','-vnc','none',
     '-append','console=ttyAMA0 androidboot.hardware=jbrqemu androidboot.console=ttyAMA0 panic=-1']
    p=subprocess.Popen(cmd,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT); buf=[b'']
    def pump():
        for ch in iter(lambda:p.stdout.read1(4096),b''): buf[0]+=ch
    threading.Thread(target=pump,daemon=True).start()
    def send(c,t=4):
        m=len(buf[0]); p.stdin.write((c+'\r').encode()); p.stdin.flush(); time.sleep(t); return buf[0][m:].decode('utf8','replace').replace('\r','')
    end=time.time()+500
    while time.time()<end:
        if re.search(r'(?m)^1\s*$',send('getprop sys.boot_completed',4)): break
    time.sleep(20)
    return p,send
