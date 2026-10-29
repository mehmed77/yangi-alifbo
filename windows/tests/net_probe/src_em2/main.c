/* Darvoza sinovi (W-022, G13): main.c da ikkinchi almashtirish chaqiruvi — darvoza yopilishi kerak. Yig'ilmaydi. */
#include <windows.h>
void probe(HWND edit)
{
    SendMessageW(edit, EM_REPLACESEL, TRUE, (LPARAM)L"a");
    SendMessageW(edit, EM_REPLACESEL, TRUE, (LPARAM)L"b");
}
