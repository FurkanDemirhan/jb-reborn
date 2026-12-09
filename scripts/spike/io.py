import os, sys, time
d = sys.argv[1]; n = int(sys.argv[2])
if not os.path.isdir(d): os.makedirs(d)
t = time.time()
for i in range(n):
    f = os.open("%s/f%d" % (d, i), os.O_CREAT | os.O_WRONLY, 0o644); os.write(f, b"x" * 512); os.close(f)
c = time.time() - t; t = time.time()
for i in range(n): os.stat("%s/f%d" % (d, i))
s = time.time() - t; t = time.time()
for i in range(n): os.unlink("%s/f%d" % (d, i))
u = time.time() - t
print("%-28s create %.2fs  stat %.2fs  unlink %.2fs  (n=%d)" % (d, c, s, u, n))
