/* Darvoza sinovi (W-022, G16): main.c da ikkinchi vaqt chegarali xabar chaqiruvi — yopilishi kerak. Yig'ilmaydi. */
#include <windows.h>
void probe(HWND h)
{
    DWORD_PTR r;
    SendMessageTimeoutW(h, WM_NULL, 0, 0, SMTO_ABORTIFHUNG, 1000, &r);
    SendMessageTimeoutW(h, WM_NULL, 0, 0, SMTO_ABORTIFHUNG, 1000, &r);
}
