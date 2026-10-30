/* Darvoza sinovi G20 (W-024): convert profilida ruxsatli nomlar fazosi URI yonida begona URL — yopiladi. */
#include <stdio.h>

static const char ns[] = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
static const char url[] = "http://example.org/yuklash";

int main(void)
{
    puts(ns);
    puts(url);
    return 0;
}
