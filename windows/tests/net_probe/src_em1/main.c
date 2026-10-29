/* Darvoza sinovi (W-022, G14): main.c da bitta almashtirish chaqiruvi — ruxsat (Notepad yo'li). Yig'ilmaydi. */
#include <windows.h>
void probe(HWND edit)
{
    SendMessageW(edit, EM_REPLACESEL, TRUE, (LPARAM)L"a");
}
