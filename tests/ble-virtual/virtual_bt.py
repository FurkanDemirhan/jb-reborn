#!/usr/bin/env python3
"""Virtual Bluetooth controller for the QEMU guest (HCI H4 over TCP), with a virtual GATT peripheral. Needs: pip install -r requirements.txt

usage: virtual_bt.py [--mode le|nole] [--port 9544] [--save FILE] [--baseline FILE] [--quiet-s 12] [--duration N]
Start it BEFORE QEMU (QEMU connects with -serial tcp:127.0.0.1:PORT). Ctrl-C / SIGTERM prints the summary; exit status 0 = all PASS.
  le    dual-mode 4.0 controller + peripheral "JbrBlePeer"; checks what the guest's stack and the test app do.
  nole  3.0 controller without the LE feature bit: proves the runtime gate. The start-up window (first HCI Reset until --quiet-s
        without a command) must have the baseline's commands in the baseline's order, per sending thread (see senders()); no LE
        command except LE Read Buffer Size may ever appear.
--save writes the start-up commands ("opcode params"); --baseline compares with such a file (or scripts/btsnoop-cmds.py output)
instead of the real phone's list. Record one with an image WITHOUT stage-sBLE: that is the exact QEMU baseline."""
import argparse, asyncio, signal, sys

from bumble import hci, ll
from bumble.att import Attribute, AttributeValue
from bumble.controller import Controller
from bumble.core import PhysicalTransport, UUID
from bumble.device import Device
from bumble.gatt import Characteristic, Service
from bumble.link import LocalLink
from bumble.transport import open_transport

# start-up of the GT-I8200 with the unmodified stack (fcXX = Marvell vendor commands, the QEMU libbt-vendor sends the same three)
PHONE_BASELINE = ("0c03 1005 0c33 1001 1009 1003 0c56 0c01 0c45 0c47 0c43 0c24 0c18 0c14 0c13 fc1d 0c52 fc28 0c26 fc07 0c52 1005 "
                  "2002 0c52 0c52 0c52 0c3a 0c1e 0c1a 0c1a 0c1e 0c1a 0c1a 0c52 0c52 0c52 0c52 0c52 0c52 0c1e 0c1a 0c1a 0c52 0c52").split()
LE_BUFFER_SIZE = 0x2002   # libbt-hci asks on every controller, LE or not
# LMP feature page 0 (byte 4: 0x40 = LE supported); BR/EDR, SSP, EIR, inquiry with RSSI
# both controllers are 4.0: with Bumble's default they would advertise and report with the 5.0 extended events
LE_FEATURES = hci.LeFeatureMask.LE_ENCRYPTION
FEATURES = {"le": bytes.fromhex("ffff8ffedbff5b87"), "nole": bytes.fromhex("ffff8ffe9bff5b87")}

PEER_NAME = "JbrBlePeer"
PEER_ADDRESS = "C0:11:22:33:44:55"    # random static, as most peripherals
UUID128_SERVICE = "6a627200-3b1a-4e0e-9f2e-0123456789ab"
UUID128_CHAR = "6a627201-3b1a-4e0e-9f2e-0123456789ab"


def senders(ops):
    """The start-up split by who sends: libbt-hci's thread (the vendor library's fcXX chain, then its own 1005 and 2002) and
    the stack. Their interleaving is a thread race: one unchanged library gave three orders in five QEMU runs."""
    hci_lib = [i for i, op in enumerate(ops) if op.startswith("fc") or op == "2002" or (op == "1005" and "1005" in ops[:i])]
    return [ops[i] for i in hci_lib], [op for i, op in enumerate(ops) if i not in hci_lib]


def parse_baseline(text):
    lines = [l.split() for l in text.splitlines() if l.strip()]
    return lines[0] if len(lines) == 1 else [l[0] for l in lines]


