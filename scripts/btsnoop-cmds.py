#!/usr/bin/env python3
"""btsnoop-cmds.py FILE: list the HCI commands (opcode, parameters) of a btsnoop log, to diff two Bluetooth starts."""
import struct, sys
d = open(sys.argv[1], 'rb').read()
assert d[:8] == b'btsnoop\0', 'not a btsnoop file'
i = 16
while i + 24 <= len(d):
    n, flags = struct.unpack('>4xII', d[i:i + 12])
    p = d[i + 24:i + 24 + n]
    i += 24 + n
    if p[:1] == b'\x01':  # H4 command packet
        print('%04x %s' % (p[1] | p[2] << 8, p[4:].hex()))
