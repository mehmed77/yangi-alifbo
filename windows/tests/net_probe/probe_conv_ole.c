/* Darvoza sinovi G19 (W-024): convert profilida ole32.dll ruxsat etilmaydi (asosiy exe'da bor) — yopiladi. */
#include <windows.h>
#include <objbase.h>

int main(void)
{
    void *p = CoTaskMemAlloc(4);
    CoTaskMemFree(p);
    return 0;
}