class Checker:
    """What must / must not be seen; fed with every HCI command the guest sends."""

    LE_CHECKS = ["LE host support written (0c6d)", "event mask lets LE events through", "white list size read (200f)",
                 "LE scan enabled by the guest", "direct LE connection", "background (white list) LE connection",
                 "peripheral got write with response", "peripheral got write without response",
                 "peripheral: notifications subscribed (CCCD)", "guest disconnected the link"]

    def __init__(self, mode, baseline=PHONE_BASELINE, out=print):
        self.mode, self.baseline, self.out = mode, baseline, out
        self.passed, self.failed = [], []
        self.startup, self.window_open, self.le_commands = [], True, []

    def ok(self, name):
        if name not in self.passed:
            self.passed.append(name)
            self.out("PASS " + name)

    def fail(self, name, detail=""):
        if name not in self.failed:
            self.failed.append(name)
            self.out("FAIL %s%s" % (name, ": " + detail if detail else ""))

    def command(self, opcode, params):
        self.out("HCI %04x %s" % (opcode, params.hex()))
        if self.window_open and (self.startup or opcode == 0x0C03):
            self.startup.append((opcode, params))
        le = opcode >> 10 == 0x08
        if self.mode == "le":
            if opcode == 0x0C6D and params[:1] == b"\x01":
                self.ok("LE host support written (0c6d)")
            if opcode == 0x0C01 and params[7] & 0x20:    # bit 61 = LE Meta event
                self.ok("event mask lets LE events through")
            if opcode == 0x200F:
                self.ok("white list size read (200f)")
            if opcode == 0x200C and params[:1] == b"\x01":
                self.ok("LE scan enabled by the guest")
            if opcode == 0x0406:
                self.ok("guest disconnected the link")
        else:
            if le and opcode != LE_BUFFER_SIZE:
                self.le_commands.append("%04x" % opcode)
                self.fail("no LE command without LE support", "%04x" % opcode)
            if opcode == 0x0C6D:
                self.fail("no LE Host Support write (0c6d)")
            if opcode == 0x0C01 and params[7] & 0x20:
                self.fail("event mask without the LE Meta bit", params.hex())

    def end_startup(self):
        """The start-up window is over (the guest went quiet)."""
        if not self.window_open or not self.startup:
            return
        self.window_open = False
        seen = ["%04x" % op for op, _ in self.startup]
        self.out("start-up: %d commands" % len(seen))
        if self.mode != "nole":
            return
        import difflib
        for line in difflib.unified_diff(self.baseline, seen, "baseline", "guest", lineterm="", n=2):
            self.out("  " + line)    # informative if only the two senders interleave differently
        if senders(seen) == senders(self.baseline):
            self.ok("start-up command order equals the baseline (%d)" % len(seen))
            return
        self.fail("start-up command order equals the baseline", "%d commands, baseline %d; same commands ignoring order: %s"
                  % (len(seen), len(self.baseline), sorted(seen) == sorted(self.baseline)))

    def summary(self):
        self.end_startup()
        if self.mode == "le":
            for name in self.LE_CHECKS:
                if name not in self.passed:
                    self.fail(name, "not seen")
        else:
            if not self.startup:
                self.fail("guest started the controller", "no HCI Reset seen")
            if not self.le_commands:
                self.ok("no LE command without LE support")
            for name in ("no LE Host Support write (0c6d)", "event mask without the LE Meta bit"):
                if name not in self.failed:
                    self.ok(name)
        self.out("SUMMARY pass=%d fail=%d" % (len(self.passed), len(self.failed)))
        return 1 if self.failed else 0


