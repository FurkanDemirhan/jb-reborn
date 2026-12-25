// the three libcutils socket helpers the renderer uses, on plain BSD sockets
#include <cutils/sockets.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <arpa/inet.h>
#include <netdb.h>
#include <string.h>
#include <stdio.h>
#include <unistd.h>
static int srv(int port, int type, unsigned addr) {
    int s = socket(AF_INET, type, 0), one = 1; struct sockaddr_in a;
    setsockopt(s, SOL_SOCKET, SO_REUSEADDR, &one, sizeof(one));
    memset(&a, 0, sizeof(a)); a.sin_family = AF_INET; a.sin_port = htons(port); a.sin_addr.s_addr = htonl(addr);
    if (bind(s, (struct sockaddr*)&a, sizeof(a)) || listen(s, 64)) { perror("bind"); close(s); return -1; }
    return s;
}
extern "C" int socket_inaddr_any_server(int port, int type) { return srv(port, type, INADDR_ANY); }
extern "C" int socket_loopback_server(int port, int type) { return srv(port, type, INADDR_LOOPBACK); }
extern "C" int socket_network_client(const char *host, int port, int type) {
    struct addrinfo h, *r; char p[16]; memset(&h, 0, sizeof(h)); h.ai_family = AF_INET; h.ai_socktype = type;
    snprintf(p, sizeof(p), "%d", port); if (getaddrinfo(host, p, &h, &r)) return -1;
    int s = socket(AF_INET, type, 0); if (connect(s, r->ai_addr, r->ai_addrlen)) { close(s); s = -1; }
    freeaddrinfo(r); return s;
}
#include <stdint.h>
extern "C" int32_t android_atomic_inc(volatile int32_t *a) { return __sync_fetch_and_add(a, 1); }
extern "C" int32_t android_atomic_dec(volatile int32_t *a) { return __sync_fetch_and_sub(a, 1); }
extern "C" int socket_local_server(const char*, int, int) { return -1; }
extern "C" int socket_local_client(const char*, int, int) { return -1; }
