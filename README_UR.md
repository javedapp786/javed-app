# JAVED SMART KHATA — ابتدائی مکمل Android پروجیکٹ

یہ نیا Android Studio پروجیکٹ Java 17، Android Gradle Plugin 8.5.2 اور Gradle 8.7 استعمال کرتا ہے۔

## شامل خصوصیات
- آف لائن SQLite کھاتہ
- ہر گاہک کا الگ حساب
- ادھار اور جمع الگ الگ
- باقی رقم = کل ادھار - کل جمع
- تاریخ/وقت کے ساتھ انٹری
- گاہکوں کی فہرست
- فون کی دستیاب Urdu speech recognition سے سوال لینے کی ابتدائی سہولت
- Android Text-to-Speech سے نتیجہ سنانا
- تصویر منتخب کرکے ML Kit Latin text recognition کی کوشش
- KHATA_ONLY JSON بیک اپ شیئر اور Restore

## اہم حدود
- تصویر کی OCR سہولت ML Kit Latin script استعمال کرتی ہے؛ ہاتھ سے لکھی اردو کے لیے قابلِ اعتماد شناخت کی ضمانت نہیں۔ OCR نتیجہ صرف دکھایا جاتا ہے، خودکار طور پر کھاتے میں درج نہیں ہوتا۔
- Speech recognition فون کے دستیاب speech service اور انٹرنیٹ/زبان سپورٹ پر منحصر ہو سکتی ہے۔
- Gmail کو خودکار طور پر ای میل نہیں بھیجی جاتی؛ Android شیئر شیٹ کھلتی ہے۔
- یہ ابتدائی قابلِ توسیع ورژن ہے؛ دکان کے حقیقی ریکارڈ سے پہلے مکمل ٹیسٹنگ اور الگ محفوظ بیک اپ ضروری ہے۔

## APK بنانے کا طریقہ
GitHub پر پورا فولڈر اپ لوڈ کریں، پھر Actions میں `Build JAVED SMART KHATA APK` چلائیں۔ کامیاب Build کے بعد `JAVED-SMART-KHATA-debug-apk` Artifact ڈاؤن لوڈ کریں۔

Android Studio میں کھولنے کے لیے project root منتخب کریں۔ Gradle Sync کے لیے انٹرنیٹ درکار ہوگا۔