class GuestController(Controller):
    """Bumble's controller plus what Bluedroid needs from a real one: answers to all BR/EDR commands, reset, white list
    connection, connection cancel, and the event mask deciding about LE events."""

    def __init__(self, checker, mode, **kwargs):
        super().__init__("guest", public_address=hci.Address("22:33:44:55:66:77", hci.Address.PUBLIC_DEVICE_ADDRESS), **kwargs)
        self.checker, self.mode = checker, mode
        self.hci_version = self.lmp_version = 6 if mode == "le" else 5    # Core 4.0 / 3.0
        self.lmp_features = hci.LmpFeatureMask(int.from_bytes(FEATURES[mode], "little"))
        self.lmp_features_max_page_number = 1  # host LE support is bit 65, on page 1
        self.le_features = LE_FEATURES
        self.white_list = set()
        self.last_command = None

    def on_packet(self, packet):
        if packet[0] == 1:
            self.last_command = asyncio.get_running_loop().time()
            self.checker.command(packet[1] | packet[2] << 8, bytes(packet[4:]))
        super().on_packet(packet)

    def _complete(self, opcode, status=hci.HCI_ErrorCode.SUCCESS):
        self.send_hci_packet(hci.HCI_Command_Complete_Event(
            num_hci_command_packets=1, command_opcode=opcode, return_parameters=hci.HCI_StatusReturnParameters(status)))

    def on_hci_command_packet(self, command):
        le = command.op_code >> 10 == 0x08
        handler = getattr(self, "on_" + command.name.lower(), None)
        if le and self.mode == "nole":
            self._complete(command.op_code, hci.HCI_ErrorCode.UNKNOWN_HCI_COMMAND_ERROR)
        elif handler is None:    # BR/EDR and vendor writes Bumble does not model
            if le:
                self.checker.fail("virtual controller knows every LE command", "%04x" % command.op_code)
            self._complete(command.op_code, hci.HCI_ErrorCode.UNKNOWN_HCI_COMMAND_ERROR if le else hci.HCI_ErrorCode.SUCCESS)
        else:
            super().on_hci_command_packet(command)

    def send_hci_packet(self, packet):
        if isinstance(packet, hci.HCI_LE_Meta_Event) and not self.event_mask >> 61 & 1:
            self.checker.fail("LE event dropped, the host masked it", type(packet).__name__)
            return
        super().send_hci_packet(packet)

    def on_hci_inquiry_command(self, command):    # classic discovery: nothing found, but it must end
        self._send_hci_command_status(hci.HCI_COMMAND_STATUS_PENDING, command.op_code)
        asyncio.get_running_loop().call_later(2, self.send_hci_packet, hci.HCI_Inquiry_Complete_Event(status=hci.HCI_ErrorCode.SUCCESS))

    def on_hci_reset_command(self, command):    # a real chip forgets everything (Bluetooth off/on in the guest)
        for connection in list(self.le_connections.values()):
            connection.send_ll_control_pdu(ll.TerminateInd(hci.HCI_ErrorCode.REMOTE_USER_TERMINATED_CONNECTION_ERROR))
        self.le_connections.clear()
        self.white_list.clear()
        self.pending_le_connection = None
        self.le_scan_enable = False
        self.le_legacy_advertiser.stop()
        self.event_mask = 0
        return super().on_hci_reset_command(command)

    def on_hci_le_add_device_to_filter_accept_list_command(self, command):
        self.white_list.add(command.address)
        return super().on_hci_le_add_device_to_filter_accept_list_command(command)

    def on_hci_le_remove_device_from_filter_accept_list_command(self, command):
        self.white_list.discard(command.address)
        return super().on_hci_le_remove_device_from_filter_accept_list_command(command)

    def on_hci_le_clear_filter_accept_list_command(self, command):
        self.white_list.clear()
        return super().on_hci_le_clear_filter_accept_list_command(command)

    def on_advertising_pdu(self, pdu):
        pending = self.pending_le_connection
        if pending and pending.initiator_filter_policy == 1 and pdu.advertiser_address in self.white_list:
            pending.peer_address = pdu.advertiser_address
        super().on_advertising_pdu(pdu)

    def create_le_connection(self, peer_address):
        policy = self.pending_le_connection.initiator_filter_policy
        super().create_le_connection(peer_address)
        if self.mode == "le":
            self.checker.ok("background (white list) LE connection" if policy == 1 else "direct LE connection")

    def on_hci_le_create_connection_cancel_command(self, command):
        pending, self.pending_le_connection = self.pending_le_connection, None
        if not pending:
            return hci.HCI_StatusReturnParameters(hci.HCI_ErrorCode.COMMAND_DISALLOWED_ERROR)
        event = hci.HCI_LE_Connection_Complete_Event(    # a real controller reports the cancelled attempt
            status=hci.HCI_ErrorCode.UNKNOWN_CONNECTION_IDENTIFIER_ERROR, connection_handle=0, role=hci.Role.CENTRAL,
            peer_address_type=pending.peer_address.address_type, peer_address=pending.peer_address,
            connection_interval=0, peripheral_latency=0, supervision_timeout=0, central_clock_accuracy=0)
        asyncio.get_running_loop().call_soon(self.send_hci_packet, event)
        return hci.HCI_StatusReturnParameters(hci.HCI_ErrorCode.SUCCESS)


class Link(LocalLink):
    """LocalLink labels LE data with the sender's random address; Bluedroid connects with its public one."""

    def send_acl_data(self, sender_controller, destination_address, transport, data):
        connection = sender_controller.le_connections.get(destination_address)
        if transport != PhysicalTransport.LE or not connection:
            return super().send_acl_data(sender_controller, destination_address, transport, data)
        destination = self.find_le_controller(destination_address)
        if destination:
            asyncio.get_running_loop().call_soon(destination.on_link_acl_data, connection.self_address, transport, data)


