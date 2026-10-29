/* Darvoza sinovi G12 (faqat manba grep): HKCU\Run yozuvi (registr qiymati) — W-019 qoidasiga tushmasligi kerak. */
#include <windows.h>

void probe(HKEY k)
{
    RegSetValueExW(k, L"x", 0, REG_SZ, (const BYTE *)L"", 2);
}
