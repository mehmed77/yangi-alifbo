/* Darvoza sinovi G1: sun'iy tarmoq importi (-lws2_32). Faqat build/net_probe/ ga yig'iladi, dist/ ga tushmaydi. */
#include <winsock2.h>

int main(void)
{
    WSADATA d;
    return WSAStartup(MAKEWORD(2, 2), &d);
}
