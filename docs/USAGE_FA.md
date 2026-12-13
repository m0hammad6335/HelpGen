# راهنمای HelpGen

HelpGen دو تجربه‌ی قابل تنظیم ارائه می‌دهد. آموزش سینمایی با `/tutorial` دوربین Spectator را بین نقاط ثبت‌شده حرکت می‌دهد. راهنمای `/help` یک موجود راهنما را برای همان بازیکن در جهان همراه او می‌کند.

## بازیکن

| دستور | کاربرد |
|---|---|
| `/tutorial` | اجرای آموزش پیش‌فرض `main` |
| `/tutorial <name>` | اجرای یک آموزش مشخص |
| `/tutorial leave` | خروج امن از آموزش یا راهنمای فعال |
| `/tutorial claim` | دریافت باقی‌مانده‌ی جایزه |
| `/help` | نمایش فهرست راهنماها بر اساس تنظیم `empty-help` |
| `/help <name>` | شروع راهنمای شخصی |
| `/help leave` | خروج از راهنمای فعال |
| `/helpgen help` | بازکردن راهنمای GUI و فهرست آموزش‌ها و راهنماها |

کلیک روی گزینه‌های داخل GUI دستور مربوط را اجرا می‌کند. در سرورهایی که دستور `/help` را پلاگین دیگری مدیریت می‌کند، از `/helpgen:help <name>` برای اجرای دستور Bukkit با نام پلاگین استفاده کنید.

## پنل مدیریت

`/helpgen` یا `/helpgen config` پنل مدیریت با شیشه‌ی آبی آسمانی را باز می‌کند. پنل به ویرایشگر آموزش، ویرایشگر راهنما، مستندات بازیکن، تنظیمات، پاداش و بازگردانی آخرین تغییر دسترسی دارد.

نمونه دستورها:

```text
/helpgen scene create mine
/helpgen scene add mine entrance
/helpgen scene edit mine entrance loc
/helpgen scene edit mine entrance locframe 1 2s
/helpgen scene edit mine entrance frame ease_in_out
/helpgen scene edit mine entrance text 1 5s Welcome to the mine
/helpgen scene reward mine

/helpgen helper create mine
/helpgen helper add mine entrance 1
/helpgen helper edit mine entrance loc
/helpgen helper edit mine entrance wand
/helpgen helper npc mine type list
/helpgen helper npc mine scale 0.7

/helpgen config get empty-help
/helpgen config set empty-help list
/helpgen config reload
/helpgen undo
```

برای ثبت لوکیشن، بایستید در محل مورد نظر و از دستور `loc` استفاده کنید. زمان‌ها فقط با واحد ثانیه و پسوند `s` پذیرفته می‌شوند، مانند `0.5s` و `3s`. مقدار `0s` در دستورهای فریم و متن، همان مورد شماره‌دار را حذف می‌کند.

## ویرایش مسیر هلپر

`/helpgen helper edit <guide> <stage> wand` یک Blaze Rod مخصوص همان مسیر می‌دهد. کلیک چپ روی بلاک یک نقطه‌ی میانی ثبت می‌کند. در حالت Shift و کلیک چپ، آخرین نقطه حذف می‌شود. کلیک راست مسیر را پیش‌نمایش می‌دهد. مسیر هر ایستگاه به ایستگاه بعدی همان راهنما ختم می‌شود.

## فایل‌های داده

- `plugins/HelpGen/config.yml` نگهداری آموزش‌ها، راهنماها، تنظیمات NPC، مسیرها و جایزه‌ها
- `plugins/HelpGen/players.yml` نگهداری وضعیت بازیابی بازیکن و جایزه‌های دریافت‌نشده

تغییر از پنل یا دستور بلافاصله در `config.yml` ذخیره می‌شود. پیش از بارگذاری مجدد، کل پیکربندی بررسی می‌شود. خطای پیکربندی همراه مسیر گزینه نمایش داده می‌شود.

## دسترسی‌ها

| Permission | پیش‌فرض | کاربرد |
|---|---|---|
| `helpgen.admin` | اپراتور | تنظیمات و ابزارهای مدیریت |
| `helpgen.tutorial` | همه | اجرای آموزش |
| `helpgen.help` | همه | اجرای راهنمای شخصی |

## نکته‌ی سازگاری

پلاگین با Java 8 و API پایه‌ی Spigot 1.8.8 ساخته می‌شود تا روی سرورهای 1.8.9 اجرا شود. بعضی قابلیت‌های نمایشی که API آن‌ها در نسخه‌های قدیمی وجود ندارد، باید با امکانات قابل دسترس همان نسخه جایگزین شوند. نوع Warden فقط روی نسخه‌هایی وجود دارد که این موجود را دارند. برای نسخه‌های قدیمی، نوع NPC را به موجود سازگار تغییر دهید.
