/* Darvoza sinovi (W-022, G18): almashtirish chaqiruvi pastki papkadagi main.c da — ruxsat faqat aynan <src>/main.c. Yig'ilmaydi. */
#include <windows.h>
void probe(HWND edit)
{
    SendMessageW(edit, EM_REPLACESEL, TRUE, (LPARAM)L"a");
}
