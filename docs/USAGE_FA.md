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

`/helpgen` پنل مدیریت با شیشه‌ی آبی آسمانی را باز می‌کند. از همان پنل می‌توان آموزش و راهنمای جدید ساخت یا مجموعه‌ی موجود را انتخاب کرد. `/helpgen config` مرورگر تنظیمات را باز می‌کند و `/helpgen config browse <path>` یک بخش خاص را نمایش می‌دهد. ویرایشگر هر مجموعه، پیش‌نمایش، تنظیمات و افزودن مرحله با واردکردن شناسه در چت را فراهم می‌کند.

## حالت‌های راهنما

حالت هر راهنما با `/helpgen helper npc <guide> mode <view|spect|npc|trail>` تعیین می‌شود. تنظیمات متنی از منوی `/helpgen config` نیز قابل مرور و ویرایش‌اند.

| حالت | رفتار | تنظیمات اصلی |
|---|---|---|
| `view` | دوربین Spectator را با یک ArmorStand نامرئی به جایگاه نسبت به پلیر یا ایستگاه می‌برد. | `guides.<guide>.view.anchor`، `allow-look`، `preset`، `distance`، `side`، `height`، `smoothing`، `facing` و `orbit.*` |
| `spect` | دوربین Spectator به NPC خصوصی قابل نمایش روی سرورهای جدید متصل می‌شود. | `guides.<guide>.spect.lock-position` و تنظیمات ظاهر NPC |
| `npc` | مدل NPC در محل مرحله یا اطراف پلیر حرکت می‌کند. | نوع، اسم، اندازه، حالت بدن، هوش، جاذبه، برخورد، درخشندگی و موقعیت |
| `trail` | راهنمای نقطه‌ای با ذره‌ها روی مسیر ایستگاه‌ها حرکت می‌کند. | نقاط مسیر، سرعت، فاصله‌ی انتظار و پیام هر ایستگاه |

نمونه تنظیم حالت و موقعیت:

```text
/helpgen helper npc mine mode view
/helpgen helper npc mine mode spect
/helpgen helper npc mine mode npc
/helpgen helper npc mine mode trail
/helpgen helper npc mine view forward 1.8
/helpgen helper npc mine view side 0.6
/helpgen helper npc mine view up -0.2
/helpgen helper npc mine type list
/helpgen helper npc mine type VILLAGER
/helpgen helper npc mine name &bMine Guide
/helpgen helper npc mine scale 0.7
/helpgen helper npc mine position anchor front
/helpgen helper npc mine position facing player
/helpgen helper npc mine position forward 2.0
/helpgen helper npc mine pose standing
/helpgen helper npc mine option glowing true
```

در حالت `view` پلیر وارد Spectator می‌شود و دوربین با موقعیت نرم‌شده در جلو، عقب، چپ، راست، بالای سر، روی شانه یا مدار اطراف نقطه‌ی مرجع قرار می‌گیرد. `view.anchor: stage` دوربین را در هر ایستگاه نسبت به مختصات همان ایستگاه قرار می‌دهد. مقدار `player` از موقعیت اولیه‌ی پلیر به‌عنوان مرکز استفاده می‌کند و `npc` از جایگاهی استفاده می‌کند که برای ظاهر NPC همان ایستگاه محاسبه شده است. `view.allow-look: false` چرخش آزاد دوربین را می‌بندد تا جهت تعیین‌شده در گزینه‌ی `facing` حفظ شود. این حالت نمایش متن را به فاصله‌ی جسم Spectator وابسته نمی‌کند، چون دوربین خودش بین ایستگاه‌ها جابه‌جا می‌شود. فاصله، ارتفاع، جابه‌جایی جانبی، نرمی حرکت، جهت نگاه و سرعت مدار از فایل تنظیمات یا `/helpgen config set <path> <value>` قابل تغییرند. موقعیت، گیم‌مود و ArmorStand دوربین هنگام خروج یا پایان پاک‌سازی و بازیابی می‌شوند. در حالت `spect` نیز وضعیت قبلی پلیر پس از پایان، خروج یا ورود مجدد بازیابی می‌شود.

حالت `spect` بازیکن را در Spectator نگه می‌دارد و دوربین را به NPC راهنما متصل می‌کند. مسیر NPC در ایستگاه‌ها قابل تنظیم است. گزینه‌ی `guides.<guide>.spect.lock-position` به‌طور پیش‌فرض فعال است تا حرکت یا تلپورت دستی موقعیت دوربین را از مسیر راهنما خارج نکند. با `guides.<guide>.spect.allow-look` می‌توان چرخاندن آزادانه‌ی دوربین را روشن یا خاموش کرد. هر دو گزینه مقدار بولی `true` یا `false` می‌گیرند و از `/helpgen config set` نیز قابل تغییرند.

روی Spigot 1.8.9 API پایه نمایش اختصاصی موجود برای هر پلیر ندارد؛ NPC حالت‌های `npc` و `spect` ممکن است برای همه قابل دیدن باشد. اندازه و برخی حالت‌های ظاهری فقط روی نسخه‌هایی اعمال می‌شوند که API مربوط را دارند.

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