async def start_peripheral(link, checker):
    controller = Controller("peer", link=link)
    controller.le_features = LE_FEATURES
    device = Device.with_hci(PEER_NAME, hci.Address(PEER_ADDRESS), controller, controller)
    controller.host = device.host
    stored = bytearray(b"initial")

    def written(connection, value):
        stored[:] = value
        checker.out("peripheral: write %r" % bytes(value))

    read = Characteristic(UUID.from_16_bits(0xFFF1), Characteristic.Properties.READ, Attribute.READABLE, b"jbr-read")
    write = Characteristic(UUID.from_16_bits(0xFFF2), Characteristic.Properties.READ | Characteristic.Properties.WRITE
                           | Characteristic.Properties.WRITE_WITHOUT_RESPONSE, Attribute.READABLE | Attribute.WRITEABLE,
                           AttributeValue(read=lambda connection: bytes(stored), write=written))
    notify = Characteristic(UUID.from_16_bits(0xFFF3), Characteristic.Properties.NOTIFY, Attribute.READABLE, b"")
    read128 = Characteristic(UUID128_CHAR, Characteristic.Properties.READ, Attribute.READABLE, b"jbr-128")
    device.add_services([Service(UUID.from_16_bits(0xFFF0), [read, write, notify]), Service(UUID128_SERVICE, [read128])])

    async def send_notifications(connection):
        for value in (b"n0", b"n1", b"n2"):
            await asyncio.sleep(0.5)
            await device.notify_subscriber(connection, notify, value)

    def subscription(connection, notify_enabled, indicate_enabled):
        if notify_enabled:
            checker.ok("peripheral: notifications subscribed (CCCD)")
            asyncio.get_running_loop().create_task(send_notifications(connection))

    notify.on("subscription", subscription)

    # which ATT operation a write really used
    server = device.gatt_server
    for opname, check in (("on_att_write_request", "peripheral got write with response"),
                          ("on_att_write_command", "peripheral got write without response")):
        original = getattr(server, opname)

        def wrapped(bearer, request, original=original, check=check):
            if request.attribute_handle == write.handle:
                expected = b"jbr-write" if check.endswith("with response") else b"jbr-cmd"
                if bytes(request.attribute_value) == expected:
                    checker.ok(check)
            return original(bearer, request)    # Bumble's handlers start their own task

        setattr(server, opname, wrapped)

    await device.power_on()
    flags_uuid_name = (bytes([2, 0x01, 0x06, 3, 0x03, 0xF0, 0xFF, len(PEER_NAME) + 1, 0x09]) + PEER_NAME.encode())
    await device.start_advertising(auto_restart=True, advertising_data=flags_uuid_name,
                                   advertising_interval_min=100, advertising_interval_max=100)
    return device


async def serve(mode, port, checker, quiet_s=12.0, duration=None, stop=None, ready=None):
    stop = stop or asyncio.Event()
    link = Link()
    async with await open_transport("tcp-server:127.0.0.1:%d" % port) as transport:
        guest = GuestController(checker, mode, host_source=transport.source, host_sink=transport.sink, link=link)
        await start_peripheral(link, checker)
        checker.out("virtual controller (%s) on 127.0.0.1:%d" % (mode, port))
        if ready:
            ready.set()
        loop = asyncio.get_running_loop()
        end = loop.time() + duration if duration else None
        while not stop.is_set() and (end is None or loop.time() < end):
            if checker.window_open and guest.last_command and loop.time() - guest.last_command > quiet_s:
                checker.end_startup()
            await asyncio.sleep(0.2)


async def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--mode", choices=("le", "nole"), default="le")
    ap.add_argument("--port", type=int, default=9544)
    ap.add_argument("--save")
    ap.add_argument("--baseline")
    ap.add_argument("--quiet-s", type=float, default=12.0)
    ap.add_argument("--duration", type=float)
    a = ap.parse_args()
    checker = Checker(a.mode, parse_baseline(open(a.baseline).read()) if a.baseline else PHONE_BASELINE,
                      out=lambda s: print(s, flush=True))
    stop = asyncio.Event()
    for sig in (signal.SIGINT, signal.SIGTERM):
        asyncio.get_running_loop().add_signal_handler(sig, stop.set)
    await serve(a.mode, a.port, checker, a.quiet_s, a.duration, stop)
    status = checker.summary()
    if a.save:
        open(a.save, "w").write("".join("%04x %s\n" % (op, p.hex()) for op, p in checker.startup))
    return status


if __name__ == "__main__":
    sys.exit(asyncio.run(main()))
