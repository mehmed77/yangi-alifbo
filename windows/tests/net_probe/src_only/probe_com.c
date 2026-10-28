/* Darvoza sinovi G6 (faqat manba grep, yig'ilmaydi): moniker orqali COM va bufer kuzatuvchisi.
   Bunday chaqiruvlar exe satrlarida DLL nomi qoldirmaydi — yagona himoya manba grep'i. */
#include <windows.h>
#include <objbase.h>

void probe(HWND w)
{
    void *p = NULL;
    CoGetObject(L"new:00000000-0000-0000-0000-000000000000", NULL, &IID_IUnknown, &p);
    AddClipboardFormatListener(w);
}
