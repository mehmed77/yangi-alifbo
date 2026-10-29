/* Darvoza sinovi G10: OLEAUT32.dll (W-019) ruxsatli — BSTR bo'shatish importi bilan exe darvozadan o'tadi. */
#include <windows.h>
#include <oleauto.h>

int main(void)
{
    BSTR b = SysAllocString(L"x");
    UINT n = SysStringLen(b);
    SysFreeString(b);
    return (int)n - 1;
}
