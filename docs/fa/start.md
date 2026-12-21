# راهنمای شروع HelpGen 1.0.0

**HelpGen 1.0.0** · فارسی · [Contents](../index.md)

توی این دوره یک آموزش بندر می‌سازی. بازیکن اول متن راهنما رو می‌بینه، با دوربین مسیر رو از بالا تماشا می‌کنه و همراه راهنما به کارگاه می‌رسه. برای پایان آموزش باید چست و سندان رو باز و بسته کنه و به یک سؤال جواب بده.

## نصب و اولین اجرا

۱. از پوشهٔ پلاگین و دیتابیس نسخهٔ پشتیبان بگیر. سرور رو خاموش کن، فقط یک فایل `HelpGen-1.0.0.jar` داخل `plugins` بذار و سرور رو روشن کن. [مراحل ساخت و نصب](../learn/01-install.md) رو ببین.

۲. با حساب اپراتور دستورهای زیر رو بزن. تغییر زبان اولی روی رابط کل سرور اثر می‌ذاره. زبان شخصی زیرنویس هر بازیکن رو با `/tutorial language fa` عوض کن. متن‌هایی که ترجمه ندارن انگلیسی می‌مونن.

```text
/hg lang fa
/hg menu
```

۳. منو رو ببند و `/tutorial use view` رو بزن. توی تمرین اول باید دوباره `/hg menu` رو بزنی، داشبورد باز بشه و با Escape ازش خارج بشی. برای بازیکن عادی `/tutorial use` دورهٔ مخصوص بازیکن رو شروع می‌کنه.

## ساخت اولین آموزش

از [فصل سوم](../learn/03-first-lesson.md) شروع کن و همون شناسه‌ها رو تا آخر نگه دار. اگه می‌خوای نمونهٔ کامل رو یکجا ببینی، فایل [پروژهٔ پایانی](../learn/12-capstone.md) رو با نام `plugins/HelpGen/help/view/harbor_lab.yml` ذخیره کن.

```text
/hg reload
/hg validate harbor_lab
/hg view preview harbor_lab
```

در پیش‌نمایش جایزه پرداخت نمی‌شه. قبل از انتشار، مسیر درست و غلط رو جداگانه تست کن و مختصات چست و سندان رو برای دنیای خودت ثبت کن. با `/tutorial stop` از اجرا بیرون بیا.

## راه‌های تغییر یک مقدار

برای ارتفاع متن، توی فایل درس بخش `view` و مقدار `height` رو تغییر بده و `/hg reload` بزن. از منوی `/hg config` هم می‌تونی مسیر `tutorials → harbor_lab → view → height` رو باز کنی. همین تغییر با دستور زیر انجام می‌شه.

```text
/hg view set harbor_lab view.height 0.35
```

- [فهرست دوره](../index.md) و [جدول همهٔ فایل‌ها](../reference/settings.md)
- [کارهای اجباری هر مرحله](../reference/tasks.md) و [جوایز](../reference/rewards.md)
- [عیب‌یابی اسپاون راهنما](../operations/troubleshooting.md) و [پنل وب محلی](../operations/integrations.md)
- [ساخت افزونه با API جاوا](../develop/01-setup.md)

در انتهای هر صفحه از **Next** برای ادامه و **Previous** برای برگشت استفاده کن.

---

[← Previous · Java API reference for 1.0.0](../develop/06-reference.md) · [Contents](../index.md) · [Next · HelpGen documentation →](../index.md)
