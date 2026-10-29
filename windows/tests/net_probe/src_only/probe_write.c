/* Darvoza sinovi G9 (faqat manba grep, yig'ilmaydi): W-019 da rad etilgan yozish yo'llari —
   UIA qiymatni butunlay almashtirish, jarayonlararo EM_ xabari, IAccessible2 tahrir interfeysi. */
#include <windows.h>
#include <uiautomation.h>

void probe(IUIAutomationValuePattern *vp, HWND edit)
{
    IUIAutomationValuePattern_SetValue(vp, NULL);
    SendMessageW(edit, EM_REPLACESEL, TRUE, 0);
    /* IAccessibleEditableText::replaceText */
}
