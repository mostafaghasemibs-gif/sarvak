# نوشتن با صدا

موتور: [TinyASR](https://github.com/dkaraush/tinyasr)، نسخه‌ی `39021c5`، بدون تغییر، با مجوز **GPL-3.0-or-later** (خود موتور و مدل‌ها).
متن مجوز همراه برنامه است: `android/app/src/main/assets/asr/LICENSE.txt`.

- `dictation.c`: پل میان کاتلین و موتور
- `build.sh`: ساخت دوباره‌ی `jniLibs` و `assets/asr` از سورس
- با عوض شدن مدل، عدد `VERSION` در `speech/Dictation.kt` هم باید بالا برود

همه‌ی کار داخل گوشی انجام می‌شود؛ صدا ذخیره یا فرستاده نمی‌شود.
