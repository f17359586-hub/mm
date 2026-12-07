# حسابداری مغازه (Kotlin + Jetpack Compose + Room)

اپ اندروید بومی؛ Offline-First، فارسی/RTL، Material 3 با تم روشن/تاریک.

## ساخت APK با GitHub
1. یک مخزن جدید بسازید و **محتویات** این پوشه را در ریشه‌ی مخزن آپلود کنید (`settings.gradle` باید در ریشه باشد).
2. اگر پوشه‌ی `.github` آپلود نشد: Add file ← Create new file، نام `.github/workflows/build-apk.yml` و متن `WORKFLOW-build-apk.yml.txt` را بچسبانید.
3. تب Actions ← Build APK ← Run workflow. بعد از چند دقیقه از بخش Artifacts فایل `app-debug.apk` را بگیرید.

## ساختار
- `data/` Room (Entityها، DAO، Repository، Backup JSON)
- `domain/` محاسبات مالی (درآمد، هزینه، بدهی، موجودی)
- `ui/` تم، کامپوننت‌ها، ViewModel، Navigation
- `features/` home, sales, customers, inventory, expenses (+debts), reports, settings

## نکات
- اطلاعات در دیتابیس Room روی گوشی ذخیره می‌شود و با بستن برنامه/ریستارت از بین نمی‌رود.
- برای تغییر ساختار دیتابیس در نسخه‌های بعد، `version` را زیاد کنید و Migration اضافه کنید (در `AppDb.kt`).
- تاریخ‌ها شمسی نمایش داده می‌شوند؛ تقویم انتخاب تاریخ متریال میلادی است.
