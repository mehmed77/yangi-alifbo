/* Darvoza sinovi (W-022, G17): vaqt chegarali xabar chaqiruvi main.c dan boshqa faylda — yopilishi kerak. Yig'ilmaydi. */
#include <windows.h>
void probe(HWND h)
{
    DWORD_PTR r;
    SendMessageTimeoutW(h, WM_NULL, 0, 0, SMTO_ABORTIFHUNG, 1000, &r);
}
