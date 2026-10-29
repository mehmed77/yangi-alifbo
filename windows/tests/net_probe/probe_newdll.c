/* Darvoza sinovi G11: allowlist faqat OLEAUT32 bilan kengaygan — boshqa yangi DLL (VERSION.dll) hali ham yopadi. */
#include <windows.h>

int main(void)
{
    DWORD h = 0;
    return (int)GetFileVersionInfoSizeW(L"x", &h);
}
