/* Darvoza sinovi G2: DLL nomi UTF-16 satr sifatida (LoadLibraryW) — import jadvalida ko'rinmaydi. Faqat build/net_probe/. */
#include <windows.h>

int main(void)
{
    HMODULE h = LoadLibraryW(L"winhttp.dll");
    return h ? 0 : 1;
}
