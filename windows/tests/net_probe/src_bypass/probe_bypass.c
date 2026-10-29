/* Darvoza sinovi (W-022, G15): almashtirish xabarini aylanib o'tish shakllari — har biri yopilishi kerak. Yig'ilmaydi. */
#include <windows.h>
#define MSG(x) EM_##x
void probe(HWND h)
{
    SendMessageW(h, WM_SETTEXT, 0, (LPARAM)L"a");
    SendMessageW(h, EM_SETTEXTEX, 0, (LPARAM)L"a");
    SendMessageW(h, WM_PASTE, 0, 0);
    SendMessageW(h, 0xC2, TRUE, (LPARAM)L"a");
    PostMessageW(h, 194, TRUE, 0);
}
