# guest side: kernel devices + static and dynamic hello world
uname -rm; nproc; getconf PAGESIZE
ls -l /dev/binder /dev/ashmem /dev/log_main | awk '{print $NF}'
hello_static; echo "static rc=$?"
hello; echo "dynamic rc=$?"
grep -m1 Features /proc/cpuinfo
