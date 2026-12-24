#!/usr/bin/env python3
"""Host side alone, no QEMU: (1) the gate checker passes a clean start-up and fails on LE commands / a changed order;
(2) a Bumble central drives virtual_bt.py over TCP the way Bluedroid does (public own address, direct and white list connect)."""
import asyncio, sys

from bumble import hci
from bumble.core import PhysicalTransport, UUID
from bumble.device import Device, Peer
from bumble.transport import open_transport

import virtual_bt as vb

results = []


def check(name, ok, detail=""):
    results.append(ok)
    print("%s %s%s" % ("PASS" if ok else "FAIL", name, "" if ok else ": " + str(detail)), flush=True)


def gate(opcodes):
    checker = vb.Checker("nole", out=lambda s: None)
    for op in opcodes:
        checker.command(int(op, 16), bytes(8))
    checker.summary()
    return checker.failed


def test_checker():
    base = vb.PHONE_BASELINE
    check("checker: the phone baseline passes", gate(base) == [], gate(base))
    check("checker: an LE scan command fails", "no LE command without LE support" in gate(base + ["200c"]))
    swapped = base[:6] + [base[7], base[6]] + base[8:]
    check("checker: a changed order fails", gate(swapped) == ["start-up command order equals the baseline"], gate(swapped))
    i = base.index("0c26")    # stack and libbt-hci are two threads
    raced = base[:i] + [base[i + 1], base[i]] + base[i + 2:]
    check("checker: the two senders may interleave differently", gate(raced) == [], gate(raced))
    check("checker: an added command fails", len(gate(base[:8] + ["0c6d"] + base[8:])) == 2)
    check("baseline file formats", vb.parse_baseline("0c03 1005") == vb.parse_baseline("0c03 \n1005 00aa\n") == ["0c03", "1005"])


# parameter lengths of the baseline commands (Core spec; fcXX as in bt_vendor_mrvl.c)
LENGTHS = {"0c33": 7, "0c56": 1, "0c01": 8, "0c45": 1, "0c47": 1, "0c43": 1, "0c24": 3, "0c18": 2, "0c13": 248, "fc1d": 1,
           "0c52": 241, "fc28": 3, "0c26": 2, "fc07": 1, "0c3a": 4, "0c1e": 4, "0c1a": 1}


async def test_gate_transport(port):
    """replay the baseline over TCP against the no-LE controller: every command must be answered, or the guest would hang"""
    checker = vb.Checker("nole", out=lambda s: None)
    stop, ready = asyncio.Event(), asyncio.Event()
    server = asyncio.create_task(vb.serve("nole", port, checker, stop=stop, ready=ready))
    await asyncio.wait_for(ready.wait(), 10)
    reader, writer = await asyncio.open_connection("127.0.0.1", port)
    unanswered = []
    for op in vb.PHONE_BASELINE + ["200c"]:
        params = bytearray(LENGTHS.get(op, 2 if op == "200c" else 0))
        if op == "0c3a":
            params = bytearray(b"\x01\x33\x8b\x9e")
        opcode = int(op, 16).to_bytes(2, "little")
        writer.write(b"\x01" + opcode + bytes([len(params)]) + params)
        try:
            head = await asyncio.wait_for(reader.readexactly(3), 3)
            body = await asyncio.wait_for(reader.readexactly(head[2]), 3)
            if head[1] != 0x0E or body[1:3] != opcode:
                unanswered.append(op)
            last_status = body[3]
        except asyncio.TimeoutError:
            unanswered.append(op)
    writer.write(bytes.fromhex("0101040533 8b9e0a00".replace(" ", "")))    # Inquiry: Command Status, then Inquiry Complete
    status = await asyncio.wait_for(reader.readexactly(7), 3)
    complete = await asyncio.wait_for(reader.readexactly(4), 5)
    check("no-LE controller runs a classic inquiry to its end", (status[1], complete[1]) == (0x0F, 0x01), (status, complete))
    writer.close()
    stop.set()
    await server
    check("no-LE controller answers all baseline commands", not unanswered, unanswered)
    check("no-LE controller rejects an LE command", last_status == 0x01, last_status)
    checker.summary()
    check("no-LE run: only the extra LE scan command is reported",
          checker.failed == ["no LE command without LE support", "start-up command order equals the baseline"], checker.failed)


