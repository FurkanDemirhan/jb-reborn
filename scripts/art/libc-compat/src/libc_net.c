/* jbr [libc compat, API 24]: getifaddrs/freeifaddrs/if_nameindex without netlink (SIOCGIFCONF + /proc/net/if_inet6). */
#define _GNU_SOURCE
#include <arpa/inet.h>
#include <errno.h>
#include <net/if.h>
#include <netinet/in.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <unistd.h>

struct jbr_ifaddrs { struct jbr_ifaddrs* ifa_next; char* ifa_name; unsigned ifa_flags; struct sockaddr* ifa_addr; struct sockaddr* ifa_netmask; struct sockaddr* ifa_broadaddr; void* ifa_data; };
struct jbr_ifa { struct jbr_ifaddrs ifa; char name[IFNAMSIZ]; struct sockaddr_storage addr, mask, brd; };

static struct jbr_ifa* jbr_new(const char* name, unsigned flags) {
    struct jbr_ifa* e = calloc(1, sizeof(*e)); if (!e) return NULL;
    strncpy(e->name, name, IFNAMSIZ - 1); e->ifa.ifa_name = e->name; e->ifa.ifa_flags = flags; return e;
}
int jbr_getifaddrs(struct jbr_ifaddrs** out) __asm__("getifaddrs");
int jbr_getifaddrs(struct jbr_ifaddrs** out) {
    int s = socket(AF_INET, SOCK_DGRAM, 0); if (s < 0) return -1;
    struct ifreq reqs[32]; struct ifconf ic; ic.ifc_len = sizeof(reqs); ic.ifc_req = reqs;
    struct jbr_ifaddrs* head = NULL; struct jbr_ifaddrs** tail = &head;
    if (ioctl(s, 0x8912 /* SIOCGIFCONF */, &ic) == 0) {
        int n = ic.ifc_len / (int) sizeof(struct ifreq);
        for (int i = 0; i < n; i++) {
            struct ifreq r = reqs[i]; struct ifreq q = r; unsigned flags = 0;
            if (ioctl(s, 0x8913 /* SIOCGIFFLAGS */, &q) == 0) flags = (unsigned short) q.ifr_flags;
            struct jbr_ifa* e = jbr_new(r.ifr_name, flags); if (!e) continue;
            memcpy(&e->addr, &r.ifr_addr, sizeof(struct sockaddr_in)); e->ifa.ifa_addr = (struct sockaddr*) &e->addr;
            q = r; if (ioctl(s, 0x891b /* SIOCGIFNETMASK */, &q) == 0) { memcpy(&e->mask, &q.ifr_netmask, sizeof(struct sockaddr_in)); e->ifa.ifa_netmask = (struct sockaddr*) &e->mask; }
            q = r; if ((flags & 2 /* IFF_BROADCAST */) && ioctl(s, 0x8919 /* SIOCGIFBRDADDR */, &q) == 0) { memcpy(&e->brd, &q.ifr_broadaddr, sizeof(struct sockaddr_in)); e->ifa.ifa_broadaddr = (struct sockaddr*) &e->brd; }
            *tail = &e->ifa; tail = &e->ifa.ifa_next;
        }
    }
    FILE* f = fopen("/proc/net/if_inet6", "r");
    if (f) {
        char hex[40], name[IFNAMSIZ]; unsigned idx, plen, scope, fl;
        while (fscanf(f, "%32s %x %x %x %x %15s", hex, &idx, &plen, &scope, &fl, name) == 6) {
            struct ifreq q; memset(&q, 0, sizeof(q)); strncpy(q.ifr_name, name, IFNAMSIZ - 1); unsigned flags = 0;
            if (ioctl(s, 0x8913, &q) == 0) flags = (unsigned short) q.ifr_flags;
            struct jbr_ifa* e = jbr_new(name, flags); if (!e) continue;
            struct sockaddr_in6* a = (struct sockaddr_in6*) &e->addr; struct sockaddr_in6* m = (struct sockaddr_in6*) &e->mask;
            a->sin6_family = m->sin6_family = AF_INET6; a->sin6_scope_id = (scope == 0x20 /* link-local */) ? idx : 0;
            for (int i = 0; i < 16; i++) { unsigned v; sscanf(hex + 2 * i, "%2x", &v); a->sin6_addr.s6_addr[i] = (unsigned char) v; }
            for (unsigned b = 0; b < plen && b < 128; b++) m->sin6_addr.s6_addr[b / 8] |= (unsigned char) (0x80 >> (b % 8));
            e->ifa.ifa_addr = (struct sockaddr*) a; e->ifa.ifa_netmask = (struct sockaddr*) m;
            *tail = &e->ifa; tail = &e->ifa.ifa_next;
        }
        fclose(f);
    }
    close(s); *out = head; return 0;
}
void freeifaddrs(struct jbr_ifaddrs* a) { while (a) { struct jbr_ifaddrs* n = a->ifa_next; free(a); a = n; } }

struct jbr_nameindex { unsigned if_index; char* if_name; };
struct jbr_nameindex* if_nameindex(void) {
    int s = socket(AF_INET, SOCK_DGRAM, 0); if (s < 0) return NULL;
    struct ifreq reqs[32]; struct ifconf ic; ic.ifc_len = sizeof(reqs); ic.ifc_req = reqs;
    if (ioctl(s, 0x8912, &ic) < 0) { close(s); return NULL; }
    int n = ic.ifc_len / (int) sizeof(struct ifreq);
    struct jbr_nameindex* r = calloc(n + 1, sizeof(*r)); if (!r) { close(s); return NULL; }
    for (int i = 0; i < n; i++) { r[i].if_name = strdup(reqs[i].ifr_name); r[i].if_index = if_nametoindex(reqs[i].ifr_name); }
    close(s); return r;
}
void if_freenameindex(struct jbr_nameindex* p) { if (!p) return; for (int i = 0; p[i].if_name; i++) free(p[i].if_name); free(p); }