async def exercise(peer, what):
    """discover + the read/write/notify set the guest app does"""
    await peer.discover_services()
    for service in peer.services:
        await service.discover_characteristics()

    def char(uuid):
        return peer.get_characteristics_by_uuid(uuid)[0]

    read = await char(UUID.from_16_bits(0xFFF1)).read_value()
    read128 = await char(UUID(vb.UUID128_CHAR)).read_value()
    check(what + ": read 16-bit and 128-bit service values", (read, read128) == (b"jbr-read", b"jbr-128"), (read, read128))
    w = char(UUID.from_16_bits(0xFFF2))
    await w.write_value(b"jbr-write", with_response=True)
    first = await w.read_value()
    await w.write_value(b"jbr-cmd", with_response=False)
    await asyncio.sleep(0.5)
    second = await w.read_value()
    check(what + ": write with and without response", (first, second) == (b"jbr-write", b"jbr-cmd"), (first, second))
    got = []
    await char(UUID.from_16_bits(0xFFF3)).subscribe(got.append)
    await asyncio.sleep(2.5)
    check(what + ": three notifications", got == [b"n0", b"n1", b"n2"], got)


async def test_central(port):
    checker = vb.Checker("le", out=lambda s: None if s.startswith("HCI ") else print("  server " + s, flush=True))
    stop, ready = asyncio.Event(), asyncio.Event()
    server = asyncio.create_task(vb.serve("le", port, checker, stop=stop, ready=ready))
    await asyncio.wait_for(ready.wait(), 10)
    async with await open_transport("tcp-client:127.0.0.1:%d" % port) as transport:
        central = Device.with_hci("central", hci.Address("F0:00:00:00:00:01"), transport.source, transport.sink)
        await central.power_on()
        seen = asyncio.get_running_loop().create_future()
        central.on("advertisement", lambda a: seen.done() or seen.set_result(a))
        await central.start_scanning(legacy=True, own_address_type=hci.OwnAddressType.PUBLIC)
        adv = await asyncio.wait_for(seen, 10)
        await central.stop_scanning(legacy=True)
        check("central: the report is a legacy one (all a 4.0 controller sends)", adv.is_legacy, adv)
        data = bytes(adv.data)
        check("central: scan finds name and service", vb.PEER_NAME.encode() in data and b"\x03\x03\xf0\xff" in data, data)

        connection = await central.connect(adv.address, own_address_type=hci.OwnAddressType.PUBLIC, timeout=10)
        await exercise(Peer(connection), "central, direct connect")
        await connection.disconnect()
        await asyncio.sleep(1)

        # background connect as Bluedroid does it: white list + Create Connection with filter policy 1
        central.connect_own_address_type = hci.OwnAddressType.PUBLIC    # Bumble wants it for a raw Create Connection
        connected = asyncio.get_running_loop().create_future()
        central.on("connection", lambda c: connected.done() or connected.set_result(c))
        await central.send_sync_command(hci.HCI_LE_Add_Device_To_Filter_Accept_List_Command(
            address_type=adv.address.address_type, address=adv.address))
        def create(policy, address):
            return hci.HCI_LE_Create_Connection_Command(
                le_scan_interval=96, le_scan_window=48, initiator_filter_policy=policy, peer_address_type=0,
                peer_address=hci.Address(address), own_address_type=hci.OwnAddressType.PUBLIC,
                connection_interval_min=24, connection_interval_max=40, max_latency=0, supervision_timeout=42,
                min_ce_length=0, max_ce_length=0)

        await central.send_async_command(create(1, "00:00:00:00:00:00"))
        connection = await asyncio.wait_for(connected, 10)
        check("central: white list connect", connection.transport == PhysicalTransport.LE)
        await exercise(Peer(connection), "central, white list connect")
        await connection.disconnect()
        await asyncio.sleep(1)

        # cancel of a pending attempt must end with a Connection Complete (error 0x02)
        cancelled = asyncio.get_running_loop().create_future()
        central.host.on("connection_failure", lambda *a: cancelled.done() or cancelled.set_result(a))
        await central.send_async_command(create(0, "C0:00:00:00:00:99"))
        await central.send_sync_command(hci.HCI_LE_Create_Connection_Cancel_Command())
        try:
            await asyncio.wait_for(cancelled, 5)
            check("central: cancel reports the connection as failed", True)
        except asyncio.TimeoutError:
            check("central: cancel reports the connection as failed", False, "no event")
    stop.set()
    await server
    # a Bumble central sends neither 0c6d nor reads the white list size; everything else must have been seen
    missing = [n for n in vb.Checker.LE_CHECKS if n not in checker.passed]
    expected_missing = ["LE host support written (0c6d)", "white list size read (200f)"]
    check("server checks seen with a Bumble central", set(missing) <= set(expected_missing) and not checker.failed,
          (missing, checker.failed))


async def main():
    test_checker()
    await asyncio.wait_for(test_gate_transport(9546), 60)
    await asyncio.wait_for(test_central(9545), 90)
    print("SELFTEST pass=%d fail=%d" % (results.count(True), results.count(False)))
    return 0 if all(results) else 1


sys.exit(asyncio.run(main()))
