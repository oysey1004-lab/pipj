package com.example.data

import com.example.model.ChecklistItemDef
import com.example.model.ChecklistSectionDef
import com.example.model.CommissionMode
import com.example.model.CostCenter
import com.example.model.ServiceSubItem
import com.example.model.ServiceTemplate
import com.example.model.SpecFieldDef
import com.example.model.StaffMember
import com.example.model.TestTemplateDef

enum class AccountNature { ASSET, LIABILITY, EQUITY, REVENUE, EXPENSE }

data class AccountDef(
    val code: String,
    val name: String,
    val nature: AccountNature
)

object DefaultTemplates {

    val chartOfAccounts: List<AccountDef> = listOf(
        AccountDef("1100", "بانک / صندوق (کل)", AccountNature.ASSET),
        AccountDef("1101", "حساب بانکی تجاری اصلی", AccountNature.ASSET),
        AccountDef("1102", "حساب بانکی ۲ / کارت‌خوان", AccountNature.ASSET),
        AccountDef("1103", "صندوق شرکت", AccountNature.ASSET),
        AccountDef("1200", "حساب‌های دریافتنی", AccountNature.ASSET),
        AccountDef("1220", "دریافتنی صورت‌وضعیت کارکرد", AccountNature.ASSET),
        AccountDef("1250", "سپرده حسن انجام کار نزد کارفرما", AccountNature.ASSET),
        AccountDef("1260", "سپرده بیمه ماده ۳۸ نزد کارفرما", AccountNature.ASSET),
        AccountDef("1300", "اسناد دریافتنی (چک)", AccountNature.ASSET),
        AccountDef("1400", "مالیات ارزش افزوده ورودی (خرید)", AccountNature.ASSET),
        AccountDef("1450", "پیش‌پرداخت مالیات عملکرد (مکسوره کارفرما)", AccountNature.ASSET),
        AccountDef("1500", "تنخواه‌گردان کارشناسان", AccountNature.ASSET),
        AccountDef("1600", "وام پرسنلی دریافتنی", AccountNature.ASSET),
        AccountDef("1700", "دارایی‌های ثابت مشهود و تجهیزات", AccountNature.ASSET),
        AccountDef("1790", "استهلاک انباشته دارایی‌های ثابت", AccountNature.ASSET),
        AccountDef("2100", "بدهی به کارشناسان / مدرسین", AccountNature.LIABILITY),
        AccountDef("2120", "حقوق پرداختنی پرسنل", AccountNature.LIABILITY),
        AccountDef("2200", "حساب‌های پرداختنی تأمین‌کنندگان", AccountNature.LIABILITY),
        AccountDef("2250", "پرداختنی پیمانکاران جزء", AccountNature.LIABILITY),
        AccountDef("2260", "پیش‌دریافت پیمان‌ها", AccountNature.LIABILITY),
        AccountDef("2300", "مالیات بر ارزش افزوده فروش", AccountNature.LIABILITY),
        AccountDef("2310", "مالیات حقوق پرداختنی", AccountNature.LIABILITY),
        AccountDef("2320", "مالیات تکلیفی کسرشده پرداختنی (ماده ۸۶/۱۰۴)", AccountNature.LIABILITY),
        AccountDef("2400", "سایر کسورات قانونی و بیمه تکمیلی", AccountNature.LIABILITY),
        AccountDef("2410", "حق بیمه تأمین اجتماعی پرداختنی (۳۰٪)", AccountNature.LIABILITY),
        AccountDef("2420", "ذخیره سنوات و عیدی پرسنل", AccountNature.LIABILITY),
        AccountDef("2500", "اسناد پرداختنی", AccountNature.LIABILITY),
        AccountDef("3100", "سرمایه", AccountNature.EQUITY),
        AccountDef("3200", "برداشت شرکا", AccountNature.EQUITY),
        AccountDef("3300", "سود (زیان) انباشته", AccountNature.EQUITY),
        AccountDef("3400", "مانده افتتاحیه", AccountNature.EQUITY),
        AccountDef("4100", "درآمد خدمات بازرسی و ایمنی", AccountNature.REVENUE),
        AccountDef("4200", "درآمد دوره‌های آموزشی", AccountNature.REVENUE),
        AccountDef("4300", "درآمد عملیات پیمانکاری", AccountNature.REVENUE),
        AccountDef("5100", "کارمزد کارشناسان و حق‌التدریس", AccountNature.EXPENSE),
        AccountDef("5110", "حقوق و دستمزد و مزایای پرسنل", AccountNature.EXPENSE),
        AccountDef("5115", "هزینه عیدی، پاداش و سنوات پرسنل", AccountNature.EXPENSE),
        AccountDef("5120", "بیمه سهم کارفرما (۲۳٪)", AccountNature.EXPENSE),
        AccountDef("5150", "هزینه پیمانکاران جزء", AccountNature.EXPENSE),
        AccountDef("5200", "هزینه تجهیزات و کالیبراسیون", AccountNature.EXPENSE),
        AccountDef("5300", "هزینه‌های عمومی و برگزاری دوره", AccountNature.EXPENSE),
        AccountDef("5350", "هزینه جرائم پیمان و مالیات تکلیفی", AccountNature.EXPENSE),
        AccountDef("5400", "اجاره و آب‌وبرق", AccountNature.EXPENSE),
        AccountDef("5500", "حمل و ایاب‌ذهاب", AccountNature.EXPENSE),
        AccountDef("5600", "تبلیغات و بازاریابی", AccountNature.EXPENSE),
        AccountDef("5700", "هزینه استهلاک دارایی‌های ثابت", AccountNature.EXPENSE)
    )

    fun isBankAccountCode(code: String): Boolean {
        val clean = code.trim()
        return clean.startsWith("110") && clean.length == 4
    }

    fun accountName(code: String): String =
        chartOfAccounts.firstOrNull { it.code == code }?.name ?: when {
            isBankAccountCode(code) -> "حساب بانکی $code"
            else -> "حساب $code"
        }

    fun accountNature(code: String): AccountNature =
        chartOfAccounts.firstOrNull { it.code == code }?.nature ?: when {
            code.startsWith("1") -> AccountNature.ASSET
            code.startsWith("2") -> AccountNature.LIABILITY
            code.startsWith("3") -> AccountNature.EQUITY
            code.startsWith("4") -> AccountNature.REVENUE
            else -> AccountNature.EXPENSE
        }

    fun computeCommission(
        staff: StaffMember?,
        netAmount: Double,
        fieldExpenses: Double = 0.0,
        hoursWorked: Double = 0.0,
        studentCount: Int = 0,
        defaultCommPercent: Double = 25.0
    ): Double {
        if (staff == null) return kotlin.math.round(netAmount * defaultCommPercent / 100.0)
        return when (staff.commModeEnum()) {
            CommissionMode.PERCENT_GROSS -> kotlin.math.round(netAmount * staff.commissionRate / 100.0)
            CommissionMode.PERCENT_NET -> kotlin.math.round((netAmount - fieldExpenses).coerceAtLeast(0.0) * staff.commissionRate / 100.0)
            CommissionMode.FIXED -> staff.commissionRate
            CommissionMode.HOURLY -> kotlin.math.round(hoursWorked * staff.commissionRate)
            CommissionMode.PER_STUDENT -> kotlin.math.round(studentCount * staff.commissionRate)
            CommissionMode.NONE -> 0.0
        }
    }

    /**
     * Expanded facility / usage-type filter choices per service code.
     * Strict filtering displays only items matching the selected usage key unless "نمایش همه بخش‌ها" is enabled.
     */
    fun filterOptionsForService(serviceCode: String): List<Pair<String, String>> = when (serviceCode) {
        "earthing" -> listOf(
            "" to "همه بخش‌ها",
            "hosp" to "بیمارستان، اتاق عمل و مراکز درمانی",
            "proc" to "پتروشیمی، پالایشگاه و مناطق Ex",
            "term" to "اسکله، پایانه نفتی و عملیات دریایی (ISGOTT)",
            "ind" to "کارخانه، سوله و واحدهای صنعتی",
            "pwr" to "نیروگاه، پست برق و سوئیچ‌یارد (HV/MV)",
            "com" to "ساختمان اداری، تجاری و مجتمع‌ها",
            "res" to "ساختمان مسکونی و شارژر خودروی برقی (EV)",
            "datacenter" to "دیتاسنتر، مخابرات و اتاق سرور",
            "fuel" to "جایگاه سوخت، CNG و مخازن سوخت",
            "pool" to "استخر، محیط مرطوب و کشاورزی",
            "temp" to "کارگاه موقت، پیمانکاری و جوشکاری",
            "mine" to "معدن، صنایع معدنی و ماشین‌آلات سیار (ECM/NER)",
            "single" to "تک‌تجهیز (مخزن / جرثقیل / ژنراتور / تابلو)"
        )
        "fire" -> listOf(
            "" to "همه بخش‌ها",
            "alarm" to "سیستم اعلام حریق و دتکتورها",
            "sprinkler" to "اطفاء آبی، اسپرینکلر، رایزر و پمپ‌خانه",
            "extinguisher" to "خاموش‌کننده‌های دستی و چرخ‌دار",
            "gaseous" to "اطفاء اتوماتیک گازی (FM200 / CO2 / IG)",
            "escape" to "راه‌های خروج، درب فرار و کنترل دود",
            "warehouse" to "انبارهای صنعتی و مواد قابل اشتعال",
            "foam" to "سیستم اطفاء فوم، مانیتور و تانک‌فارم",
            "kitchen_hood" to "هود آشپزخانه صنعتی و اطفاء شیمیایی"
        )
        "lifting" -> listOf(
            "" to "همه بخش‌ها",
            "overhead" to "جرثقیل سقفی، دروازه‌ای و نیم‌دروازه‌ای",
            "jib" to "جرثقیل بازویی، ستونی و مونوریل",
            "mobile" to "جرثقیل موبایل و ماشینی",
            "tower" to "تاورکرین (جرثقیل برجی)",
            "forklift" to "لیفتراک، ریچتراک و استکر",
            "hoist" to "بالابر کارگاهی، وینچ و پلتفرم بالابر",
            "telehandler" to "تله‌هندلر و بالابر تلسکوپی",
            "slings" to "ادوات باربرداری، اسلینگ، شگل و اسپردر"
        )
        "elevator" -> listOf(
            "" to "همه بخش‌ها",
            "traction_periodic" to "آسانسور کششی موجود — بازرسی ادواری (پیوست ث INSO 6303-1)",
            "traction" to "آسانسور کششی با موتورخانه — بازرسی اولیه (INSO 6303-20 / 6303-50)",
            "mrl_periodic" to "آسانسور MRL موجود — بازرسی ادواری (پیوست ث INSO 6303-1)",
            "mrl" to "آسانسور کششی بدون موتورخانه MRL — بازرسی اولیه (INSO 6303-20)",
            "hydraulic_periodic" to "آسانسور هیدرولیک موجود — بازرسی ادواری (پیوست ث INSO 6303-2)",
            "hydraulic" to "آسانسور هیدرولیک — بازرسی اولیه (INSO 6303-2 / 6303-20)",
            "cargo_periodic" to "آسانسور باربر و کارگاهی موجود — بازرسی ادواری (پیوست ث ۶۳۰۳-۱ / ۱۲۹۶۱)",
            "cargo" to "آسانسور باربر و کارگاهی — بازرسی اولیه (INSO 6303-20 / 12961)",
            "escalator_periodic" to "پله‌برقی و پیاده‌رو متحرک موجود — بازرسی ادواری (INSO 13836-2 / 22517)",
            "escalator" to "پله‌برقی و پیاده‌رو متحرک — بازرسی اولیه (INSO 13836-1)",
            "dumbwaiter_periodic" to "غذابر و هم‌سطح‌ساز موجود — بازرسی ادواری (پیوست ث INSO 6303-3)",
            "dumbwaiter" to "بالابر کوچک‌بر، غذابر و هم‌سطح‌ساز — بازرسی اولیه (INSO 6303-3 / EN 1570-1)"
        )
        "pressure" -> listOf(
            "" to "همه بخش‌ها",
            "air_vessel" to "مخزن هوای فشرده و رسیور کمپرسور",
            "steam_boiler" to "دیگ بخار و ظروف تحت فشار حرارتی",
            "autoclave" to "اتوکلاو بیمارستانی، آزمایشگاهی و صنعتی",
            "lpg_cryo" to "مخازن LPG، آمونیاک و کرایوژنیک",
            "storage_tank" to "مخازن ذخیره اتمسفریک و روزمینی",
            "heat_exchanger" to "مبدل حرارتی پوسته-لوله و ظروف فرآیندی"
        )
        "boilerroom" -> listOf(
            "" to "همه بخش‌ها",
            "steam" to "دیگ بخار و تجهیزات بخار",
            "hot_water" to "دیگ آبگرم و گرمایش مرکزی",
            "chiller" to "چیلر جذبی/تراکمی، برج خنک‌کن و هواساز",
            "gas_train" to "ایستگاه، قطار گاز و ایمنی مشعل",
            "pump_piping" to "پمپ‌خانه، کلکتور، منبع انبساط و عایق‌کاری"
        )
        "electrical" -> listOf(
            "" to "همه بخش‌ها",
            "lv" to "تابلوهای توزیع، فرمان و خازنی (LV)",
            "mv" to "پست، ترانسفورماتور و سلول فشار متوسط (MV)",
            "gen" to "دیزل‌ژنراتور، ATS و اتاق باتری UPS",
            "ex_elec" to "تأسیسات برقی ضدانفجار (Ex) و LOTO",
            "solar" to "نیروگاه خورشیدی، اینورتر و DC",
            "mcc_vfd" to "تابلوهای کنترل موتور (MCC) و درایو VFD"
        )
        "workatheight" -> listOf(
            "" to "همه بخش‌ها",
            "scaffold" to "داربست فلزی و جایگاه کار",
            "lifeline" to "لایف‌لاین افقی/عمودی و هارنس",
            "cradle" to "کلایمر و سبد نفر معلق",
            "rope" to "کار با طناب و راپل صنعتی (Rope Access)",
            "ladder" to "نردبان، استپ‌لدر و بازشوهای ارتفاع",
            "mewp" to "بالابر نفربر متحرک (MEWP / آکاردئونی / بوم‌لیفت)"
        )
        else -> emptyList()
    }

    fun inspectionServiceCodes(): Set<String> = setOf(
        "earthing", "fire", "lifting", "elevator", "pressure", "boilerroom", "electrical", "workatheight"
    )

    fun usageGuidanceFor(serviceCode: String, usageKey: String): String {
        val k = usageKey.trim()
        if (k.isBlank()) {
            return when (serviceCode) {
                "earthing" -> "نمایش همه حوزه‌های ارتینگ (۱۳ کاربری استاندارد: درمانی، پتروشیمی، اسکله، صنعتی، نیروگاه، تجاری، مسکونی، دیتاسنتر، سوخت، استخر، کارگاهی، معدن، تک‌تجهیز)."
                "fire" -> "نمایش کامل سامانه اعلام و اطفای حریق، راه‌های خروج، انبار، فوم و هود آشپزخانه (NFPA / مبحث ۳)."
                "lifting" -> "نمایش کامل تجهیزات باربرداری، جرثقیل‌ها، لیفتراک، تاورکرین، تله‌هندلر و ادوات اسلینگ."
                "elevator" -> "نمایش کامل آسانسورهای کششی، MRL، هیدرولیک، باربر/کارگاهی، پله‌برقی و بالابر کوچک‌بر مطابق آخرین ویرایش استانداردهای ملی ایران (INSO 6303-20 / 6303-50 / 13836-1 / 22517 / مبحث ۱۵)."
                "pressure" -> "نمایش کامل ظروف تحت فشار، دیگ بخار، اتوکلاو، LPG/کرایوژنیک، مخازن ذخیره و مبدل حرارتی (ASME VIII / API)."
                "boilerroom" -> "نمایش کامل موتورخانه: دیگ بخار، آبگرم، چیلر/برج خنک‌کن، قطار گاز و پمپ‌خانه."
                "electrical" -> "نمایش کامل ایمنی برق: تابلو LV، پست MV، ژنراتور/UPS، ضدانفجار Ex، خورشیدی DC و MCC/VFD."
                "workatheight" -> "نمایش کامل کار در ارتفاع: داربست، لایف‌لاین، کلایمر، راپل، نردبان و بالابر نفربر MEWP."
                else -> ""
            }
        }
        return when ("$serviceCode:$k") {
            "earthing:hosp" -> "IEC 60364-7-710: الزام IT پزشکی (مانیتور عایق ≥ ۵۰kΩ)، هم‌بندی اضافی ≤ ۰.۲Ω و مقاومت ارت تمیز ≤ ۲Ω."
            "earthing:proc" -> "IEC 60079 / NFPA 77: پایش هم‌بندی استاتیک ≤ ۱۰Ω، عایق حفاظت کاتدی، ارت ابزار دقیق IS و صاعقه‌گیر ≤ ۱۰Ω."
            "earthing:term" -> "ISGOTT / NFPA 77: هم‌بندی بازوی بارگیری و تانکر ≤ ۱۰Ω، تست مرز عایقی فلنج اسکله و صاعقه‌گیر ≤ ۱۰Ω."
            "earthing:ind" -> "IEEE 80 / IEC 60364: ارت اصلی ≤ ۵Ω، هم‌بندی اسکلت/ریل جرثقیل ≤ ۰.۱Ω، امپدانس حلقه خطا و تست RCD."
            "earthing:pwr" -> "IEEE 80 / IEC 62271: مش ارت پست ≤ ۱Ω، سنجش ولتاژ گام و تماس، برق‌گیر ≤ ۱۰Ω و NER ترانس."
            "earthing:com" -> "مبحث ۱۳ / IEC 60364: ارت تمیز ≤ ۲Ω، هم‌بندی لوله گاز ≤ ۰.۲Ω، تفاوت N-PE ≤ ۲V و تست RCD ≤ ۳۰mA."
            "earthing:res" -> "مبحث ۱۳ / IEC 61851: ارت اصلی ≤ ۵Ω، هم‌بندی گاز/لوله آب و تست RCD نوع B برای شارژر خودروی برقی."
            "earthing:datacenter" -> "TIA-942 / IEEE 1100: ارت تمیز و شبکه SRG کف کاذب ≤ ۰.۱Ω/۲Ω و پایش اعوجاج و جریان نول."
            "earthing:fuel" -> "NFPA 30 / مبحث ۱۳: ارت مخازن و دیسپنسر ≤ ۱۰Ω، هم‌بندی تانکر سوخت‌گیری و RCD حفاظتی."
            "earthing:pool" -> "IEC 60364-7-702: هم‌بندی نردبان و پمپ ≤ ۰.۰۵Ω، ولتاژ تماس مجاز ≤ ۱۲V و RCD فوق‌سریع."
            "earthing:temp" -> "OSHA 1926.404 / مبحث ۱۳: ارت کارگاهی ≤ ۱۰Ω، هم‌بندی اسکلت/داربست/ژنراتور و تست ۱۰۰٪ RCD."
            "earthing:mine" -> "IEEE 80 / IEC 60364: مش پست معدنی ≤ ۱Ω، پایش NER سیار، ولتاژ گام/تماس و هم‌بندی تجهیزات."
            "earthing:single" -> "IEC 60364 / NFPA 77: ارت اختصاصی تجهیز ≤ ۱۰Ω، تداوم هم‌بندی بدنه ≤ ۰.۱Ω و تست عایقی ۵۰۰/۱۰۰۰V."

            "fire:alarm" -> "NFPA 72 / BS 5839: تست دود/حرارت/شعله، ولتاژ باتری رزرو ≥ ۲۴V و آژیر حداقل ۷۵dB در فضای کار."
            "fire:sprinkler" -> "NFPA 13 / NFPA 20 / مبحث ۳: فشار استندبای پمپ، عملکرد فلو/تمپرسوئیچ و فشار تست نازل انتهایی."
            "fire:extinguisher" -> "NFPA 10 / ISIRI 869: پلمب، فشار گیج در ناحیه سبز، تاریخ شارژ/تست هیدرواستاتیک و دسترسی ≤ ۲۳متر."
            "fire:gaseous" -> "NFPA 2001 / ISO 14520: تایمر تاخیر تخلیه، آب‌بندی اتاق (Door Fan)، آژیر تخلیه و فشار سیلندرها."
            "fire:escape" -> "NFPA 101 / مبحث ۳: فشار مثبت پله فرار (۱۲-۵۰ Pa)، روشنایی اضطراری ≥ ۱۰ Lux و بازشدن روان آنتی‌پنیک."
            "fire:warehouse" -> "NFPA 30 / 13: فاصله سر اسپرینکلر از پالت ≥ ۴۵cm، ایمنی قفسه‌بندی و کپسول متناسب با کلاس بار حریق."
            "fire:foam" -> "NFPA 11 / 16: درصد اختلاط فوم (۳٪/۶٪)، فشار مانیتور تانک‌فارم و سلامت پمپ پروپورشنر."
            "fire:kitchen_hood" -> "NFPA 17A / UL 300: نازل شیمیایی تر، کلید دستی تحریک خروج و قطع خودکار شیر گاز/برق هود."

            "lifting:overhead" -> "CMAA 70 / ISIRI 11103: تست بار ۱۲۵٪، خیز تیر ≤ L/750، کلید حد بالا و ریل/بافر انتهایی."
            "lifting:jib" -> "EN 13001 / ASME B30.11: استحکام انکر ستون، ترمز گردش، لیمیت سوئیچ و سلامت قلاب."
            "lifting:mobile" -> "ASME B30.5 / EN 13000: تست LMI/کابین، صفحات زیرجک (Outriggers)، شیب‌سنج و لقی برینگ چرخش."
            "lifting:tower" -> "EN 14439 / ASME B30.3: آنمومتر، شاغولی دکل، لیمیت بار/ممان و استحکام پایه‌بتنی/وزنه تعادل."
            "lifting:forklift" -> "ANSI B56.1 / ISO 3691: فرسایش شاخک ≤ ۱۰٪ ضخامت، فلوچک نشتی جک، ترمز دستی شیب و کپسول."
            "lifting:hoist" -> "EN 1495 / ASME B30.16: تست ترمز الکترومغناطیسی، قفل سقوط بار/سبد و اورلود مکانیکی."
            "lifting:telehandler" -> "EN 1459 / ANSI B56.6: نمودار بار در اکستنشن بوم، لودممان اندیکاتور (LLMI) و تراز شاسی."
            "lifting:slings" -> "EN 13414 / ASME B30.9: شمارش سیم‌های بریده (< ۱۰٪ در ۶d)، زنجیر بدون کشیدگی ≤ ۵٪ و زاویه ایمن شاخه‌ها."

            "elevator:traction" -> "بازرسی اولیه INSO 6303-20 / 6303-50 و مبحث ۱۵: پاراشوت با بار/تریپ، گاورنر، UCM، ACOP، فضای پناه بالاسری و چاهک، تست کشش ۱۲۵٪ و موتورخانه."
            "elevator:traction_periodic" -> "بازرسی ادواری آسانسور کششی موجود (پیوست ث INSO 6303-1): پاراشوت و گاورنر در سرعت بازرسی با کابین خالی، تست کشش خالی، سایش شیار فلکه/کفشک و انطباق پرونده فنی."
            "elevator:mrl" -> "بازرسی اولیه INSO 6303-20 (MRL): ترمز دوقلوی گیرلس، UCM، ACOP، فضای پناه چاه، گاورنر ریموت، تابلو نجات بیرون چاه و UPS."
            "elevator:mrl_periodic" -> "بازرسی ادواری MRL موجود (پیوست ث INSO 6303-1): عملکرد دوگانه ترمز، UPS/ARD، تست کشش و پاراشوت کابین خالی، گاورنر ریموت و فن درایو."
            "elevator:hydraulic" -> "بازرسی اولیه INSO 6303-2 / 6303-20: شیر ترکیدگی لوله، نزول دستی، افت ≤ ۱۰mm، دمای روغن ≤ ۷۰°C، فضای پناه و ضدلغزش."
            "elevator:hydraulic_periodic" -> "بازرسی ادواری هیدرولیک موجود (پیوست ث INSO 6303-2): سلامت پلمب شیر ترکیدگی و اطمینان ۱۴۰٪، تست نشتی جک/شیر یک‌طرفه، خزش ۱۰ دقیقه و نزول دستی."
            "elevator:cargo" -> "بازرسی اولیه INSO 6303-20 / INSO 12961: استحکام ریل و دکل، مهاربندی، اضافه بار ۱۱۰٪، تست افت سقوط، قفل درب و فضای پناه."
            "elevator:cargo_periodic" -> "بازرسی ادواری باربر و کارگاهی موجود (پیوست ث INSO 6303-1 / 12961): پاراشوت و گاورنر خالی، سایش ریل/دنده، لقی کفشک، قفل درب و مهاربندی."
            "elevator:escalator" -> "بازرسی اولیه INSO 13836-1 (EN 115-1): زاویه شیب ≤ ۳۰°، سرعت ≤ ۰.۷۵ m/s، شانه و دامنه ≤ ۴mm، ترمز با بار و سنسور پله/هندریل."
            "elevator:escalator_periodic" -> "بازرسی ادواری پله‌برقی موجود (INSO 13836-2 / INSO 22517): آزمون ترمز اصلی و کمکی، سایش زنجیر پله، دندانه‌های شانه، دامنه ≤ ۴mm و توقف اضطراری."
            "elevator:dumbwaiter" -> "بازرسی اولیه INSO 6303-3 / EN 1570-1: ممانعت ورود نفر (ارتفاع ≤ ۱.۲m، مساحت ≤ ۱.۰m²)، اینترلاک درب، شل‌شدگی کشش و پایه داک‌لولر."
            "elevator:dumbwaiter_periodic" -> "بازرسی ادواری غذابر و هم‌سطح‌ساز موجود (پیوست ث INSO 6303-3): اینترلاک و قفل درب طبقات، سایش تسمه/زنجیر و سوئیچ شل‌شدگی، شیر ترکیدگی و پایه تعمیرات."

            "pressure:air_vessel" -> "ASME VIII / API 510: ضخامت‌سنجی التراسونیک (NDT)، شیر اطمینان پلمب‌دار، تله آبگیر اتوماتیک و تست هیدرو/پنوماتیک."
            "pressure:steam_boiler" -> "ASME I / ISIRI 7911: کنترلر کم‌آبی دوتایی (LWCO)، شیشه آب‌نما، سختی آب، PSV بخار و ایمنی مشعل."
            "pressure:autoclave" -> "EN 285 / ASME VIII: اینترلاک قفل درب تحت فشار، کالیبراسیون سنسور دما/فشار و سوپاپ اطمینان بخار."
            "pressure:lpg_cryo" -> "API 510 / NFPA 58: ارت هم‌بندی، دتکتور نشت گاز، شیر قطع اضطراری (ESV)، فاصله حریم و تست ژاکت/عایق."
            "pressure:storage_tank" -> "API 650 / 653: ضخامت‌سنجی بدنه و سقف، دریچه تنفس (Breather Valve)، دایک مهار نشت و ارت مخزن."
            "pressure:heat_exchanger" -> "TEMA / API 510: تست نشتی تیوب‌شیت، شیر اطمینان سمت سرد/گرم، گیج اختلاف فشار و عایق ایمنی."

            "boilerroom:steam" -> "ASME I / ISIRI 7911: کنترل دوگانه LWCO، پلمب PSV بدون شیر زیرین، آنالیز دودکش و آب تغذیه."
            "boilerroom:hot_water" -> "ASME IV / مبحث ۱۴: ترموستات حدی ≤ ۹۵°C، فشار منبع انبساط، Flow Switch و شیر اطمینان آبگرم."
            "boilerroom:chiller" -> "ASHRAE 15 / 188: تست Flow Switch، کنترل لژیونلا برج خنک‌کن، خلأ جذبی یا نشت‌یاب مبرد."
            "boilerroom:gas_train" -> "NFPA 85 / مبحث ۱۷: شیر برقی دوگانه، پرشرسوئیچ مین/ماکس گاز، دتکتور گاز ۲۰٪ LEL و فتوسل."
            "boilerroom:pump_piping" -> "مبحث ۱۴ و ۱۶: حفاظ کوپلینگ پمپ، کدبندی کلکتور، عایق حرارتی کامل، گیج مکش/دهش و ارت شاسی."

            "electrical:lv" -> "IEC 61439 / NFPA 70E: ترموگرافی شین و کلیدها (≤ ۷۰°C / ΔT ≤ ۱۵°C)، IP2X، کف‌پوش عایق و تست RCD."
            "electrical:mv" -> "IEC 62271 / 60076: اینترلاک سلول MV، BDV روغن ترانس ≥ ۴۰kV، گاز SF6، تست رله ۵۰/۵۱ و تجهیزات ایمنی HV."
            "electrical:gen" -> "NFPA 110 / 37: اینترلاک تابلو ATS، شاسی توقف اضطراری بیرون اتاق، سینی نشت سوخت و تهویه باتری."
            "electrical:ex_elec" -> "IEC 60079-14/17: گواهی ATEX، گلندهای Ex، فاصله گپ شعله‌گیر Ex d ≤ ۰.۱۵mm و قفل‌گذاری LOTO."
            "electrical:solar" -> "IEC 62446 / 62548: مقاومت عایقی استرینگ DC، ارت سازه/فریم، سوئیچ قطع اضطراری بام و حفاظت ضدجزیره‌ای."
            "electrical:mcc_vfd" -> "IEC 61800 / 61439: اینترلاک درب کشو MCC، اتصال ۳۶۰° شیلد کابل VFD، دمای هیت‌سینک و مدار STO."

            "workatheight:scaffold" -> "EN 12811 / OSHA 1926.451: نرده ۱۰۰cm، قرنیز ۱۵cm، مهار سازه ≤ ۴m، دیواره لوله ۳.۲mm و Scafftag."
            "workatheight:lifeline" -> "EN 795 / ANSI Z359: مقاومت انکر ≥ ۲۲kN، محاسبه فضای آزاد سقوط ≥ ۴m و سلامت هارنس/لنیارد دوگانه."
            "workatheight:cradle" -> "EN 1808: سیم‌بکسل ایمنی مستقل، ترمز ضدسقوط، تراز سبد ≤ ۳°، قفل وزنه تعادل بام و نزول دستی."
            "workatheight:rope" -> "ISO 22846 / IRATA: سیستم دوطنابی مجزا، محافظ لبه تیز، ابزار فرود اتوماتیک، گواهی تکنسین و کیت نجات."
            "workatheight:ladder" -> "EN 131 / OSHA 1926.1053: نسبت ۴:۱ (زاویه ۷۵°)، تداوم ۱ متر بالای سکو، سبد ایمنی و نردبان عایق برق."
            "workatheight:mewp" -> "EN 280 / ANSI A92: تست Pothole Protection، سنسور شیب/اضافه‌بار، کنترل زمینی و هارنس کوتاه در سبد."
            else -> ""
        }
    }

    /**
     * Checks whether a persisted Firestore inspection template is missing expanded
     * specs, usage-type tests, or filtered checklist sections compared to built-in defaults.
     */
    fun inspectionServiceIsOutdated(existing: ServiceTemplate, standard: ServiceTemplate): Boolean {
        if (existing.code !in inspectionServiceCodes()) return false

        val existingSpecsByKey = existing.specFields.associateBy { it.key.trim() }
        if (standard.specFields.any { stdField ->
                val cur = existingSpecsByKey[stdField.key.trim()]
                cur == null ||
                    (stdField.options.isNotEmpty() && cur.options.size < stdField.options.size) ||
                    (stdField.fieldType != "text" && cur.fieldType == "text")
            }
        ) return true

        val existingTestsByLabel = existing.tests.associateBy { it.label.trim() }
        if (standard.tests.any { stdTest ->
                val cur = existingTestsByLabel[stdTest.label.trim()]
                cur == null ||
                    (stdTest.equipTypeFilter.isNotBlank() && cur.equipTypeFilter.isBlank()) ||
                    (stdTest.equipTypeFilter.contains(",") && !cur.equipTypeFilter.contains(",") &&
                        stdTest.equipTypeFilter != cur.equipTypeFilter)
            }
        ) return true

        val existingFilters = existing.sections.map { it.equipTypeFilter.trim() }.toSet()
        val stdFilters = standard.sections.map { it.equipTypeFilter.trim() }.toSet()
        if (!existingFilters.containsAll(stdFilters)) return true

        val existingItemCodes = existing.sections.flatMap { sec -> sec.items.map { it.code.trim() } }.toSet()
        val stdItemCodes = standard.sections.flatMap { sec -> sec.items.map { it.code.trim() } }.toSet()
        if (!existingItemCodes.containsAll(stdItemCodes)) return true

        return false
    }

    /**
     * Produces an always-complete runtime ServiceTemplate for standard inspection services
     * while preserving workspace IDs, user-edited names/tariffs, and any custom fields,
     * tests, or checklist items added in the Form Builder. Leaves "training" & custom codes untouched.
     */
    fun resolveEffectiveService(
        existing: ServiceTemplate?,
        serviceCode: String,
        workspaceId: String = "",
        uid: String = ""
    ): ServiceTemplate? {
        val code = serviceCode.trim()
        if (code !in inspectionServiceCodes()) return existing
        val resolvedWsId = existing?.workspaceId?.ifBlank { workspaceId } ?: workspaceId
        val resolvedUid = existing?.createdByUid?.ifBlank { uid } ?: uid
        val std = defaultServices(resolvedWsId, resolvedUid).firstOrNull { it.code == code }
            ?: return existing
        if (existing == null) return std

        val stdSpecKeys = std.specFields.map { it.key.trim() }.toSet()
        val extraCustomSpecs = existing.specFields
            .filter { it.key.trim() !in stdSpecKeys }
            .distinctBy { it.key.trim() }
        val mergedSpecFields = std.specFields + extraCustomSpecs

        fun normTestLabel(raw: String): String =
            raw.trim().replace('ي', 'ی').replace('ك', 'ک').replace(Regex("\\s+"), " ")

        val stdTestLabels = std.tests.map { normTestLabel(it.label) }.toSet()
        val extraCustomTests = existing.tests
            .filter { normTestLabel(it.label) !in stdTestLabels }
            .distinctBy { normTestLabel(it.label) }
        val mergedTests = std.tests + extraCustomTests

        val stdItemCodes = std.sections.flatMap { sec -> sec.items.map { it.code.trim() } }.toSet()
        val stdItemTexts = std.sections.flatMap { sec -> sec.items.map { normTestLabel(it.text) } }.toSet()
        val customChecklistItems = existing.sections
            .flatMap { it.items }
            .filter { item ->
                val c = item.code.trim()
                val t = normTestLabel(item.text)
                c.isNotBlank() && c !in stdItemCodes && t !in stdItemTexts
            }
            .distinctBy { it.code.trim() }

        val mergedSections = if (customChecklistItems.isNotEmpty() && std.sections.size < 99) {
            std.sections + ChecklistSectionDef(
                title = "موارد تکمیلی سفارشی",
                equipTypeFilter = "",
                items = customChecklistItems
            )
        } else {
            std.sections
        }

        return existing.copy(
            id = existing.id.ifBlank { "svc_$code" },
            workspaceId = resolvedWsId,
            memberUids = existing.memberUids.ifEmpty { listOf(resolvedUid).filter { it.isNotBlank() } },
            createdByUid = resolvedUid,
            code = code,
            name = existing.name.ifBlank { std.name },
            category = existing.category.ifBlank { std.category },
            reportTitle = existing.reportTitle.ifBlank { std.reportTitle },
            subItems = existing.subItems.ifEmpty { std.subItems },
            specFields = mergedSpecFields,
            tests = mergedTests,
            sections = mergedSections
        )
    }

    /**
     * Merges live workspace services with full built-in defaults for all 8 inspection services
     * so old Firestore docs, offline caches, or Form-Builder-edited tariffs NEVER hide expanded
     * specs, tests, usage types, or filtered checklists. Leaves "training" and custom services untouched.
     */
    fun mergeWithInspectionDefaults(
        services: List<ServiceTemplate>,
        workspaceId: String = "",
        uid: String = ""
    ): List<ServiceTemplate> {
        val inspectionCodes = inspectionServiceCodes()
        val defaults = defaultServices(workspaceId, uid)
        val bestByCode = services
            .groupBy { it.code.trim() }
            .mapValues { (code, group) ->
                group.firstOrNull { it.id == "svc_$code" }
                    ?: group.maxByOrNull { it.sections.sumOf { s -> s.items.size } + it.tests.size + it.specFields.size }
            }

        val mergedStandard = defaults.map { std ->
            val existing = bestByCode[std.code]
            if (std.code in inspectionCodes) {
                resolveEffectiveService(existing, std.code, workspaceId, uid) ?: std
            } else {
                existing ?: std
            }
        }
        val standardCodes = defaults.map { it.code }.toSet()
        val extraServices = services.filter { it.code.trim() !in standardCodes }
        return mergedStandard + extraServices
    }

    private fun normFaText(raw: String): String =
        raw.trim().replace('ي', 'ی').replace('ك', 'ک').replace(Regex("\\s+"), " ")

    fun standardPresetForElevatorFilter(filterKey: String): String = when (filterKey.trim().lowercase()) {
        "traction_periodic", "mrl_periodic" -> "INSO 6303-1 (پیوست ث — آسانسورهای کششی موجود)"
        "traction", "mrl" -> "INSO 6303-20 / 6303-50"
        "hydraulic_periodic" -> "INSO 6303-2 (پیوست ث — هیدرولیک موجود)"
        "hydraulic" -> "INSO 6303-2 / 6303-20"
        "cargo_periodic" -> "INSO 6303-1 (پیوست ث) / INSO 12961"
        "cargo" -> "INSO 6303-20 / INSO 12961"
        "escalator_periodic" -> "INSO 13836-2 / INSO 22517 (پله‌برقی موجود)"
        "escalator" -> "INSO 13836-1 (پله‌برقی — بازرسی اولیه)"
        "dumbwaiter_periodic" -> "INSO 6303-3 (پیوست ث — غذابر موجود)"
        "dumbwaiter" -> "INSO 6303-3 / EN 1570-1 (غذابر)"
        else -> ""
    }

    private val ELEV_AUTO_STANDARD_PRESETS = setOf(
        "",
        "INSO 6303-20 / 6303-50",
        "INSO 6303-1 (پیوست ث — آسانسورهای کششی موجود)",
        "INSO 6303-1 (آسانسورهای موجود)",
        "INSO 6303-2 / 6303-20",
        "INSO 6303-2 (پیوست ث — هیدرولیک موجود)",
        "INSO 6303-2 (هیدرولیک)",
        "INSO 6303-1 (پیوست ث) / INSO 12961",
        "INSO 6303-20 / INSO 12961",
        "INSO 12961 / EN 12159 (بالابر کارگاهی)",
        "INSO 13836-1 (پله‌برقی — بازرسی اولیه)",
        "INSO 13836-2 / INSO 22517 (پله‌برقی موجود)",
        "INSO 13836-1 / INSO 22517 (پله‌برقی)",
        "INSO 6303-3 / EN 1570-1 (غذابر)",
        "INSO 6303-3 (پیوست ث — غذابر موجود)",
        "INSO 6303-3 (غذابر)"
    )

    fun isAutoElevatorStandardPreset(value: String): Boolean =
        normFaText(value) in ELEV_AUTO_STANDARD_PRESETS

    fun resolveElevatorFilterForSpecs(
        currentFilter: String,
        equipmentType: String,
        inspectionKind: String
    ): String {
        val cur = currentFilter.trim().lowercase()
        val eq = normFaText(equipmentType)
        val kind = normFaText(inspectionKind)

        val base = when {
            eq.contains("کششی") && (eq.contains("MRL") || eq.contains("mrl") || eq.contains("بدون موتورخانه")) -> "mrl"
            eq.contains("کششی") -> "traction"
            eq.contains("هیدرولیک") -> "hydraulic"
            eq.contains("باربر") || eq.contains("کارگاهی") -> "cargo"
            eq.contains("پله") || eq.contains("پیاده") -> "escalator"
            eq.contains("غذابر") || eq.contains("کوچک") || eq.contains("هم‌سطح") || eq.contains("هم سطح") -> "dumbwaiter"
            cur.isNotBlank() -> cur.removeSuffix("_periodic")
            else -> ""
        }
        if (base.isBlank()) return currentFilter

        val isPeriodic = when {
            kind.contains("ادواری") || kind.contains("موجود") || kind.contains("تعمیرات") || kind.contains("حادثه") -> true
            kind.contains("اولیه") || kind.contains("تأییدیه") || kind.contains("تاییدیه") -> false
            else -> cur.endsWith("_periodic")
        }
        return if (isPeriodic) "${base}_periodic" else base
    }

    fun syncElevatorSpecsForFilter(
        filterKey: String,
        currentSpecs: Map<String, String>
    ): Map<String, String> {
        val clean = filterKey.trim().lowercase()
        val updated = currentSpecs.toMutableMap()
        if (clean.isBlank()) return updated

        val isPeriodic = clean.endsWith("_periodic")
        val base = clean.removeSuffix("_periodic")
        val mappedEquipment = when (base) {
            "traction" -> "آسانسور کششی (با موتورخانه)"
            "mrl" -> "آسانسور کششی MRL"
            "hydraulic" -> "آسانسور هیدرولیک"
            "cargo" -> "آسانسور باربر / کارگاهی"
            "escalator" -> "پله‌برقی / پیاده‌رو متحرک"
            "dumbwaiter" -> "بالابر کوچک‌بر / هم‌سطح‌ساز"
            else -> ""
        }
        if (mappedEquipment.isNotBlank()) {
            updated["equipmentType"] = mappedEquipment
        }

        val curKind = normFaText(updated["inspectionKind"].orEmpty())
        val curKindIsPeriodic = curKind.contains("ادواری") || curKind.contains("موجود") || curKind.contains("تعمیرات") || curKind.contains("حادثه")
        if (isPeriodic) {
            if (!curKindIsPeriodic) {
                updated["inspectionKind"] = "بازرسی ادواری سالانه"
            }
        } else {
            updated["inspectionKind"] = "بازرسی اولیه (تأییدیه استاندارد)"
        }

        val stdPreset = standardPresetForElevatorFilter(clean)
        if (stdPreset.isNotBlank() && isAutoElevatorStandardPreset(updated["appliedStandard"].orEmpty())) {
            updated["appliedStandard"] = stdPreset
        }
        return updated
    }

    private const val EARTH_ALL = "hosp,proc,term,ind,pwr,com,res,datacenter,fuel,pool,temp,mine,single"
    private const val EARTH_BUILDING = "hosp,proc,term,ind,pwr,com,res,datacenter,fuel,pool,temp,mine"
    private const val FIRE_ALL = "alarm,sprinkler,extinguisher,gaseous,escape,warehouse,foam,kitchen_hood"
    private const val LIFT_ALL = "overhead,jib,mobile,tower,forklift,hoist,telehandler,slings"
    private const val ELEV_ALL = "traction,traction_periodic,mrl,mrl_periodic,hydraulic,hydraulic_periodic,cargo,cargo_periodic,escalator,escalator_periodic,dumbwaiter,dumbwaiter_periodic"
    private const val ELEV_TRAC_ALL = "traction,traction_periodic"
    private const val ELEV_MRL_ALL = "mrl,mrl_periodic"
    private const val ELEV_TRAC_MRL_ALL = "traction,traction_periodic,mrl,mrl_periodic"
    private const val ELEV_TRAC_MRL_INIT = "traction,mrl"
    private const val ELEV_TRAC_MRL_PERIODIC = "traction_periodic,mrl_periodic"
    private const val ELEV_HYD_ALL = "hydraulic,hydraulic_periodic"
    private const val ELEV_CARGO_ALL = "cargo,cargo_periodic"
    private const val ELEV_ESC_ALL = "escalator,escalator_periodic"
    private const val ELEV_DUMB_ALL = "dumbwaiter,dumbwaiter_periodic"
    private const val ELEV_CAR_INIT = "traction,mrl,hydraulic,cargo"
    private const val ELEV_CAR_ALL = "traction,traction_periodic,mrl,mrl_periodic,hydraulic,hydraulic_periodic,cargo,cargo_periodic"
    private const val ELEV_CAR_WITH_DUMB = "traction,traction_periodic,mrl,mrl_periodic,hydraulic,hydraulic_periodic,cargo,cargo_periodic,dumbwaiter,dumbwaiter_periodic"
    private const val ELEV_ROPE_ALL = "traction,traction_periodic,mrl,mrl_periodic,cargo,cargo_periodic"
    private const val ELEV_ROPE_INIT = "traction,mrl,cargo"
    private const val ELEV_PERIODIC_CAR = "traction_periodic,mrl_periodic,hydraulic_periodic,cargo_periodic"
    private const val PRESS_ALL = "air_vessel,steam_boiler,autoclave,lpg_cryo,storage_tank,heat_exchanger"
    private const val BOILER_ALL = "steam,hot_water,chiller,gas_train,pump_piping"
    private const val ELEC_ALL = "lv,mv,gen,ex_elec,solar,mcc_vfd"
    private const val WAH_ALL = "scaffold,lifeline,cradle,rope,ladder,mewp"

    fun defaultServices(workspaceId: String, uid: String): List<ServiceTemplate> = listOf(
        // ==================== 1. EARTHING & LIGHTNING ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "earthing",
            name = "ارتینگ و هم‌بندی",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی فنی سیستم ارتینگ، هم‌بندی و صاعقه‌گیر",
            subItems = listOf(
                ServiceSubItem("سنجش مقاومت چاه ارت و هم‌بندی پایه", 18_000_000.0),
                ServiceSubItem("تست RCD، امپدانس حلقه خطا و صاعقه‌گیر", 12_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("facility", "کاربری محل", "combo", listOf("صنعتی", "پتروشیمی / پالایشگاه", "بیمارستانی", "اداری / تجاری", "مسکونی", "نیروگاه / پست", "اسکله / پایانه", "کارگاه موقت", "معدن", "دیتاسنتر")),
                SpecFieldDef("scope", "محدوده بازرسی", "combo", listOf("کل سایت / مجتمع", "واحد فرآیندی", "ساختمان اصلی", "اتاق عمل / ICU", "پست و تابلوها", "تک‌تجهیز")),
                SpecFieldDef("equipType", "نوع تجهیز تحت گواهی", "sel", listOf("مخزن / تانک ذخیره", "تانکر / واگن / بازوی بارگیری", "تابلو / ترانس / موتور", "ژنراتور / تجهیز سیار", "سازه / دکل / داربست", "سایر")),
                SpecFieldDef("scopeDetail", "شرح محدوده / موضوع گواهی", "text"),
                SpecFieldDef("systemType", "نوع سیستم زمین", "combo", listOf("TN-S", "TN-C-S", "TN-C", "TT", "IT", "ترکیبی / چند سیستم")),
                SpecFieldDef("voltageLevel", "سطح ولتاژ (kV)", "combo", listOf("0.4", "6.6", "11", "20", "33", "63", "132", "230", "400")),
                SpecFieldDef("neutralEarthing", "نحوه زمین‌کردن نقطه خنثی", "sel", listOf("مستقیم (Solid)", "با مقاومت (NER)", "راکتور / پترسن", "ایزوله (IT)")),
                SpecFieldDef("hazardZone", "طبقه‌بندی ناحیه خطرناک (Ex)", "combo", listOf("ناحیه غیرخطرناک", "Zone 0 / 20", "Zone 1 / 21", "Zone 2 / 22", "مختلط")),
                SpecFieldDef("hasCP", "حفاظت کاتدی (CP) در محل", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("dustHazard", "فضای گردوغبار قابل انفجار / مواد قابل اشتعال", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasCraneRail", "جرثقیل سقفی با ریل", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasMRI", "تجهیزات تصویربرداری (MRI / CT / X-ray)", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasGas", "لوله‌کشی گاز شهری در ساختمان", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasServerRoom", "اتاق سرور / مخابرات", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasEV", "ایستگاه شارژ خودروی برقی", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasScaffold", "داربست / سازه فلزی موقت", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasTowerCrane", "جرثقیل برجی / ریلی در کارگاه", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasGenerator", "ژنراتور سیار", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("hasLps", "سیستم صاعقه‌گیر (LPS) موجود", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("lpsClass", "کلاس LPS", "combo", listOf("I", "II", "III", "IV")),
                SpecFieldDef("soilType", "نوع خاک", "combo", listOf("رسی", "شنی", "سنگی", "مخلوط رس و شن", "مرطوب / باتلاقی", "خشک / کویری")),
                SpecFieldDef("electrodeType", "نوع الکترود اصلی", "combo", listOf("میل‌راد عمودی (Rod)", "صفحه‌ای (Plate)", "نواری / تسمه مسی", "مشبک / شبکه (Grid)", "فونداسیون / بتن مسلح", "حلقوی پیرامونی", "شیمیایی / چاه ارت پیش‌ساخته", "لوله‌ای", "ریل / سازه مدفون", "ترکیبی")),
                SpecFieldDef("targetResistance", "حد مجاز مقاومت هدف (Ω)", "combo", listOf("1", "2", "5", "10", "25")),
                SpecFieldDef("testMethod", "روش اندازه‌گیری مقاومت", "combo", listOf("افت پتانسیل (۳/۴ سیمه)", "کلمپ ارت", "انتخابی / چندکلمپ", "تداوم / هم‌بندی", "ترکیبی")),
                SpecFieldDef("envConditions", "شرایط محیطی / خاک هنگام آزمون", "combo", listOf("عادی / متعادل", "خشک", "مرطوب", "پس از باران", "یخبندان / سرد")),
                SpecFieldDef("electrodeDetail", "شرح الکترود / ترکیب", "text")
            ),
            tests = listOf(
                TestTemplateDef("مقاومت زمین الکترود / شبکه ارت اصلی (افت پتانسیل)", "Ω", "<=", "5", EARTH_BUILDING),
                TestTemplateDef("مقاومت ویژه خاک محل احداث ارت (روش ونر ۴ میله)", "Ω·m", "<=", "100", "proc,term,ind,pwr,fuel,mine"),
                TestTemplateDef("مقاومت زمین اختصاصی تجهیز / الکترود نقطه اتصال", "Ω", "<=", "10", "single,ind,com,res,temp"),
                TestTemplateDef("مقاومت ارت تمیز / مخابراتی / اتاق سرور / بیمارستان", "Ω", "<=", "2", "com,hosp,datacenter,res"),
                TestTemplateDef("تداوم هم‌بندی بدنه‌ها و سازه‌ها تا شین MET", "Ω", "<=", "0.1", EARTH_ALL),
                TestTemplateDef("پیوستگی هادی حفاظتی مدارهای فرعی و پریزها (R2)", "Ω", "<=", "0.5", "hosp,com,res,ind,datacenter,pool,temp,single"),
                TestTemplateDef("مقاومت هم‌بندی سینی کابل‌ها، اسکلت فلزی و ریل جرثقیل سوله", "Ω", "<=", "0.1", "ind,proc,pwr,term,mine,single"),
                TestTemplateDef("امپدانس حلقه خطا Zs (حد = حداکثر مجاز وسیله حفاظتی)", "Ω", "<=", "1.15", EARTH_ALL),
                TestTemplateDef("جریان خطای احتمالی اتصال کوتاه (Ipf)", "kA", ">=", "0.5", "ind,pwr,com,res,datacenter,proc,term,single"),
                TestTemplateDef("مقاومت هم‌بندی اضافی همپتانسیل اتاق عمل / ICU / سرویس بهداشتی (تا EPR)", "Ω", "<=", "0.2", "hosp,res,com"),
                TestTemplateDef("مانیتور عایق IT پزشکی: آستانه آلارم", "kΩ", ">=", "50", "hosp"),
                TestTemplateDef("جریان نشتی ترانس ایزولاسیون IT پزشکی", "mA", "<=", "0.5", "hosp"),
                TestTemplateDef("جریان نشتی زمین تجهیز الکتروپزشکی (حالت عادی)", "mA", "<=", "5", "hosp"),
                TestTemplateDef("مقاومت سطحی کف‌پوش آنتی‌استاتیک اتاق عمل", "MΩ", "<=", "100", "hosp"),
                TestTemplateDef("مقاومت عایقی مدارهای قدرت و فرمان / ابزار برقی (500V DC)", "MΩ", ">=", "1", EARTH_ALL),
                TestTemplateDef("مقاومت عایقی سیم‌پیچ موتور / ترانس / ژنراتور (500/1000V DC)", "MΩ", ">=", "1", "ind,proc,term,pwr,temp,mine,single"),
                TestTemplateDef("زمان قطع کلید نشتی جریان RCD در 1×IΔn", "ms", "<=", "300", "hosp,com,res,ind,fuel,pool,temp,single"),
                TestTemplateDef("زمان قطع کلید نشتی جریان RCD در 5×IΔn", "ms", "<=", "40", "hosp,com,res,ind,fuel,pool,temp,single"),
                TestTemplateDef("جریان قطع واقعی RCD (تست رمپ)", "mA", "<=", "30", "hosp,com,res,pool,fuel,temp,single"),
                TestTemplateDef("عملکرد RCD نوع B / تشخیص نشتی DC شارژر خودروی برقی", "", "manual", "عملکرد صحیح", "res,com"),
                TestTemplateDef("تداوم هم‌بندی لوله گاز داخلی ساختمان تا MET", "Ω", "<=", "0.2", "res,com,hosp"),
                TestTemplateDef("اختلاف پتانسیل بین نول و ارت (N-PE) زیر بار", "V", "<=", "2", "com,res,hosp,datacenter,ind,single"),
                TestTemplateDef("مقاومت زمین صاعقه‌گیر (LPS) هر هادی نزولی", "Ω", "<=", "10", "proc,term,ind,pwr,com,res,datacenter,fuel,temp,mine"),
                TestTemplateDef("مقاومت هم‌بندی ساکن و تجهیزات فضای گردوغبار / مواد قابل اشتعال", "Ω", "<=", "10", "proc,term,fuel,ind,mine"),
                TestTemplateDef("مقاومت زمین پوسته مخزن ذخیره (هر نقطه اتصال)", "Ω", "<=", "10", "proc,term,fuel,single"),
                TestTemplateDef("تداوم الکتریکی فلنج‌ها و اتصالات غیرجوشی با جامپر هم‌بند", "Ω", "<=", "10", "proc,term,fuel"),
                TestTemplateDef("مقاومت عایقی فلنج / اتصال عایق‌دار مرز حفاظت کاتدی (CP) / اسکله", "kΩ", ">=", "1", "proc,term"),
                TestTemplateDef("اختلاف پتانسیل الکترود ارت و سازه حفاظت‌شده (تداخل CP)", "", "manual", "مطابق طراحی CP", "proc,term"),
                TestTemplateDef("مقاومت زمین ایمن ذاتی / ابزار دقیق (IS)", "Ω", "<=", "1", "proc,term"),
                TestTemplateDef("مقاومت هم‌بندی بازوی بارگیری تا شبکه ارت اسکله", "Ω", "<=", "10", "term"),
                TestTemplateDef("تداوم ارت تانکر تخلیه سوخت، نازل و دیسپنسر", "Ω", "<=", "10", "fuel,proc,term"),
                TestTemplateDef("مقاومت شبکه هم‌پتانسیل SRG کف کاذب اتاق سرور", "Ω", "<=", "0.1", "datacenter,com"),
                TestTemplateDef("پیوستگی هم‌بندی نردبان، دیواره و پمپ استخر", "Ω", "<=", "0.05", "pool"),
                TestTemplateDef("ولتاژ تماس مجاز در زون مرطوب استخر", "V", "<=", "12", "pool"),
                TestTemplateDef("ولتاژ تماس اندازه‌گیری‌شده (حد = Etouch طراحی IEEE 80)", "V", "<=", "50", "pwr,ind,mine,temp"),
                TestTemplateDef("ولتاژ گام اندازه‌گیری‌شده (حد = Estep طراحی IEEE 80)", "V", "<=", "50", "pwr,mine"),
                TestTemplateDef("تداوم هم‌بندی فنس و دروازه محوطه پست", "Ω", "<=", "1", "pwr,mine"),
                TestTemplateDef("مقاومت شبکه مش ارت پست فشار قوی / نیروگاه", "Ω", "<=", "1", "pwr,mine"),
                TestTemplateDef("مقاومت زمین برقگیر (Surge Arrester)", "Ω", "<=", "10", "pwr"),
                TestTemplateDef("مقاومت NER نقطه نول ترانسفورماتور / ژنراتور (در برابر طراحی)", "Ω", "<=", "", "pwr,mine"),
                TestTemplateDef("مقاومت زمین مرجع سیگنال / کنترل (DCS / رله)", "Ω", "<=", "1", "pwr,proc,mine"),
                TestTemplateDef("مقاومت عایقی سیستم DC نسبت به زمین (باتری / شارژر)", "kΩ", ">=", "", "pwr,datacenter,mine"),
                TestTemplateDef("مقاومت زمین داربست / سازه فلزی موقت و جرثقیل برجی", "Ω", "<=", "10", "temp,single"),
                TestTemplateDef("تداوم PE و نقطه نول ژنراتور سیار کارگاهی", "Ω", "<=", "0.1", "temp,single,mine"),
                TestTemplateDef("تداوم هسته زمین / پایلوت کابل سیار ماشین‌آلات معدنی (ECM)", "Ω", "<=", "1", "mine"),
                TestTemplateDef("جریان نشتی بدنه فلزی تجهیز در حالت کارکرد عادی", "mA", "<=", "3.5", "single,hosp"),
                TestTemplateDef("تست استحکام و سفتی اتصالات پیچ‌ومهره‌ای ترمینال ارت تجهیز", "", "manual", "محکم و بدون خوردگی یا رنگ‌خوردگی", "single"),
                TestTemplateDef("بررسی توالی فاز و صحت اتصال نول به شین اصلی", "", "manual", "تطابق کامل", EARTH_ALL)
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات فنی، شناسنامه شبکه ارت و کالیبراسیون",
                    equipTypeFilter = EARTH_ALL,
                    items = listOf(
                        ChecklistItemDef("e1", "نقشه‌های تک‌خطی، موقعیت چاه ارت، مسیر مش و شناسنامه تجهیزات در دسترس است", "مبحث ۱۳ — IEC 60364-6"),
                        ChecklistItemDef("e1b", "دستگاه‌های اندازه‌گیری کالیبره‌اند و روش آزمون، شرایط خاک/محیط و سوابق قبلی ثبت شده است", "ISO/IEC 17025 — IEEE 81"),
                        ChecklistItemDef("e1c", "چاه‌ها و حوضچه‌های بازرسی دارای شماره‌گذاری و پلاک شناسایی خوانا هستند", "IEC 60364-5-54"),
                        ChecklistItemDef("e1d", "نواقص با اولویت Critical / Major / Minor مستند شده و در صورت مردودی محدودیت بهره‌برداری اعلام شد", "رویه HSE — IEC 60364-6")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. چاه ارت، حوضچه بازرسی و شین اصلی زمین (MET)",
                    equipTypeFilter = EARTH_ALL,
                    items = listOf(
                        ChecklistItemDef("e2", "جوش احتراقی/اتصالات کلمپی بدون خوردگی و سستی و دسترسی حوضچه بازرسی مناسب است", "IEEE 80 — مبحث ۱۳"),
                        ChecklistItemDef("e2b", "حوضچه بازرسی عاری از نخاله، آب‌گرفتگی دائمی و مواد خورنده است", "ISIRI 5951"),
                        ChecklistItemDef("e3", "شین اصلی زمین (MET) دارای مقره عایق، برچسب شناسایی و کلید/رابط جداکننده آزمون است", "IEC 60364-5-54"),
                        ChecklistItemDef("e3b", "سطح مقطع هادی‌های حفاظتی (PE) و هم‌بندی متناسب با هادی فاز انتخاب شده است", "IEC 60364-5-54 جدول ۵۴.۲"),
                        ChecklistItemDef("e3c", "هادی ارت در مسیر عبور از دیوار، کف یا فضای باز دارای حفاظت مکانیکی (لوله فولادی/PVC) است", "مبحث ۱۳"),
                        ChecklistItemDef("e3d", "اتصالات پیچ و مهره‌ای روی شین‌ها دارای واشر فنری/ضدشل‌شدگی و گریس آنتی‌اکسیدان هستند", "IEEE 80")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. تابلوهای برق، حفاظت RCD و هم‌بندی عمومی",
                    equipTypeFilter = EARTH_BUILDING,
                    items = listOf(
                        ChecklistItemDef("e4", "در سیستم TN-S پایین‌دست تابلوی اصلی اتصال هادی N و PE کاملاً جداست", "مبحث ۱۳ — IEC 60364"),
                        ChecklistItemDef("e5", "تجهیزات حفاظت نشتی زمین (RCD) در مدارهای پریز، فضاهای مرطوب و محوطه نصب و تست شده‌اند", "IEC 60364-4-41"),
                        ChecklistItemDef("e6", "لوله‌های فلزی آب، گاز (پس از عایق)، آتش‌نشانی، اسکلت فلزی و سینی کابل‌ها به MET متصل‌اند", "مبحث ۱۳ — مبحث ۱۷"),
                        ChecklistItemDef("e6b", "درب‌های لولادار و صفحات نصب داخل تابلوهای برق با سیم افشان مجزا ارت شده‌اند", "IEC 61439"),
                        ChecklistItemDef("e6c", "اتصال ارت تجهیزات به‌صورت شاخه‌ای/موازی اجرا شده و اتصال سری بین بدنه‌ها وجود ندارد", "IEC 60364-5-54"),
                        ChecklistItemDef("e6d", "پریزهای ارت‌دار در تمام مدارها دارای سیم زرد-سبز متصل و قطبیت صحیح فاز/نول هستند", "مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. کارخانه، سوله، ماشین‌آلات، گردوغبار و موتورخانه صنعتی",
                    equipTypeFilter = "ind",
                    items = listOf(
                        ChecklistItemDef("ei1", "شاسی تمام ماشین‌آلات صنعتی (CNC، پرس، کمپرسور، کانوایر) با حذف رنگ/روغن نقطه اتصال هم‌بند است", "IEC 60204-1"),
                        ChecklistItemDef("ei2", "سازه فلزی سوله، ستون‌ها، شیروانی و ریل جرثقیل سقفی بدون قطع در درزهای انبساط هم‌بندی شده‌اند", "IEEE 80 — مبحث ۱۳"),
                        ChecklistItemDef("ei3", "کابل درایو (VFD)/موتور: شیلد دوسر زمین، فیلتر EMC و بدنه موتور دو نقطه ارت دارد", "IEC 61800-5-1 — IEC 60364-4-44"),
                        ChecklistItemDef("ei4", "تابلوهای فرعی کارگاهی و پریزهای سه‌فاز صنعتی دارای کلید محافظ جان (RCD 30mA/300mA) هستند", "OSHA 1910.304"),
                        ChecklistItemDef("ei5", "فضای گردوغبار قابل احتعال: مجاری، سیلوها، فیلترها، میکسرها و شیلنگ انتقال رسانا هم‌بند (Zone 20/21/22) هستند", "NFPA 652 / 654 — IEC 60079-10-2"),
                        ChecklistItemDef("ei6", "انبار و محل تخلیه حلال‌ها: گیره هم‌بند ظروف، قفسه‌های فلزی و شارژر لیفتراک هم‌بند و علامت‌دارند", "NFPA 77 — NFPA 30"),
                        ChecklistItemDef("ei7", "موتورخانه صنعتی و محوطه: بدنه دیگ/مشعل/پمپ‌ها، فنس، دکل و ستون‌های روشنایی بیرونی هم‌بند شده‌اند", "NFPA 85 — مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. ساختمان اداری، تجاری، پارکینگ و مجتمع‌ها",
                    equipTypeFilter = "com",
                    items = listOf(
                        ChecklistItemDef("ec1b", "در تابلوی کنتور و تابلوی اصلی ساختمان سیستم TN-C-S یا TN-S بدون اشتراک نول و ارت در طبقات اجرا شده است", "مبحث ۱۳"),
                        ChecklistItemDef("ec2b", "رایزر آب، گاز (بعد از عایق دی‌الکتریک کنتور)، لوله‌های شوفاژ و کانال کولر هم‌بند شده‌اند", "مبحث ۱۳ و ۱۷"),
                        ChecklistItemDef("ec3b", "تمام پریزهای سرویس بهداشتی، حمام، آشپزخانه، موتورخانه و پارکینگ تحت پوشش RCD 30mA هستند", "IEC 60364-7-701"),
                        ChecklistItemDef("ec4b", "دکل آنتن مرکزی، پنل‌های خورشیدی بام، آسانسور، رمپ/درب اتوماتیک و ایستگاه EV (با RCD نوع B) به ارت متصل‌اند", "مبحث ۱۳ — IEC 60364-7-722"),
                        ChecklistItemDef("ec5b", "در اتاق سرور ساختمان شبکه Mesh-BN/SRG با هم‌بندی توری به MET متصل شده و زمین جزیره‌ای ایجاد نشده است", "EN 50310"),
                        ChecklistItemDef("ec6b", "تست تداوم ارت پریزهای واحدها و افت ولتاژ/امپدانس حلقه خطا در بالاترین طبقه تأیید شد", "IEC 60364-6")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. ساختمان مسکونی، واحدها و شارژر خودروی برقی (EV)",
                    equipTypeFilter = "res",
                    items = listOf(
                        ChecklistItemDef("rs1", "چاه ارت با درپوش، لیبل و امکان اندازه‌گیری؛ بدنه تابلو کنتور و تابلوهای مشترک به PE متصل است", "مبحث ۱۳"),
                        ChecklistItemDef("rs2", "N و PE از تابلوی مبدأ جدا (فقط یک نقطه PEN در سیستم TN-C-S) و مقطع هادی ارت اصلی مطابق طرح است", "IEC 60364-5-54 — مبحث ۱۳"),
                        ChecklistItemDef("rs3", "هم‌بندی اصلی ساختمان: لوله آب، لوله گاز (بعد از اتصال عایق ورودی و ≤ 0.2 Ω)، گرمایش مرکزی و اسکلت به MET متصل است", "مبحث ۱۳ و ۱۷"),
                        ChecklistItemDef("rs4", "حمام / سرویس / آشپزخانه: هم‌بندی اضافی لوله‌ها و بدنه‌های فلزی؛ RCD 30mA و پریزها در Zone مجازند", "IEC 60364-7-701 — مبحث ۱۳"),
                        ChecklistItemDef("rs5", "آسانسور، بالابر، پمپ آبرسانی، آنتن مرکزی و درب اتوماتیک پارکینگ دارای PE سالم و حفاظت RCD هستند", "مبحث ۱۳ — EN 81"),
                        ChecklistItemDef("rs6", "پارکینگ: بدنه تابلو، رمپ/فنس فلزی، تهویه و سیستم روشنایی دارای PE سالم بدون آسیب کابل‌ها هستند", "مبحث ۱۳"),
                        ChecklistItemDef("rs7", "ایستگاه شارژ خودروی برقی (EV): RCD نوع B یا تشخیص نشتی DC، PE اختصاصی و هم‌بندی ایستگاه تأیید شد", "IEC 60364-7-722"),
                        ChecklistItemDef("rs8", "موتورخانه ساختمان: بدنه دیگ، مشعل، پمپ‌ها، منبع انبساط و تابلو با RCD و سیم ارت مستقل حفاظت شده‌اند", "مبحث ۱۳ و ۱۴"),
                        ChecklistItemDef("rs9", "در تابلوهای واحدها شین نول (آبی) و شین ارت (زرد-سبز) روی مقره‌های مجزا نصب و تفکیک شده‌اند", "مبحث ۱۳"),
                        ChecklistItemDef("rs10", "در سیستم‌های بام مسکونی (پنل خورشیدی، کولر و لوله هواکش)، اتصال هم‌پتانسیل و حفاظت صاعقه‌گیر رعایت شده است", "IEC 62305 — مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. فضاهای پزشکی گروه ۱ و ۲، اتاق عمل، تصویربرداری و آزمایشگاه",
                    equipTypeFilter = "hosp",
                    items = listOf(
                        ChecklistItemDef("h1", "سیستم IT پزشکی با ترانس ایزولاسیون؛ مانیتور عایقی (IMD) با آلارم صوتی/تصویری و دکمه تست سالم است", "IEC 60364-7-710 — IEC 61557-8"),
                        ChecklistItemDef("h2", "شین هم‌پتانسیل اضافی (EPR) به تخت، چراغ سیالیتیک، گازهای طبی و لوله‌ها هم‌بند است (≤ 0.2 Ω)", "IEC 60364-7-710"),
                        ChecklistItemDef("h3", "پریزهای ایزوله پزشکی دارای برچسب متمایز، کد رنگی و تغذیه مستقل با کلید مینیاتوری مشخص‌اند", "مبحث ۱۳ — HTM 06-01"),
                        ChecklistItemDef("h4", "کف‌پوش‌های آنتی‌استاتیک اتاق عمل و پیوستگی اتصال ارت آن‌ها مطابق استاندارد است", "IEC 60364-7-710"),
                        ChecklistItemDef("h5", "MRI / CT / X-ray: زمین اختصاصی و شیلد RF طبق دستورالعمل سازنده اجرا شده و حلقه زمین (Ground Loop) ندارد", "NFPA 99 — دستورالعمل سازنده"),
                        ChecklistItemDef("h6", "آزمایشگاه، هود شیمیایی و حلال‌های اشتعال‌زا: بدنه هود، سینک، قفسه و انبار الکل/حلال هم‌بند است", "NFPA 99 — NFPA 45"),
                        ChecklistItemDef("h7", "ژنراتور اضطراری و UPS بیمارستان: تغییر منبع تغذیه حیاتی (<۰.۵ ثانیه) و نقطه نول/زمین مطابق طرح تست شده است", "NFPA 110 — IEC 60364-7-710"),
                        ChecklistItemDef("h8", "تداوم هم‌بندی پندنت‌های سقفی، تجهیزات ونتیلاتور، اتاق برق و موتورخانه بیمارستان ثبت شده است", "مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. مناطق خطرناک، تانک‌فارم و فرآیندهای Ex (پتروشیمی / پالایشگاه)",
                    equipTypeFilter = "proc",
                    items = listOf(
                        ChecklistItemDef("p1", "نقشه طبقه‌بندی مناطق خطرناک (HAC) موجود است و تجهیزات Ex با Zone و گروه گاز/گلند صحیح نصب شده‌اند", "IEC 60079-10-1 — 60079-14"),
                        ChecklistItemDef("p2", "پوسته هر مخزن در دست‌کم ۲ نقطه (فاصله ≤ ۳۰ m) بدون رنگ و زنگ، با شنت سقف شناور و هم‌بندی Gauge زمین شده است", "API RP 2003 — API 650"),
                        ChecklistItemDef("p3", "فلنج‌ها، منیفولدها و خطوط لوله حاوی مواد قابل اشتعال دارای جامپر هم‌بندی مطمئن و شیلنگ رسانای پیوسته‌اند", "API RP 2003 — NFPA 77"),
                        ChecklistItemDef("p4", "برج‌ها، ظروف، مبدل‌ها، ایستگاه پمپاژ Ex و پایپ‌رک‌ها دارای دو نقطه اتصال ارت مستقل و سینی کابل هم‌بندند", "API RP 2003"),
                        ChecklistItemDef("p5", "گیره‌ها، قرقره‌ها و کابل ارت تانکر/واگن بارگیری سالم و دارای نشانگر اتصال صحیح زمین پیش از بارگیری‌اند", "IEC TS 60079-32-1 — NFPA 77"),
                        ChecklistItemDef("p6", "زمین ایمن ذاتی (IS Ground): شینه مجزا با اتصال تک‌نقطه، لیبل و بریر گالوانیکی سالم در اتاق کنترل و فیلد دارد", "IEC 60079-14 / 60079-25"),
                        ChecklistItemDef("p7", "در صورت وجود حفاظت کاتدی (CP): فلنج‌های عایق (Isolating Joint) سالم و تداخل CP با شبکه ارت کنترل شده است", "NACE SP0169 — API RP 651"),
                        ChecklistItemDef("p8", "اتاق برق و کنترل در منطقه خطرناک دارای فشار مثبت (Ex p) یا تجهیزات مناسب و آب‌بندی کابل‌ها است", "IEC 60079-13")
                    )
                ),
                ChecklistSectionDef(
                    title = "۹. اسکله، پایانه نفتی و عملیات بارگیری کشتی (ISGOTT)",
                    equipTypeFilter = "term",
                    items = listOf(
                        ChecklistItemDef("trm1", "بازوی بارگیری / شیلنگ: فلنج عایق در اتصال کشتی-ساحل نصب و پیوستگی الکتریکی بازو تا شبکه ارت اسکله تأیید شده است", "ISGOTT — OCIMF"),
                        ChecklistItemDef("trm2", "هم‌بندی کشتی-ساحل مطابق رویه ISGOTT (اولویت با فلنج عایق معتبر و ممنوعیت کابل هم‌بندی غیرمجاز) رعایت می‌شود", "ISGOTT"),
                        ChecklistItemDef("trm3", "حفاظت کاتدی اسکله، شمع‌های دریایی و لوله‌های زیرآب از شبکه ارت و کابل‌ها ایزوله و تداخل CP کنترل شده است", "NACE SP0176"),
                        ChecklistItemDef("trm4", "تخلیه الکتریسیته ساکن و هم‌بندی ایستگاه بارگیری کامیون/واگن در ترمینال با گیره سالم و قرقره اینترلاک برقرار است", "NFPA 77 — API RP 2003"),
                        ChecklistItemDef("trm5", "مخازن ذخیره پایانه در دست‌کم ۲ نقطه (≤ ۳۰m) زمین شده و شنت‌های سقف شناور و درپوش‌های اندازه‌گیری هم‌بندند", "API RP 545 — API 650"),
                        ChecklistItemDef("trm6", "تابلوها، برج‌های روشنایی، جرثقیل اسکله و شیرهای برقی قطع اضطراری (ESD) دارای تجهیزات Ex و ارت مطمئن‌اند", "IEC 60079-14"),
                        ChecklistItemDef("trm7", "سیستم ابزار دقیق (IS)، مانیتورینگ جریان/فشار اسکله و دتکتور گاز دارای زمین تمیز و ایزوله است", "IEC 60079-25"),
                        ChecklistItemDef("trm8", "برق‌گیرها و شبکه صاعقه‌گیر (LPS) دکل‌های مخابراتی/مراقبتی و سازه اسکله به ارت مستقل/فونداسیون متصل‌اند", "IEC 62305"),
                        ChecklistItemDef("trm9", "حفاظت در برابر خوردگی دریایی روی کلمپ‌ها، تسمه‌های مسی و باکس‌های بازرسی (پوشش موم/زینک) انجام شده است", "NACE SP0176"),
                        ChecklistItemDef("trm10", "ثبت نتایج تست دوره‌ای مقاومت عایقی فلنج ISGOTT و پتانسیل حفاظتی در دفترچه بهره‌برداری اسکله کامل است", "ISGOTT — OCIMF")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۰. دیتاسنتر، اتاق سرور، شبکه مخابراتی و SRG",
                    equipTypeFilter = "datacenter",
                    items = listOf(
                        ChecklistItemDef("dc1", "شبکه هم‌پتانسیل مرجع سیگنال (SRG / Mesh-BN) زیر کف کاذب با پایه‌های آن متصل به ارت تمیز اجرا شده است", "TIA-607 / EN 50310"),
                        ChecklistItemDef("dc2", "بدنه تمام رک‌ها، سینی‌های مش سیم‌بند، PDUها و درب‌های رک به شین TMGB/TGB هم‌بندند", "TIA-607"),
                        ChecklistItemDef("dc3", "ولتاژ نول به ارت (N-PE) کمتر از ۱ تا ۲ ولت و نویز روی شین ارت کنترل شده است", "IEEE 1100"),
                        ChecklistItemDef("dc4", "برق‌گیرهای هماهنگ (SPD کلاس I/II/III) در ورودی تابلو UPS و لاین‌های مخابراتی نصب و سالم‌اند", "IEC 62305-4"),
                        ChecklistItemDef("dc5", "شاسی کولرهای دقیق اتاق سرور (CRAC/CRAH) و سیستم اطفای حریق به شین هم‌بندی متصل‌اند", "TIA-607"),
                        ChecklistItemDef("dc6", "تک‌نقطه‌ای بودن اتصال ارت سیستم تمیز به MET (جلوگیری از حلقه زمین Ground Loop) رعایت شده است", "TIA-607")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۱. جایگاه سوخت، CNG و مخازن فرآورده‌های نفتی",
                    equipTypeFilter = "fuel",
                    items = listOf(
                        ChecklistItemDef("fl1", "بدنه دیسپنسرها، نازل‌ها، شیلنگ‌های هادی و سایبان جایگاه به شبکه ارت ضدانفجار متصل‌اند", "IPS-E-EL-110 — NFPA 30A"),
                        ChecklistItemDef("fl2", "چاه ارت تخلیه تانکر (Earth Boss) با گیره برنجی و کابل انعطاف‌پذیر سالم در محل تخلیه موجود است", "API RP 2003"),
                        ChecklistItemDef("fl3", "کمپرسورخانه CNG، رگولاتور فشار و مخازن ذخیره با سیم مسی مناسب و اتصالات بدون جرقه هم‌بند شده‌اند", "NFPA 52"),
                        ChecklistItemDef("fl4", "مقاومت ارت صاعقه‌گیر سایبان جایگاه مستقل و بدون ایجاد اختلاف پتانسیل خطرناک است", "IEC 62305"),
                        ChecklistItemDef("fl5", "مخازن زیرزمینی بنزین/گازوئیل، فلنج‌های منهول و پمپ‌های مستغرق به شبکه ارت متصل هستند", "NFPA 30A"),
                        ChecklistItemDef("fl6", "کلید قطع اضطراری جایگاه و سیستم قطع برق خودکار هنگام خطای ارت کمپرسور تست شد", "NFPA 52")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۲. استخرها، فضاهای مرطوب و تأسیسات کشاورزی",
                    equipTypeFilter = "pool",
                    items = listOf(
                        ChecklistItemDef("pl1", "در زون ۰ و ۱ استخر فقط تجهیزات SELV زیر ۱۲ ولت AC و با ترانس ایزوله خارج از زون نصب شده‌اند", "IEC 60364-7-702"),
                        ChecklistItemDef("pl2", "هم‌بندی تکمیلی (Supplementary Bonding) تمام قطعات فلزی در دسترس (نردبان، دایو، پنجره، لوله) کامل است", "مبحث ۱۳"),
                        ChecklistItemDef("pl3", "تمام مدارهای موتورخانه استخر، جکوزی و پمپ‌های تصفیه مجهز به RCD حساس ≤ 30mA هستند", "IEC 60364-7-702"),
                        ChecklistItemDef("pl4", "چراغ‌های زیرآبی دارای بدنه سالم، گلند آب‌بند IP68 و ارت/ایزولاسیون بدون نشتی‌اند", "IEC 60364-7-702"),
                        ChecklistItemDef("pl5", "چاه‌عمیق، الکتروپمپ‌های کشاورزی و تابلوهای محوطه فضای باز دارای چاه ارت مستقل و حفاظت نشتی جریان هستند", "IEC 60364-7-705"),
                        ChecklistItemDef("pl6", "نقاط اتصال هم‌بندی محیط کلر/مرطوب با پوشش عایق ضدخوردگی (موم/وارنیش) محافظت شده‌اند", "IEC 60364-7-702")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۳. نیروگاه، پست فشار قوی (HV/MV)، رله، باتری و ژنراتور",
                    equipTypeFilter = "pwr",
                    items = listOf(
                        ChecklistItemDef("pw1", "مش ارت پست (Ground Grid) و لایه سطحی شن/سنگ عایق در تمام محدوده ولتاژ گام و تماس مطابق IEEE 80 است", "IEEE 80"),
                        ChecklistItemDef("pw2", "Earthing Switch و اینترلاک مکانیکی سلول‌های MV سالم بوده و نقطه خنثی ترانس با دو مسیر مستقل/NER زمین شده است", "IEC 62271 — IEC 60076"),
                        ChecklistItemDef("pw3", "ترانسفورماتور قدرت: بدنه، رادیاتور، بوشینگ، حوضچه روغن و تجهیزات آتش‌نشانی با دو اتصال مستقل به مش وصل‌اند", "IEC 61936-1"),
                        ChecklistItemDef("pw4", "فنس و درب فلزی پست به مش ارت هم‌بند یا با فاصله ایزولاسیون ایمن از انتقال پتانسیل محافظت شده است", "IEEE 80"),
                        ChecklistItemDef("pw5", "GIS، سوئیچ‌گیر و غلاف/شیلد کابل‌های MV/HV (یک‌سر، دوسر یا متقاطع) و برق‌گیرها مطابق طرح زمین شده‌اند", "IEC 62271 — IEC 61936-1"),
                        ChecklistItemDef("pw6", "اتاق رله و کنترل: شبکه زمین مرجع سیگنال در یک نقطه به مش متصل و شیلد کابل‌ها طبق رویه زمین شده است", "IEC 61000-5-2 — IEEE 1100"),
                        ChecklistItemDef("pw7", "اتاق باتری / DC: آشکارساز نشت زمین DC بدون آلارم بوده و تهویه اسید/هیدروژن مناسب است", "IEEE 450 — IEC 62485-2"),
                        ChecklistItemDef("pw8", "ژنراتور و تحریک: NGR نقطه نول، حفاظت خطای زمین استاتور، جاروبک شفت و عایق بیرینگ سالم و تست شده‌اند", "IEEE C37.101 / C37.102"),
                        ChecklistItemDef("pw9", "نقاط ارت موقت (Grounding Balls/Points) روی باس‌بارها و تجهیزات کار ایمن HV آماده و در دسترس‌اند", "OSHA 1910.269")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۴. کارگاه موقت، پیمانکاری، داربست و جوشکاری",
                    equipTypeFilter = "temp",
                    items = listOf(
                        ChecklistItemDef("tm1", "تابلوهای موقت کارگاهی دارای IP ≥ 44، قفل، برچسب هشدار، زمین معتبر و RCD ≤ 30mA برای پریزها هستند", "IEC 60364-7-704"),
                        ChecklistItemDef("tm2", "ابزار برقی قابل‌حمل از نوع عایق دوبل (کلاس II) یا با کابل ۳رشته، دوشاخه صنعتی و سیم ارت سالم‌اند", "IEC 60364-7-704"),
                        ChecklistItemDef("tm3", "داربست فلزی، کانتینرها و سازه‌های فلزی موقت به شبکه ارت کارگاه متصل و مقاومت آن‌ها ثبت شده است", "IEC 60364-7-704"),
                        ChecklistItemDef("tm4", "جرثقیل برجی / ریلی کارگاه: دو نقطه اتصال ارت پایه، هم‌بندی درزهای ریل و حفاظت صاعقه برقرار است", "IEC 60364-7-704 — IEC 62305"),
                        ChecklistItemDef("tm5", "ژنراتور سیار کارگاهی: بدنه و نقطه نول مطابق سیستم زمین، کلید RCD و کپسول اطفاء دور از منبع سوخت نصب است", "IEC 60364-5-55"),
                        ChecklistItemDef("tm6", "دستگاه‌های جوشکاری: کابل برگشت (اتصال) مستقیم روی قطعه کار بسته شده و جریان جوش از سازه و سیم ارت عبور نمی‌کند", "IEC 60974-9"),
                        ChecklistItemDef("tm7", "کابل‌های سیار روی زمین دارای روکش سنگین لاستیکی (H07RN-F) و محافظت‌شده در معابر تردد خودرو/ماشین‌آلات‌اند", "IEC 60364-7-704"),
                        ChecklistItemDef("tm8", "سیستم پمپاژ آب‌کشی گود (Dewatering) و پمپ‌های کف‌کش دارای مدار تغذیه مستقل مجهز به RCD 30mA تست‌شده‌اند", "IEC 60364-7-704"),
                        ChecklistItemDef("tm9", "برج‌های روشنایی و چراغ‌های دستی کارگاهی (به‌ویژه در فضاهای بسته/مرطوب) با ترانس ایزوله یا SELV تغذیه می‌شوند", "IEC 60364-7-706"),
                        ChecklistItemDef("tm10", "چک‌لیست بازرسی دوره‌ای هفتگی/ماهانه تابلوهای موقت و تست عملکرد دکمه Test کلیدهای RCD در کارگاه ثبت می‌شود", "IEC 60364-7-704")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۵. معدن، صنایع معدنی و ماشین‌آلات سیار (ECM / NER)",
                    equipTypeFilter = "mine",
                    items = listOf(
                        ChecklistItemDef("mn1", "ماشین‌آلات سیار معدنی (شاول، دریل واگن، نوارنقاله): بدنه، کابل سیار با هسته زمین/پایلوت و مانیتور پیوستگی زمین (ECM) سالم‌اند", "مقررات ایمنی معادن"),
                        ChecklistItemDef("mn2", "جریان خطای زمین با مقاومت نقطه خنثی (NER) محدود شده و حفاظت خطای زمین در پست‌های معدنی ولتاژ تماس مجاز را تضمین می‌کند", "مقررات ایمنی معادن — IEC 60364-4-41"),
                        ChecklistItemDef("mn3", "شبکه ارت مرکزی معدن با هادی برگشت اختصاصی و اتصال متقابل پست‌ها پیوسته بوده و نوارنقاله، سیلو و خردکن هم‌بندند", "IEC 60364-5-54"),
                        ChecklistItemDef("mn4", "مدارهای آتشباری و انفجار از جریان‌های سرگردان، خطوط ریل، ارت قدرت و تداخل فرکانس رادیویی ایزوله و دور نگه‌داشته شده‌اند", "مقررات ایمنی معادن"),
                        ChecklistItemDef("mn5", "پست‌ها و اسکیدهای متحرک معدن (Mobile Substations) دارای دو نقطه اتصال ارت، فنس محافظ و هم‌بندی کامل بدنه و ریل‌اند", "IEEE C2 / IEC 61936"),
                        ChecklistItemDef("mn6", "کابل‌های تغذیه سیار معادن (Trailing Cables) فاقد بریدگی عایق، وصله غیرمجاز یا قطع اسکرین نیمه‌هادی زمین‌اند", "مقررات ایمنی معادن"),
                        ChecklistItemDef("mn7", "در واحدهای فرآوری و سنگ‌شکن دارای گردوغبار، حفاظت ضدجرقه/Zone 21-22 و ارت حذف الکتریسیته ساکن برقرار است", "NFPA 654 — IEC 60079-14"),
                        ChecklistItemDef("mn8", "الکترودهای ارت چاه‌های عمقی/تونل‌ها در خاک خشک یا سنگی با بنتونیت/ژل و اتصال بازرسی‌شونده اجرا شده‌اند", "IEEE 80"),
                        ChecklistItemDef("mn9", "سیستم صاعقه‌گیر برج‌های نوری، دکل ارتباطی و کانکس‌های ایمنی/پناهگاه کارگران معدن در ارتفاعات کامل و تست شده است", "IEC 62305"),
                        ChecklistItemDef("mn10", "تست دوره‌ای رله‌های تریپ نشتی زمین حساس و شبیه‌سازی قطع پایلوت ECM با ثبت نتیجه در دفترچه برق معدن انجام شده است", "مقررات ایمنی معادن")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۶. ارتینگ تک‌تجهیز (مخزن / جرثقیل / ژنراتور / تابلو / سازه)",
                    equipTypeFilter = "single",
                    items = listOf(
                        ChecklistItemDef("sg1", "تگ / شماره سریال تجهیز تحت آزمون با گزارش و عکس موقعیت مطابقت دارد و بدنه به الکترود زمین مطمئن متصل است", "مبحث ۱۳ — رویه گواهی‌دهی"),
                        ChecklistItemDef("sg2", "کابل ارت با رنگ زرد-سبز، سرکابل پرسی و پیچ برنجی/گالوانیزه ضدزنگ متصل و در حد پذیرش کاربری همان تجهیز است", "IEC 60364-5-54"),
                        ChecklistItemDef("sg3", "تداوم هم‌بندی بین شاسی اصلی، درب کابینت و اجزای متحرک تجهیز با مقاومت ≤ 0.1 Ω تأیید شد", "IEC 60204-1"),
                        ChecklistItemDef("sg4", "در مخزن: پوسته در دست‌کم ۲ نقطه زمین شده؛ شنت سقف، هم‌بندی گیج سطح و نردبان سالم است", "API RP 2003 — NFPA 77"),
                        ChecklistItemDef("sg5", "در ژنراتور / تجهیز سیار: نقطه نول و بدنه مطابق سیستم زمین، شاسی/پایه ارت و کلید RCD سالم و تست شده‌اند", "IEC 60364-5-55 — NFPA 110"),
                        ChecklistItemDef("sg6", "در سازه / دکل / داربست: هادی نزولی، اتصال پایه به الکترود و هم‌بندی نردبان و کابل‌ها کامل است", "IEC 62305 — IEC 60364-5-54"),
                        ChecklistItemDef("sg7", "در نقطه اتصال پیچ ارت روی شاسی، رنگ و زنگ‌زدگی کاملاً زدوده شده و واشر دندانه‌دار/فنری نصب شده است", "IEC 60204-1"),
                        ChecklistItemDef("sg8", "سیم اتصال زمین و کابل تغذیه تجهیز در برابر کشیدگی، لبه تیز و عبور چرخ لیفتراک حفاظت مکانیکی دارد", "IEC 60364-5-54"),
                        ChecklistItemDef("sg9", "قطر/سطح مقطع هادی حفاظتی تجهیز مطابق جدول استاندارد با جریان فیوز بالادست متناسب است", "مبحث ۱۳"),
                        ChecklistItemDef("sg10", "در صورت مردودی، تجهیز از سرویس خارج یا محدودیت بهره‌برداری و شرایط تمدید گواهی مستند اعلام شد", "رویه HSE — رویه گواهی‌دهی")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۷. سیستم صاعقه‌گیر (LPS) و برق‌گیر (SPD)",
                    equipTypeFilter = "ind,pwr,com,res,proc,term,fuel,datacenter,temp,mine",
                    items = listOf(
                        ChecklistItemDef("l1", "هادی‌های نزولی صاعقه‌گیر بدون خم‌های حاد (<۹۰ درجه) و مجهز به کلمپ آزمون (Test Clamp / Test Box) هستند", "IEC 62305-3"),
                        ChecklistItemDef("l1b", "پوشش حفاظتی میله‌ها/قفس فارادی بام و برج‌ها (روش کره غلتان / زاویه حفاظت) کل سازه و تجهیزات بام را پوشش می‌دهد", "IEC 62305-3 — IEEE 998"),
                        ChecklistItemDef("l2", "برق‌گیرها (SPD) کلاس I/II در تابلو اصلی و سیستم ابزار دقیق نصب، دارای نشانگر سبز و فیوز پشتیبان استانداردند", "IEC 62305-4 — IEC 61643"),
                        ChecklistItemDef("l3", "فاصله جداسازی (Separation Distance) سیستم صاعقه‌گیر از کولرها، دودکش و تجهیزات بام رعایت شده است", "IEC 62305-3"),
                        ChecklistItemDef("l4", "مخازن فلزی خودحفاظت‌اند: حداقل ۲ نقطه زمین (≤ ۳۰m) و شنت سقف شناور به شبکه هم‌پتانسیل پایه متصل است", "API RP 545 — NFPA 780")
                    )
                )
            )
        ),

        // ==================== 2. FIRE ALARM & PROTECTION ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "fire",
            name = "اعلام و اطفاء حریق",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی فنی سیستم اعلام و اطفاء حریق",
            subItems = listOf(
                ServiceSubItem("تست پنل اعلام حریق، دتکتورها و آژیرها", 16_000_000.0),
                ServiceSubItem("آزمون پمپ اطفاء، اسپرینکلر و خاموش‌کننده‌ها", 14_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("panelType", "نوع سیستم اعلام", "sel", listOf("متعارف (Conventional)", "آدرس‌پذیر (Addressable)", "ترکیبی (Hybrid)")),
                SpecFieldDef("buildingUse", "کاربری ساختمان / فضا", "combo", listOf("اداری", "تجاری", "صنعتی", "انبار", "مسکونی", "بیمارستانی", "نیروگاه / پالایشگاه")),
                SpecFieldDef("zones", "تعداد زون / لوپ", "text"),
                SpecFieldDef("detectorCount", "تعداد تقریبی دتکتور", "text"),
                SpecFieldDef("panelBrand", "برند / مدل پنل مرکزی", "text"),
                SpecFieldDef("hasSprinkler", "سیستم اسپرینکلر", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("pumpCount", "تعداد / وضعیت پمپ آتش‌نشانی", "combo", listOf("دارد (الکتروپمپ + دیزل + جوکی)", "دارد (الکتروپمپ + جوکی)", "ندارد")),
                SpecFieldDef("hasGasSuppression", "اطفاء گازی / فوم / خاص", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("monitoring", "ارتباط با مرکز پایش", "sel", listOf("دارد", "ندارد")),
                SpecFieldDef("location", "محل / محدوده تحت پوشش", "text")
            ),
            tests = listOf(
                TestTemplateDef("ولتاژ باتری پشتیبان پنل در حالت قطع برق اصلی", "V", ">=", "24", "alarm,gaseous,warehouse,kitchen_hood"),
                TestTemplateDef("زمان تعویض خودکار تغذیه پنل به باتری بک‌آپ", "s", "<=", "5", "alarm,gaseous,escape"),
                TestTemplateDef("ولتاژ خط زون / لوپ SLC در حالت عادی", "V", ">=", "18", "alarm,gaseous"),
                TestTemplateDef("دتکتور / ماژول بدون پاسخ یا با آدرس تکراری در لوپ‌ها", "عدد", "<=", "0", "alarm,gaseous,warehouse"),
                TestTemplateDef("زون‌ها: عملکرد مقاومت EOL و تفکیک زون (نمونه‌ای)", "", "manual", "مطابق طراحی", "alarm"),
                TestTemplateDef("جریان مصرفی حالت آلارم و آماده به کار پنل اعلام حریق", "mA", "<=", "500", "alarm"),
                TestTemplateDef("مقاومت عایقی سیم‌کشی لوپ اعلام حریق نسبت به زمین", "MΩ", ">=", "2", "alarm"),
                TestTemplateDef("زمان پاسخ دتکتور دود / حرارت / شعله با ابزار تست استاندارد", "s", "<=", "30", "alarm,gaseous,warehouse"),
                TestTemplateDef("تست عملکرد شستی اعلام حریق (MCP) و ارسال فوری به پنل", "s", "<=", "3", "alarm,escape,warehouse"),
                TestTemplateDef("تراز صدای آژیر حریق در دورترین نقطه و داخل اتاق‌ها (حداقل: محیط+۱۵ و ≥ ۷۵)", "dBA", ">=", "75", "alarm,escape,gaseous,warehouse,foam"),
                TestTemplateDef("دریافت سیگنال آتش / عیب در مرکز پایش", "", "manual", "دریافت در مرکز", "alarm,sprinkler,gaseous"),
                TestTemplateDef("تست سناریوی Cause & Effect (قطع گاز/تهویه/آسانسور با آلارم)", "", "manual", "عملکرد صحیح تمام خروجی‌ها", FIRE_ALL),
                TestTemplateDef("فشار استاتیک خط اصلی اطفاء (نگهداری توسط Jockey)", "bar", ">=", "6", "sprinkler,warehouse,foam"),
                TestTemplateDef("عملکرد روشن/خاموش اتوماتیک پمپ جوکی در فشار ست", "", "manual", "تنظیم صحیح بدون نوسان", "sprinkler,foam"),
                TestTemplateDef("دبی و فشار پمپ اصلی (الکتروپمپ) در تست جریان", "bar", ">=", "5.5", "sprinkler,warehouse,foam"),
                TestTemplateDef("افت فشار Main Drain نسبت به مبنا", "%", "<=", "10", "sprinkler,warehouse"),
                TestTemplateDef("فشار Churn پمپ نسبت به فشار نامی", "%", "<=", "140", "sprinkler,foam"),
                TestTemplateDef("فشار پمپ در ۱۵۰٪ دبی نامی نسبت به فشار نامی", "%", ">=", "65", "sprinkler,foam"),
                TestTemplateDef("فشار انتهایی جعبه هیدرانت / شیر تست انتهای خط اسپرینکلر", "bar", ">=", "4.5", "sprinkler"),
                TestTemplateDef("زمان استارت خودکار پمپ دیزل / الکتروپمپ با افت فشار", "s", "<=", "10", "sprinkler,foam"),
                TestTemplateDef("ولتاژ باتری استارت پمپ دیزل آتش‌نشانی", "V", ">=", "24", "sprinkler,foam"),
                TestTemplateDef("تست عملکرد بدون وقفه پمپ دیزل و پایداری دمای موتور", "", "manual", "کارکرد پایدار بدون نشتی و آلارم", "sprinkler,foam"),
                TestTemplateDef("زمان فعال‌شدن آلارم سوئیچ جریان Waterflow اسپرینکلر", "s", "<=", "90", "sprinkler,warehouse"),
                TestTemplateDef("تست هیدرواستاتیک شیلنگ‌های جعبه‌های آتش‌نشانی (F-Box)", "bar", ">=", "12", "sprinkler,warehouse"),
                TestTemplateDef("روشنایی چراغ اضطراری و تابلوهای خروج در مسیر فرار", "lux", ">=", "10", FIRE_ALL),
                TestTemplateDef("مدت روشنایی باتری چراغ‌های اضطراری در قطع برق", "min", ">=", "90", "escape,alarm,warehouse"),
                TestTemplateDef("فشار دیفرانسیل فشار مثبت راه‌پله فرار (Staircase Pressurization)", "Pa", ">=", "25", "escape"),
                TestTemplateDef("حداکثر فشار دیفرانسیل باز شدن درب خروج در فشار مثبت", "Pa", "<=", "50", "escape"),
                TestTemplateDef("نیروی باز شدن درب خروج اضطراری (پنیک‌بار)", "N", "<=", "67", "escape"),
                TestTemplateDef("زمان باز شدن قفل‌های کنترل تردد درب خروج هنگام آلارم حریق", "s", "<=", "1", "escape,alarm"),
                TestTemplateDef("فشار گیج مانومتر کپسول‌های گاز اطفاء اتوماتیک (FM200/IG)", "%", ">=", "95", "gaseous"),
                TestTemplateDef("تست تایمر پیش‌اخطار تخلیه گاز (Pre-discharge) و عملکرد Abort", "s", "<=", "30", "gaseous"),
                TestTemplateDef("تست هوابندی اتاق اطفاء گازی (Room Integrity / Fan Test)", "min", ">=", "10", "gaseous"),
                TestTemplateDef("فشار گیج خاموش‌کننده‌های پودر و گاز در ناحیه سبز", "bar", ">=", "12", "extinguisher,warehouse,kitchen_hood"),
                TestTemplateDef("تست وزنی کپسول CO2 (درصد کاهش وزن مجاز)", "%", "<=", "10", "extinguisher,gaseous"),
                TestTemplateDef("بررسی اعتبار تاریخ شارژ و تست هیدرواستاتیک ۵ ساله کپسول‌ها", "", "manual", "معتبر و دارای پلمب", "extinguisher,warehouse,kitchen_hood"),
                TestTemplateDef("اندازه‌گیری فواصل دسترسی تا نزدیک‌ترین خاموش‌کننده دستی", "m", "<=", "20", "extinguisher"),
                TestTemplateDef("تست سلامت نازل، شیلنگ، اهرم تخلیه و پودر روان خاموش‌کننده", "", "manual", "سالم و بدون کلوخه‌شدگی یا خوردگی", "extinguisher"),
                TestTemplateDef("تطابق ظرفیت و کلاس خاموش‌کننده با ریسک حریق فضا (A/B/C/K)", "", "manual", "تطابق کامل طبق NFPA 10", "extinguisher,kitchen_hood"),
                TestTemplateDef("تست فشار هیدرواستاتیک سیلندر خاموش‌کننده‌های تحت آزمون دوره‌ای", "bar", ">=", "25", "extinguisher"),
                TestTemplateDef("تست سلامت ارابه‌حمل و نازل کپسول چرخ‌دار کارگاهی/محوطه", "", "manual", "تایر، شیلنگ و شیر اصلی سالم", "extinguisher,warehouse,foam"),
                TestTemplateDef("فاصله تا نزدیک‌ترین جعبه آتش‌نشانی/خاموش‌کننده در مسیرهای کلیدی", "m", "<=", "25", FIRE_ALL),
                TestTemplateDef("غلظت اختلاط کنسانتره فوم (Induction / Proportioning Ratio)", "%", ">=", "3", "foam"),
                TestTemplateDef("دبی و فشار مانیتور فوم و چمبر فوم مخازن", "bar", ">=", "7", "foam"),
                TestTemplateDef("زمان عمل قطع خودکار گاز و برق هود هنگام فعال‌سازی اطفاء", "s", "<=", "2", "kitchen_hood"),
                TestTemplateDef("فشار سیلندر عامل شیمیایی مرطوب (Wet Chemical) هود", "", "manual", "در ناحیه مجاز سبز", "kitchen_hood"),
                TestTemplateDef("دمای نامی ذوب لینک حرارتی (Fusible Link) بالای اجاق و داکت", "°C", "<=", "232", "kitchen_hood"),
                TestTemplateDef("عملکرد شاسی دستی تخلیه هود و دمپر قطع هوای ورودی", "", "manual", "فعال‌سازی آنی با کشش شاسی", "kitchen_hood"),
                TestTemplateDef("فشار و دبی فن اگزاست و تست فیوزبل‌لینک حرارتی نازل هود", "", "manual", "عملکرد کامل مکانیکی و برقی", "kitchen_hood")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات، تاییدیه نقشه‌ها و مدیریت نگهداری حریق",
                    equipTypeFilter = FIRE_ALL,
                    items = listOf(
                        ChecklistItemDef("fg1", "نقشه‌های مصوب آتش‌نشانی (As-Built)، دیاگرام زون‌ها و دستورالعمل بهره‌برداری موجود است", "مبحث ۳ — NFPA 72/25"),
                        ChecklistItemDef("fg2", "دفترچه ثبت بازرسی هفتگی، تست‌های دوره‌ای، سرویس پیمانکار و آموزش کاربری به‌روز است", "NFPA 25"),
                        ChecklistItemDef("fg3", "تلفن اضطراری ۱۲۵، تابلوهای منع استعمال دخانیات و مسیر دسترسی خودروی آتش‌نشانی باز است", "مبحث ۳"),
                        ChecklistItemDef("fg4", "شماره پلاک، کد تجهیزات حریق و کالیبراسیون ابزارهای آزمون دتکتور/فشار کنترل شد", "ISO/IEC 17020"),
                        ChecklistItemDef("fg4b", "دستورالعمل واکنش در شرایط اضطراری، چارت فرماندهی حریق و تیم واکنش سریع به روز نصب شده است", "NFPA 1600 — مبحث ۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. پنل مرکزی، دتکتورها، شستی‌ها و سیم‌کشی اعلام حریق",
                    equipTypeFilter = "alarm",
                    items = listOf(
                        ChecklistItemDef("f1", "پنل مرکزی فاقد خطای Fault/Disable بوده و نقشه زون‌بندی خوانا در کنار پنل نصب است", "NFPA 72 — مبحث ۳"),
                        ChecklistItemDef("f1b", "باتری پشتیبان پنل ظرفیت کارکرد ۲۴ ساعته آماده و ۳۰ دقیقه آلارم را دارد", "NFPA 72 — BS 5839"),
                        ChecklistItemDef("f2", "شستی‌های اعلام حریق در مسیرهای خروج در ارتفاع ۱.۴ متری بدون مانع و دارای شیشه سالم‌اند", "NFPA 72"),
                        ChecklistItemDef("f2b", "کابل‌کشی اعلام حریق از نوع مقاوم در برابر حریق (Fire Resistant) با بست‌های فلزی و عاری از چسب برق است", "BS 5839-1"),
                        ChecklistItemDef("f2c", "دتکتورها فاقد پوشش رنگ/پلاستیک بوده و فاصله ۵۰cm از دیوار و دریچه تهویه رعایت شده است", "NFPA 72"),
                        ChecklistItemDef("f2d", "در سقف‌های کاذب بالای ۸۰ سانتی‌متر و داکت‌ها دتکتور و نشانگر ریموت (Remote LED) نصب شده است", "BS 5839-1"),
                        ChecklistItemDef("f2e", "آژیرها و فلاشرها در تمام نقاط (شامل پارکینگ، اتاق‌های پرصدا و موتورخانه) پوشش شنیداری/دیداری دارند", "NFPA 72"),
                        ChecklistItemDef("f2f", "ایزولاتورهای اتصال کوتاه، ساختار لوپ بسته Class A و اتصال ارت شیلد کابل در یک سمت برقرار است", "BS 5839-1 — NFPA 72"),
                        ChecklistItemDef("f2g", "دتکتورهای محیط‌های ویژه (شعله، گازی، بیم‌دتکتور سوله‌های مرتفع و دتکتور خطی حرارتی) صحیح انتخاب و تست شدند", "NFPA 72"),
                        ChecklistItemDef("f2h", "ثبت وقایع (Event Log) پنل، صحت تاریخ/ساعت سیستم و ارتباط با رپیتر/مرکز کنترل نگهبانی تایید گردید", "BS 5839-1")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. پمپ‌خانه آتش‌نشانی، مخزن ذخیره و شبکه اسپرینکلر / هیدرانت",
                    equipTypeFilter = "sprinkler",
                    items = listOf(
                        ChecklistItemDef("f3", "شیرهای کنترلی (OS&Y) خط مکش و رانش کاملاً باز، قفل‌شده یا متصل به سوپرویزوری سوئیچ هستند", "NFPA 13 / 25"),
                        ChecklistItemDef("f4", "مخزن ذخیره آب آتش‌نشانی پر، دارای نشانگر سطح، شناور سالم و لوله‌کشی مستقل از مصرفی است", "NFPA 20 — NFPA 22"),
                        ChecklistItemDef("f4a", "الکتروپمپ اصلی، جوکی‌پمپ و دیزل‌پمپ روی حالت Auto قرار داشته و سوخت دیزل بیش از ۷۵٪ پر است", "NFPA 20 / 25"),
                        ChecklistItemDef("f4b", "فاصله آزاد حداقل ۴۵ سانتی‌متر زیر سر اسپرینکلرها رعایت شده و سر اسپرینکلرها رنگ‌نشده‌اند", "NFPA 13"),
                        ChecklistItemDef("f4c", "جعبه‌های آتش‌نشانی (F-Box) و هیدرانت‌های محوطه دارای شیلنگ سالم، نازل برنجی، آچار و تست دوره‌ای هستند", "NFPA 14"),
                        ChecklistItemDef("f4d", "آچار تعویض و حداقل ۶ عدد سر اسپرینکلر زاپاس در کابینت پمپ‌خانه موجود و سیامی ورودی آتش‌نشانی آزاد است", "NFPA 13 / 14"),
                        ChecklistItemDef("f4e", "تست هفتگی/ماهانه پمپ دیزل و شیر تخلیه اصلی (Main Drain Test) با ثبت فشار در دفترچه انجام شده است", "NFPA 25"),
                        ChecklistItemDef("f4f", "سیستم گرمایش/تهویه پمپ‌خانه، پمپ درین کف، فشارشکن طبقات و آلارم‌والو تر/خش بدون نشتی هستند", "NFPA 20"),
                        ChecklistItemDef("f4g", "تغذیه برق الکتروپمپ آتش‌نشانی از قبل کنتور/کلید اصلی مستقل و با کابل نسوز اجرا شده است", "NFPA 20 — مبحث ۱۳"),
                        ChecklistItemDef("f4h", "آویزها، بست‌های ضدلرزش لوله‌کشی (Seismic Bracing) و رنگ‌آمیزی قرمز استاندارد شبکه لوله‌ها سالم است", "NFPA 13")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. خاموش‌کننده‌های دستی و چرخ‌دار",
                    equipTypeFilter = "extinguisher",
                    items = listOf(
                        ChecklistItemDef("f5", "کپسول‌های آتش‌نشانی دارای برچسب شارژ معتبر، پین پلمب، نازل و شیلنگ بدون ترک‌خوردگی‌اند", "NFPA 10"),
                        ChecklistItemDef("f5b", "نوع ماده خاموش‌کننده (پودر، CO2، فوم، بیوورسال، کلاس K) متناسب با کلاس خطر حریق هر بخش انتخاب شده است", "NFPA 10 — ISIRI 18118"),
                        ChecklistItemDef("f5c", "کپسول‌ها روی پایه دیواری/استند استاندارد در ارتفاع ۱ تا ۱.۵ متر نصب و با تابلوی راهنما مشخص شده‌اند", "مبحث ۳ — NFPA 10"),
                        ChecklistItemDef("f5d", "شعاع دسترسی تا نزدیک‌ترین خاموش‌کننده مطابق مقررات (حداکثر ۱۵ تا ۲۳ متر) رعایت شده است", "NFPA 10"),
                        ChecklistItemDef("f5e", "کارت بازرسی ماهانه روی گردنه کپسول‌ها نصب و وزن/فشار کپسول‌های چرخ‌دار کارگاهی کنترل شده است", "NFPA 10"),
                        ChecklistItemDef("f5f", "تاریخ تست هیدرواستاتیک بدنه کپسول‌ها (هر ۵ سال) منقضی نشده و پودر کپسول کلوخه‌نشده است", "NFPA 10"),
                        ChecklistItemDef("f5g", "مقابل و اطراف کپسول‌ها کاملاً آزاد و در محیط‌های باز/خورنده دارای کاور محافظ استاندارد است", "NFPA 10"),
                        ChecklistItemDef("f5h", "خاموش‌کننده‌های CO2 فاقد ترک‌خوردگی شیپوره عایق بوده و دسته عایق ضدسرمای آن‌ها هنگام تخلیه سالم است", "NFPA 10"),
                        ChecklistItemDef("f5i", "کلیه پرسنل سایت با نحوه استفاده (تکنیک PASS) از کپسول‌های دستی آشنایی و آموزش ثبت‌شده دارند", "OSHA 1910.157"),
                        ChecklistItemDef("f5j", "برای کپسول‌های ارسال‌شده به شارژ، کپسول جایگزین موقت هم‌ظرفیت در محل نصب شده است", "NFPA 10")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. راه‌های خروج، درب‌های فرار، روشنایی و کنترل دود",
                    equipTypeFilter = "escape",
                    items = listOf(
                        ChecklistItemDef("f6", "چراغ‌های خروج اضطراری و تابلوهای EXIT در راهروها، پاگردها و بالای درب‌ها روشن و فعال‌اند", "مبحث ۳ — NFPA 101"),
                        ChecklistItemDef("f7", "درب‌های خروج اضطراری مقاوم در برابر حریق بوده، به سمت خروج باز شده و مجهز به پنیک‌بار بدون قفل زنجیری هستند", "NFPA 101 — مبحث ۳"),
                        ChecklistItemDef("f7b", "راه‌پله فرار عاری از هرگونه انبارش، کابل‌کشی غیرمجاز و مواد قابل اشتعال است", "مبحث ۳"),
                        ChecklistItemDef("f7c", "سیستم فشار مثبت راه‌پله (Pressurization) یا اگزاست دود در حالت فرمان اعلام حریق فعال می‌شود", "NFPA 92 — مبحث ۳"),
                        ChecklistItemDef("f7d", "نقشه راه‌های خروج اضطراری و محل تجمع ایمن (Muster Point) در طبقات نصب شده است", "ISO 23601"),
                        ChecklistItemDef("f7e", "جداکننده‌های دود و آتش (Fire Damper و آب‌بندی داکت‌های عبور کابل Firestop) سالم و نصب شده‌اند", "مبحث ۳"),
                        ChecklistItemDef("f7f", "آرام‌بند درب‌های دودبند، درزگیر متورم‌شونده (Intumescent Strip) و شیشه سیمی/مقاوم درب‌ها سالم‌اند", "مبحث ۳"),
                        ChecklistItemDef("f7g", "عرض راهروهای خروج، ارتفاع پله‌ها و بازگشایی قفل‌های کنترل تردد در زمان حریق کنترل شد", "NFPA 101"),
                        ChecklistItemDef("f7h", "تعداد خروجی‌های مستقل متناسب با بار تصرف طبقه و بن‌بست‌نبودن مسیرهای تخلیه رعایت شده است", "مبحث ۳"),
                        ChecklistItemDef("f7i", "سطح پله‌های فرار و رمپ‌ها دارای کفپوش ضدلغزش و نرده دستگرد استاندارد پیوسته است", "NFPA 101"),
                        ChecklistItemDef("f7j", "در واحدهای صنعتی، پوشش ضدحریق سازه (Fireproofing) و سیستم تخلیه اضطراری دود مطابق طراحی سالم است", "API 2218 — NFPA 92")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. سیستم‌های اطفاء اتوماتیک گازی (FM200 / CO2 / IG / آئروسل)",
                    equipTypeFilter = "gaseous",
                    items = listOf(
                        ChecklistItemDef("f8", "سیستم اطفاء گازی اتاق سرور/تابلو برق دارای آژیر پیش‌اخطار، فلشر، تایمر و شاسی Manual Release / Abort است", "NFPA 2001 / NFPA 12"),
                        ChecklistItemDef("f8b", "سیلندرهای گاز اطفاء دارای مهار زنجیر/کلمپ محکم، کارت وزن‌کشی/فشارسنج سالم و گواهی هیدرواستاتیک‌اند", "NFPA 2001"),
                        ChecklistItemDef("f8c", "عملکرد قطع خودکار کولر/تهویه و بسته شدن دمپرهای اتاق هم‌زمان با تشخیص دو زون (Cross-Zone) تأیید شد", "NFPA 2001"),
                        ChecklistItemDef("f8d", "تابلوی هشدار ورود هنگام تخلیه گاز و قفل ایمنی مکانیکی (Lock-off) هنگام تعمیرات داخل اتاق نصب است", "NFPA 12 / 2001"),
                        ChecklistItemDef("f8e", "دریچه تخلیه فشار بیش از حد (Pressure Relief Damper) اتاق و جهت پاشش نازل‌ها بدون مانع است", "NFPA 2001"),
                        ChecklistItemDef("f8f", "کلید انتخاب حالت اتوماتیک/دستی روی کنترل‌پنل اطفاء و سلونوئید اکتیویتور تست و کنترل شدند", "NFPA 2001"),
                        ChecklistItemDef("f8g", "درزهای کف کاذب، سقف کاذب و عبور کابل‌ها در اتاق حفاظت‌شده کاملاً با مواد حریق‌بند هوابندی شده‌اند", "NFPA 2001"),
                        ChecklistItemDef("f8h", "نازل‌های تخلیه گاز دارای کد دهانه صحیح طبق محاسبات هیدرولیک بوده و بدون خوردگی یا انسدادند", "NFPA 2001"),
                        ChecklistItemDef("f8i", "مقدار عامل اطفای موجود متناسب با حجم واقعی اتاق (شامل فضای زیر کف و بالای سقف کاذب) تایید شد", "NFPA 2001"),
                        ChecklistItemDef("f8j", "در سیستم CO2 فشار بالا، آژیر تاخیری تخلیه و قفل ایزولاسیون ورودی هنگام حضور پرسنل الزامی و فعال است", "NFPA 12")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. انبارهای صنعتی، مواد قابل اشتعال و مواد شیمیایی",
                    equipTypeFilter = "warehouse",
                    items = listOf(
                        ChecklistItemDef("f9b", "چیدمان قفسه‌های انبار دارای فاصله ایمن (حداقل ۴۵cm تا ۱m) از دتکتور/اسپرینکلر و راهروهای باز است", "NFPA 13 / 30"),
                        ChecklistItemDef("f9c", "بشکه‌ها و مخازن مایعات قابل اشتعال روی پالت نشت‌گیر (Bund) نگهداری شده و دارای برچسب MSDS هستند", "NFPA 30"),
                        ChecklistItemDef("f9d", "لیفتراک، روشنایی و تابلوهای انبار مواد اشتعال‌زا متناسب با زون خطر بوده و تهویه دود سقفی فعال است", "مبحث ۳ — NFPA 30"),
                        ChecklistItemDef("f9e", "تفکیک مواد اکسیدکننده، اسیدی، قلیایی و قابل اشتعال با دیوار حریق‌بند و برچسب‌گذاری کامل رعایت شده است", "NFPA 400"),
                        ChecklistItemDef("f9f", "سیستم ارت و هم‌بندی قفسه‌های فلزی و ظروف انتقال مایعات قابل اشتعال برقرار است", "NFPA 77"),
                        ChecklistItemDef("f9g", "دوش و چشم‌شوی اضطراری، کیت جذب نشت مواد شیمیایی و کپسول‌های چرخ‌دار متناسب در دسترس است", "OSHA 1910.151"),
                        ChecklistItemDef("f9h", "سیستم کشف حریق سریع (بیم‌دتکتور یا مکشی VESDA) در انبارهای با سقف بلند فعال و تست شده است", "NFPA 72"),
                        ChecklistItemDef("f9i", "پالت‌های چوبی و کارتن‌های خالی با فاصله ایمن خارج از محوطه بارگیری و دیوار حریق انبار دپو شده‌اند", "NFPA 1"),
                        ChecklistItemDef("f9j", "کپسول‌های خاموش‌کننده و جعبه‌های هیدرانت در تقاطع راهروهای انبار بدون انسداد پالت و با علامت شب‌تاب نصب‌اند", "مبحث ۳"),
                        ChecklistItemDef("f9k", "ممنوعیت کار گرم (جوشکاری/برشکاری) بدون مجوز Hot Work و نگهبان آتش در انبار اعمال می‌شود", "NFPA 51B")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. سیستم اطفاء فوم، مانیتور و حریق مایعات نفتی (Foam Systems)",
                    equipTypeFilter = "foam",
                    items = listOf(
                        ChecklistItemDef("fm1", "مخزن کنسانتره فوم (Bladder Tank / Atmospheric Tank) دارای سطح مایع کافی و تاریخ انقضای معتبر است", "NFPA 11"),
                        ChecklistItemDef("fm2", "کیفیت نمونه فوم (Foam Quality Test) و نسبت اختلاط (۳٪ یا ۶٪) متناسب با نوع هیدروکربن/قطبی کنترل شد", "NFPA 11"),
                        ChecklistItemDef("fm3", "شیرهای تناسب‌ساز (Proportioner)، چمبرهای فوم بالای مخزن و فوم‌میکرها بدون خوردگی و گرفتگی هستند", "NFPA 11"),
                        ChecklistItemDef("fm4", "مانیتورهای فوم/آب محوطه تانک‌فارم با چرخش روان، قفل موقعیت، و فاصله ایمن بدون مانع عملیاتی هستند", "NFPA 11 / 15"),
                        ChecklistItemDef("fm5", "سیستم خنک‌کننده رینگ آبی (Water Deluge Ring) جداره مخازن ذخیره فعال و نازل‌ها باز هستند", "NFPA 15"),
                        ChecklistItemDef("fm6", "پمپ فوم، مسیر فلاشینگ آب شستشو پس از تست و تابلوی راهنمای شیرآلات در ایستگاه فوم تکمیل است", "NFPA 11"),
                        ChecklistItemDef("fm7", "کلیه شیرهای ایزولاسیون مخزن بلادر (ورودی آب، خروجی فوم، ونت و درین) دارای برچسب وضعیت باز/بسته صحیح‌اند", "NFPA 11"),
                        ChecklistItemDef("fm8", "جداکننده‌های بخار شیشه‌ای (Vapor Seal) در چمبر فوم مخازن سقف ثابت سالم و بدون شکستگی‌اند", "NFPA 11"),
                        ChecklistItemDef("fm9", "هیدرانت‌ها و اتصال سیامی تزریق فوم از بیرون محوطه دایک تانک‌فارم قابل دسترسی خودروی آتش‌نشانی‌اند", "NFPA 11 / 30"),
                        ChecklistItemDef("fm10", "در سکوهای بارگیری تانکر، اسپرینکلر فوم-آب (Deluge) با دتکتور شعله UV/IR و شاسی دستی تست شدند", "NFPA 16")
                    )
                ),
                ChecklistSectionDef(
                    title = "۹. سیستم اطفاء هود آشپزخانه صنعتی و رستوران (Wet Chemical)",
                    equipTypeFilter = "kitchen_hood",
                    items = listOf(
                        ChecklistItemDef("kh1", "نازل‌های اطفاء بالای اجاق، گریل، سرخ‌کن و داخل داکت هود با زاویه دقیق و درپوش تمیز محافظتی نصب‌اند", "NFPA 96 / NFPA 17A"),
                        ChecklistItemDef("kh2", "لینک‌های حرارتی (Fusible Links) داخل هود و داکت تمیز، فاقد چربی‌گرفتگی و دارای تاریخ تعویض معتبرند", "NFPA 17A"),
                        ChecklistItemDef("kh3", "شستی آزادسازی دستی (Manual Pull Station) در مسیر خروج آشپزخانه (فاصله ۳ تا ۶ متری) در دسترس است", "NFPA 17A"),
                        ChecklistItemDef("kh4", "عملکرد قطع خودکار شیر برقی گاز و برق تجهیزات پخت‌وپز زیر هود هم‌زمان با فعال‌شدن سیستم تست شد", "NFPA 96"),
                        ChecklistItemDef("kh5", "سیلندر عامل شیمیایی مرطوب با فشار سبز و کپسول دستی کلاس K در فاصله کمتر از ۹ متر از تجهیزات پخت موجود است", "NFPA 10 / 96"),
                        ChecklistItemDef("kh6", "فیلترهای چربی‌گیر (Baffle Filters) سالم، در زاویه ۴۵ درجه نصب و برنامه شستشوی دوره‌ای داکت‌ها مستند است", "NFPA 96"),
                        ChecklistItemDef("kh7", "فن اگزاست هود پس از فعال‌شدن اطفاء (طبق طراحی تاییدشده سیستم) در وضعیت صحیح باقی می‌ماند و دمپر ورودی بسته می‌شود", "NFPA 96"),
                        ChecklistItemDef("kh8", "تجهیزات پخت‌زیر هود بدون جابجایی از زیر محور نازل‌ها و دارای خط‌کشی جایگاه ثابت روی کف هستند", "NFPA 17A"),
                        ChecklistItemDef("kh9", "پتوی ضدحریق استاندارد (Fire Blanket) در آشپزخانه در دسترس و دارای دستورالعمل نصب‌شده است", "مبحث ۳"),
                        ChecklistItemDef("kh10", "سیم‌بکسل داخل لوله‌های محافظ لینک حرارتی بدون خم‌شدگی و آزاد از گیر مکانیکی بررسی شد", "NFPA 17A")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۰. تابلوهای برق حریق، یکپارچه‌سازی و ایمنی عملکرد",
                    equipTypeFilter = FIRE_ALL,
                    items = listOf(
                        ChecklistItemDef("fg5", "تغذیه سیستم‌های ایمنی حریق بدون قطع شدن هنگام قطع کلید اصلی ساختمان (کلید اختصاصی قرمز) برقرار است", "مبحث ۳ و ۱۳"),
                        ChecklistItemDef("fg6", "فرمان قطع هواسازها، دمپرهای آتش، آسانسور به طبقه همکف و بازشدن درب‌های کنترل دسترسی با حریق هماهنگ است", "NFPA 72"),
                        ChecklistItemDef("fg7", "شیرهای اصلی، تجهیزات پمپ‌خانه و پنل‌ها دارای علائم شناسایی، پلاک راهنما و روشنایی اضطراری هستند", "NFPA 25"),
                        ChecklistItemDef("fg8", "مانیتورینگ خطاها و آلارم‌های حریق در اتاق کنترل ۲۴ ساعته / نگهبانی برقرار و تست شده است", "NFPA 72"),
                        ChecklistItemDef("fg9", "سیستم ارت و حفاظت اضافه ولتاژ (SPD) روی پنل‌ها و تابلوهای کنترل پمپ حریق نصب و سالم است", "مبحث ۱۳")
                    )
                )
            )
        ),


        // ==================== 3. LIFTING & CRANES ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "lifting",
            name = "جرثقیل و لیفتراک",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی فنی و آزمون بار ماشین‌آلات بالابری",
            subItems = listOf(
                ServiceSubItem("بازرسی چشمی، NDT قلاب و تست بار استاتیک/دینامیک", 24_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("equipmentType", "نوع تجهیز بالابری", "sel", listOf("جرثقیل متحرک (موبایل)", "جرثقیل برجی (تاورکرین)", "جرثقیل سقفی", "جرثقیل دروازه‌ای", "لیفتراک / ریچتراک", "بالابر کارگاهی / MEWP", "تله‌هندلر", "ادوات باربرداری")),
                SpecFieldDef("swl", "ظرفیت اسمی (تن / کیلوگرم - SWL)", "text"),
                SpecFieldDef("boomLength", "طول بوم / ارتفاع دکل / دهانه (m)", "text"),
                SpecFieldDef("driveType", "نوع محرکه", "sel", listOf("برقی", "دیزل", "گازسوز (LPG/CNG)", "ترکیبی", "سایر")),
                SpecFieldDef("maker", "سازنده", "text"),
                SpecFieldDef("serial", "شماره سریال / پلاک", "text"),
                SpecFieldDef("yearBuilt", "سال ساخت", "text"),
                SpecFieldDef("hourMeter", "ساعت کارکرد", "text"),
                SpecFieldDef("location", "محل استقرار / تگ", "text")
            ),
            tests = listOf(
                TestTemplateDef("تست بار دینامیک (110% SWL) و عملکرد ترمزها در تمام جهات", "ton", ">=", "0", "overhead,jib,mobile,tower,forklift,hoist,telehandler"),
                TestTemplateDef("تست بار استاتیک (125% SWL) به مدت ۱۰ دقیقه", "ton", ">=", "0", LIFT_ALL),
                TestTemplateDef("میزان افت بار در تست نگهداشت استاتیک / ترمز (۱۰ دقیقه)", "mm", "<=", "0", LIFT_ALL),
                TestTemplateDef("خیز تیر اصلی زیر بار نامی (نسبت به دهانه L/800)", "mm", "<=", "15", "overhead,jib"),
                TestTemplateDef("لقی و سایش دهانه قلاب (حداکثر افزایش مجاز نسبت به اسم)", "%", "<=", "10", "overhead,jib,mobile,tower,hoist,slings"),
                TestTemplateDef("آزمون غیرمخرب قلاب، زین و شگل‌های باربرداری (NDT: PT / MT)", "", "manual", "فاقد ترک و تغییر شکل", LIFT_ALL),
                TestTemplateDef("تعداد مفتول بریده سیم‌بکسل در طول یک گام (6d)", "عدد", "<=", "3", "overhead,jib,mobile,tower,hoist,slings"),
                TestTemplateDef("کاهش قطر سیم‌بکسل بر اثر سایش و خوردگی", "%", "<=", "7", "overhead,jib,mobile,tower,hoist,slings"),
                TestTemplateDef("هم‌محوری و انحراف طولی حرکت پل و کالسکه روی ریل", "mm", "<=", "10", "overhead,jib"),
                TestTemplateDef("تراز و سایش ریل / مسیر حرکت و استاپرهای انتهایی", "", "manual", "مطابق سازنده و محکم", "overhead,jib,tower"),
                TestTemplateDef("تست گشتاور پیچ‌های پایه دکل و سکشن‌های تاورکرین", "", "manual", "تأیید مطابق جدول سازنده", "tower"),
                TestTemplateDef("انحراف دکل از قائم (شاغولی)", "mm/m", "<=", "4", "tower,hoist"),
                TestTemplateDef("تست سرعت باد مجاز و عملکرد بادسنج (Anemometer) تاورکرین", "km/h", "<=", "72", "tower"),
                TestTemplateDef("عملکرد لیمیت‌سوئیچ چرخش، ترولی و محدودکننده لنگر (Moment Limiter)", "", "manual", "قطع در حد مجاز", "tower,jib"),
                TestTemplateDef("عملکرد لیمیت‌سوئیچ بالا/پایین، Anti-Two-Block و E-Stop", "", "manual", "توقف ایمن بدون لغزش", "overhead,jib,mobile,tower,hoist,telehandler"),
                TestTemplateDef("تست محدودکننده اضافه‌بار (Overload Limiter) در ۱۱۰٪ ظرفیت", "", "manual", "قطع فرمان بالابری", "overhead,jib,hoist"),
                TestTemplateDef("عملکرد شاخص لحظه بار و گشتاور (LMI / RCI) و سنسور طول بوم", "", "manual", "هشدار در ۹۰٪ و قطع در ۱۰۵٪", "mobile,tower,telehandler"),
                TestTemplateDef("دقت نشانگر زاویه / شعاع بوم نسبت به مقدار واقعی", "%", "<=", "5", "mobile,tower,telehandler"),
                TestTemplateDef("تست افت فشار جک‌های تعادل (Outriggers) و جک بوم در ۱۰ دقیقه", "mm", "<=", "5", "mobile,telehandler"),
                TestTemplateDef("سیستم سوخت (دیزل / LPG): بازبینی نشتی خطوط، کپسول و رگولاتور", "", "manual", "بدون نشتی و ایمن", "mobile,forklift,telehandler"),
                TestTemplateDef("ضخامت شاخک لیفتراک / تله‌هندلر در پاشنه (% از ضخامت اولیه)", "%", ">=", "90", "forklift,telehandler"),
                TestTemplateDef("اختلاف ارتفاع نوک دو شاخک (نسبت به طول شاخک)", "mm", "<=", "10", "forklift,telehandler"),
                TestTemplateDef("تست افت فشار جک دکل با بار نامی در ۱۰ دقیقه", "mm", "<=", "25", "forklift,telehandler"),
                TestTemplateDef("عملکرد ترمز سرویس و ترمز پارک لیفتراک/تله‌هندلر در شیب ۱۵٪", "", "manual", "توقف و نگهداشت کامل", "forklift,telehandler"),
                TestTemplateDef("آزمون عملکرد حسگر صندلی اپراتور (OPSS) و قطع حرکت در ترک صندلی", "s", "<=", "3", "forklift"),
                TestTemplateDef("تست سایش زنجیرهای دکل لیفتراک (میزان کشیدگی مجاز در گام)", "%", "<=", "3", "forklift"),
                TestTemplateDef("سطح فشار صوتی در کابین اپراتور لیفتراک / جرثقیل", "dB", "<=", "85", "mobile,forklift,telehandler"),
                TestTemplateDef("تست سیستم کاهش سرعت اضطراری، پاراشوت و ترمز وینچ بالابر", "", "manual", "عملکرد ایمن بدون سریدن", "hoist"),
                TestTemplateDef("تست بار کششی اثباتی اسلینگ / اسپردر بیم (Proof Load 2x WLL)", "ton", ">=", "0", "slings"),
                TestTemplateDef("افزایش طول زنجیر باربر یا سایش لینک‌ها در نقطه تماس", "%", "<=", "5", "slings,hoist"),
                TestTemplateDef("اندازه‌گیری افزایش دهانه شگل‌ها (D/Bow) و تغییر شکل پین", "%", "<=", "10", "slings"),
                TestTemplateDef("بررسی سلامت دوخت، نخ ایمنی و انعطاف اسلینگ تسمه‌ای (Webbing)", "", "manual", "بدون بریدگی، گره یا سوختگی", "slings"),
                TestTemplateDef("تست تداوم ارت ریل، بدنه و تابلو برق جرثقیل", "Ω", "<=", "0.1", "overhead,jib,tower,hoist")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مدارک فنی، گواهینامه اپراتور، پلاک ظرفیت و سوابق نگهداری",
                    equipTypeFilter = LIFT_ALL,
                    items = listOf(
                        ChecklistItemDef("lf1", "پلاک ظرفیت (SWL/WLL)، جدول بار (Load Chart)، دفترچه تعمیرات و گواهینامه معتبر اپراتور موجود است", "ASME B30.2 / B56.1"),
                        ChecklistItemDef("lf1b", "گزارش آزمون‌های دوره‌ای، کالیبراسیون سنسورهای وزن/گشتاور و سوابق NDT سالانه ثبت شده است", "ISO 9927 — OSHA 1910.179"),
                        ChecklistItemDef("lf2d", "سازه اصلی، تیرها، جوش‌های باربر، پیچ‌های اتصال و ریل‌ها فاقد ترک، خمش یا خوردگی ساختاری‌اند", "FEM 1.001 — ISO 9927"),
                        ChecklistItemDef("lf2e", "کلیه شگل‌ها، قلاب‌ها، پین‌ها و اتصالات واسط دارای مشخصات حک‌شده ظرفیت و بدون تغییر شکل‌اند", "ASME B30.26"),
                        ChecklistItemDef("lf2g", "چک‌لیست بازرسی روزانه پیش از کار (Pre-Use Inspection) توسط اپراتور به‌صورت مستمر تکمیل می‌شود", "OSHA 1910.179")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. سیم‌بکسل، زنجیر، قرقره و درام بالابری",
                    equipTypeFilter = "overhead,jib,mobile,tower,hoist,telehandler",
                    items = listOf(
                        ChecklistItemDef("lf2", "سیم‌بکسل / زنجیر بالابر فاقد پارگی مفتول بیش از حد مجاز، له‌شدگی (Birdcaging) یا پیچ‌خوردگی است", "ISO 4309"),
                        ChecklistItemDef("lf2b", "شیار قرقره‌ها و درام بدون سایش نامتقارن بوده و حداقل ۳ دور سیم‌بکسل رزرو روی درام باقی است", "ASME B30.2"),
                        ChecklistItemDef("lf2c", "بست انتهای سیم‌بکسل (گوه/کرپی/پرس)، راهنمای سیم‌بکسل (Rope Guide) و مهار انتهایی بدون لقی است", "ASME B30.2"),
                        ChecklistItemDef("lf2f", "کلیه قرقره‌های متحرک و ثابت دارای حفاظ جلوگیری از بیرون‌افتادن سیم‌بکسل (Rope Guard) هستند", "ASME B30.5")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. جرثقیل سقفی، دروازه‌ای و نیم‌دروازه‌ای",
                    equipTypeFilter = "overhead",
                    items = listOf(
                        ChecklistItemDef("lf3", "قلاب دارای ضامن ایمنی (Safety Latch) فنردار سالم، بلبرینگ روان و بدون ترک سطحی است", "ASME B30.10"),
                        ChecklistItemDef("lf4", "کلید توقف اضطراری (E-Stop)، قطع‌کن حد بالا/پایین و سیستم Anti-Two-Block فعال است", "ASME B30.2"),
                        ChecklistItemDef("lf4a", "محدودکننده اضافه‌بار (Overload Limiter) و لیمیت‌سوئیچ انتهای مسیر پل و کالسکه سالم و تنظیم‌اند", "ASME B30.2"),
                        ChecklistItemDef("lf4b", "ریموت کنترل / پندنت دارای برچسب جهت حرکت واضح، استرین‌ریلیف کابل و آژیر اخطار حرکت است", "ASME B30.16"),
                        ChecklistItemDef("lf4c", "ضربه‌گیرهای انتهای ریل (End Stops / Buffers) و خط برق‌رسان شینه/فستون عایق‌بندی سالم دارند", "آیین‌نامه وسایل باربری"),
                        ChecklistItemDef("lf4d", "ترمزهای الکترومغناطیسی بالابر، ترولی و طولی بدون سایش لنت، لقی یا نشتی روغن عمل می‌کنند", "ASME B30.2"),
                        ChecklistItemDef("lf4o1", "در جرثقیل دروازه‌ای فضای باز، گیره مهار باد (Storm Clamp)، پاک‌کن ریل و آژیر حرکت روی ریل سالم‌اند", "FEM 1.001"),
                        ChecklistItemDef("lf4o2", "مسیر دسترسی تعمیراتی بالای پل، نردبان و پلتفرم سرویس دارای نرده محافظ و کلید ایزولاتور اصلی قفل‌شونده است", "OSHA 1910.179"),
                        ChecklistItemDef("lf4o3", "گاورنر/قرقره‌های کالسکه، چرخ‌های راه‌انداز بدون لب‌پریدگی فلنج و تراز ریل حمال بدون لقی بست‌هاست", "ISO 12488"),
                        ChecklistItemDef("lf4o4", "سیستم ضدبرخورد لیزری/سوئیچی در سالن‌های دارای دو جرثقیل هم‌ریل به درستی تست شده است", "ASME B30.2")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. جرثقیل بازویی (Jib)، ستونی و مونوریل",
                    equipTypeFilter = "jib",
                    items = listOf(
                        ChecklistItemDef("lj1", "انکربولت‌های پایه ستون یا براکت اتصال دیوار/ستون سالن بدون ترک و لقی محکم شده‌اند", "ASME B30.11"),
                        ChecklistItemDef("lj2", "محدودکننده زاویه چرخش بوم (Slew Stops) و ترمز چرخش در موقعیت مناسب تنظیم و سالم است", "ASME B30.11"),
                        ChecklistItemDef("lj3", "تیر I یا پروفیل مونوریل فاقد سایش فلنج زیر چرخ ترولی و مجهز به ضربه‌گیر انتهای مسیر است", "ASME B30.11"),
                        ChecklistItemDef("lj4", "زنجیر باربر یا سیم‌بکسل بالابر برقی/بادی، کیسه جمع‌کن زنجیر و قلاب ایمنی ضامن‌دار سالم‌اند", "ASME B30.16"),
                        ChecklistItemDef("lj5", "خط تغذیه فستون، کلید قطع اضطراری روی پندنت و لیمیت‌سوئیچ‌های حد بالا و پایین تست شدند", "ASME B30.11"),
                        ChecklistItemDef("lj6", "جوش‌های ساپورت گردون، پین لولا و برچسب ظرفیت اسمی در هر دو سمت بوم خوانا و سالم‌اند", "ASME B30.11"),
                        ChecklistItemDef("lj7", "رولربرینگ/تراست‌برینگ محور گردان بازو دارای گریس‌کاری مناسب و بدون لقی محوری بیش از حد است", "ASME B30.11"),
                        ChecklistItemDef("lj8", "در بالابرهای بادی (Pneumatic)، شیلنگ تغذیه، واحد مراقبت و ترمز هوا به درستی عمل می‌کنند", "ASME B30.16"),
                        ChecklistItemDef("lj9", "حفاظ ضدسقوط چرخ‌های ترولی از روی لبه تیر و کلید ایزولاتور اصلی برق روی پایه جرثقیل نصب است", "ASME B30.11"),
                        ChecklistItemDef("lj10", "در سیستم مونوریل چندشاخه، سوئیچ تغییر مسیر (Track Switch) دارای قفل ایمن و سپر انتهای مسیر باز است", "ASME B30.11")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. جرثقیل موبایل، ماشینی و بوم‌خشک",
                    equipTypeFilter = "mobile",
                    items = listOf(
                        ChecklistItemDef("lf4e", "جک‌های تعادل (Outriggers)، قفل مکانیکی/هیدرولیکی و صفحات زیرجک روی بستر مستحکم مستقرند", "ASME B30.5"),
                        ChecklistItemDef("lf4f", "نشانگر زاویه/طول بوم، تراز حبابی و سیستم نمایشگر گشتاور (LMI) دارای کالیبراسیون معتبر است", "ASME B30.5"),
                        ChecklistItemDef("lf4g", "بوق، آینه، دوربین دید نقطه کور، کپسول اطفای داخل کابین و برچسب فاصله حریم برق هوایی موجود است", "OSHA 1926.1400"),
                        ChecklistItemDef("lf4m", "جک‌های تلسکوپی بوم، پین‌های لولا، شیلنگ‌های هیدرولیک و ترمز گردون بدون نشتی و لقی‌اند", "ASME B30.5"),
                        ChecklistItemDef("lf4m2", "چراغ اخطار ۳ رنگ خارجی ظرفیت (Load Moment Indicator Lights) روی کابین سالم و قابل رویت است", "ASME B30.5"),
                        ChecklistItemDef("lf4m3", "سیستم Anti-Two-Block در سر بوم اصلی و جیب (در صورت نصب) و قفل گردون در جابجایی سالم است", "ASME B30.5"),
                        ChecklistItemDef("lf4m4", "لاستیک‌ها، فشار باد، ترمز حرکت جاده‌ای، چراغ‌های ترافیکی و گارد اگزوز سالم‌اند", "ASME B30.5"),
                        ChecklistItemDef("lf4m5", "اسلایدهای تفلونی داخل سکشن‌های بوم تلسکوپی و شیرهای قفل‌شونده (Holding Valves) هیدرولیک سالم‌اند", "ASME B30.5"),
                        ChecklistItemDef("lf4m6", "تابلوی ظرفیت بار بر اساس شعاع کاری، طول بوم و درصد بازشدن جک‌ها خوانا داخل کابین نصب است", "ASME B30.5"),
                        ChecklistItemDef("lf4m7", "جایگاه وزنه تعادل متحرک (Counterweight) و پین‌های قفل ایمن آن بدون ترک و لقی‌اند", "ASME B30.5")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. تاورکرین (جرثقیل برجی)",
                    equipTypeFilter = "tower",
                    items = listOf(
                        ChecklistItemDef("lf4h", "بادسنج (آنمومتر)، چراغ هشدار هوانوردی در نوک دکل و سیستم ارت صاعقه‌گیر دکل کنترل شدند", "EN 14439"),
                        ChecklistItemDef("lf4t1", "فونداسیون، انکرها، پیچ‌های سکشن‌ها و مهارهای کمربندی به ساختمان مطابق نقشه مهندسی کنترل شدند", "ASME B30.3"),
                        ChecklistItemDef("lf4t2", "وزنه‌های تعادل (Counterweight) کامل، بدون ترک و با بست ایمنی روی کانترجیب مهار شده‌اند", "EN 14439"),
                        ChecklistItemDef("lf4t3", "لیمیت‌سوئیچ‌های لحظه لنگر، اضافه‌بار، جلو/عقب شاریوت و سیستم ضدبرخورد (Anti-Collision) فعال‌اند", "EN 14439"),
                        ChecklistItemDef("lf4t4", "نردبان صعود با سبد ایمنی یا لایف‌لاین عمودی، پلتفرم‌های استراحت و کلید قطع باد (Weathervane) سالم‌اند", "ASME B30.3"),
                        ChecklistItemDef("lf4t5", "کابین اپراتور دارای شیشه سالم، برف‌پاک‌کن، دید واضح، کپسول اطفاء و اینترکام ارتباط با ریگر است", "EN 14439"),
                        ChecklistItemDef("lf4t6", "مسیر ریل تاورکرین ریلی تراز، مجهز به گیره ریل و ضربه‌گیر فنری/هیدرولیکی انتهای مسیر است", "EN 14439"),
                        ChecklistItemDef("lf4t7", "کلید آزادسازی ترمز گردون در زمان بیکاری (Free-Slewing Mode) برای جلوگیری از واژگونی در باد شدید فعال است", "EN 14439"),
                        ChecklistItemDef("lf4t8", "سنسورهای کنترل شل‌شدن سیم‌بکسل و حفاظت ترمینال‌های تابلوی برق بالا علیه رطوبت سالم‌اند", "ASME B30.3"),
                        ChecklistItemDef("lf4t9", "نقاط ممنوعه پرواز بار بالای معابر عمومی/تاسیسات برق در سیستم Zoning (Zone Protection) محدود شده است", "EN 14439")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. لیفتراک، ریچتراک و استکر انبار",
                    equipTypeFilter = "forklift",
                    items = listOf(
                        ChecklistItemDef("lf5", "کمربند ایمنی، سنسور حضور اپراتور صندلی، حفاظ بالاسری (FOPS) و توری تکیه‌گاه بار سالم‌اند", "ASME B56.1"),
                        ChecklistItemDef("lf6", "شاخک‌ها بدون ترک جوش در پاشنه، انحراف ارتفاع نوک و دارای پین قفل سالم روی کریج هستند", "ISO 5057"),
                        ChecklistItemDef("lf7", "ترمز دستی و پایی، فرمان‌پذیری، شیلنگ‌های دکل و زنجیرهای لیفت دکل بدون نشتی و پارگی‌اند", "ASME B56.1"),
                        ChecklistItemDef("lf7b", "چراغ جلو/عقب، چراغ گردان، چراغ خط آبی اخطار (Blue Spot)، بوق دنده‌عقب و آینه سالم‌اند", "OSHA 1910.178"),
                        ChecklistItemDef("lf7c", "تایرها بدون بریدگی عمیق/فشار نامتوازن بوده و در لیفتراک برقی باتری/پلاگ بدون سولفات و نشتی است", "ASME B56.1"),
                        ChecklistItemDef("lf7d", "در لیفتراک گازسوز/دوگانه‌سوز بست کپسول LPG، شیلنگ، نشت‌یابی رگولاتور و اگزوز جرقه‌گیر کنترل شد", "NFPA 505"),
                        ChecklistItemDef("lf7e", "نمودار ظرفیت بار بر حسب مرکز ثقل و ارتفاع بالابری (Capacity Plate) خوانا و مطابق اتچمنت نصب است", "ASME B56.1"),
                        ChecklistItemDef("lf7f", "سیستم جلوگیری از قفل شدن چرخ یا شیر محدودکننده سرعت پایین‌آمدن بار در پارگی شیلنگ (Flow Limiter) سالم است", "ISO 3691-1"),
                        ChecklistItemDef("lf7g", "اهرم‌های هیدرولیک بالابری/تیلت/سایدشیفت دارای برچسب جهت عملکرد و فنر برگشت خودکار به مرکزند", "ASME B56.1"),
                        ChecklistItemDef("lf7h", "کپسول آتش‌نشانی شارژشده روی پایه ثابت لیفتراک و برچسب خطرات نقطه کور نصب شده است", "OSHA 1910.178")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. بالابر کارگاهی، وینچ و پلتفرم بالابر",
                    equipTypeFilter = "hoist",
                    items = listOf(
                        ChecklistItemDef("lh1", "سنسور اضافه بار، کلید توقف اضطراری بالا/پایین و شیر پایین‌آورنده دستی در قطع برق تست شدند", "EN 280 / EN 12158"),
                        ChecklistItemDef("lh2", "درب/گیت ورودی سبد دارای قفل اینترلاک الکتریکی، نرده ۱۱۵ سانتی‌متر و قرنیز پاخور سالم است", "OSHA 1926.453"),
                        ChecklistItemDef("lh3", "سیستم جلوگیری از واژگونی (Pothole Protection / Outriggers) و سنسور شیب (Tilt Alarm) فعال است", "ANSI A92.20"),
                        ChecklistItemDef("lh4", "درام وینچ دارای گارد حفاظتی بوده و سیستم پاراشوت / ترمز ایمنی بالابر مصالح/نفر تست شده است", "EN 12158"),
                        ChecklistItemDef("lh5", "مکانیسم دنده‌شانه (Rack & Pinion) یا دکل راهنما، مهار به سازه در طبقات و اینترلاک درب طبقات سالم‌اند", "EN 12158"),
                        ChecklistItemDef("lh6", "کابل تغذیه جمع‌شونده (Cable Basket/Guide) و تراز تابلو فرمان طبقات بدون آسیب‌دیدگی‌اند", "EN 12159"),
                        ChecklistItemDef("lh7", "بافرهای فنری/لاستیکی پایین دکل بالابر و میکروسوئیچ‌های حد بالا و پایین مسیر سالم‌اند", "EN 12159"),
                        ChecklistItemDef("lh8", "گیج و پلاک ظرفیت مجاز (نفر + بار) روی سبد/کابین بالابر خوانا و بدون ابهام نصب است", "EN 12158"),
                        ChecklistItemDef("lh9", "پیچ‌های مهاری سکشن‌های دکل بالابر (Mast Bolts) کامل، با گشتاور استاندارد و بدون خوردگی‌اند", "EN 12159"),
                        ChecklistItemDef("lh10", "در وینچ‌های کششی کارگاهی، نگهدارنده جغجغه (Pawl) و ترمز خودکار نگهداری بار بدون سایش عمل می‌کنند", "ASME B30.7")
                    )
                ),
                ChecklistSectionDef(
                    title = "۹. تله‌هندلر (Telehandler) و بالابر تلسکوپی چرخ‌دار",
                    equipTypeFilter = "telehandler",
                    items = listOf(
                        ChecklistItemDef("th1", "نمودار بار اختصاصی تله‌هندلر متناسب با زاویه بوم، کشیدگی تلسکوپ و اتچمنت (شاخک/سبد/قلاب) در کابین موجود است", "EN 1459 — ANSI B56.6"),
                        ChecklistItemDef("th2", "شاخص پایداری طولی و LMI با آلارم صوتی/نوری و قفل‌کن حرکات خطرناک در آستانه واژگونی فعال است", "EN 15000"),
                        ChecklistItemDef("th3", "جک‌های تثبیت‌کننده جلو، تراز عرضی شاسی (Frame Leveling) و قفل دیفرانسیل بدون نشتی عمل می‌کنند", "ANSI B56.6"),
                        ChecklistItemDef("th4", "پدهای لغزنده تلسکوپی بوم، شیلنگ‌های داخلی بوم، پین کوییک‌کوپلر و قفل اتچمنت سالم‌اند", "ISO 10896"),
                        ChecklistItemDef("th5", "کابین دارای تاییدیه محافظت در برابر واژگونی و سقوط اجسام (ROPS/FOPS)، کمربند ایمنی و دید کافی است", "ISO 3471 / 3449"),
                        ChecklistItemDef("th6", "در صورت استفاده با سبد نفربر، اینترلاک قفل انتقال، کنترل از داخل سبد و شیر قطع اضطراری تست شدند", "ASME B56.6"),
                        ChecklistItemDef("th7", "انتخابگر نوع فرمان‌پذیری (چرخ جلو، چهارچرخ و خرچنگی) و هم‌راستایی محورها به درستی عمل می‌کند", "ANSI B56.6"),
                        ChecklistItemDef("th8", "بوق دنده‌عقب، چراغ گردان، چراغ کار شب و دوربین دید عقب/راست بوم سالم‌اند", "EN 1459"),
                        ChecklistItemDef("th9", "ساختار شاخک‌ها/اسلینگ اتچمنت قلاب تله‌هندلر بدون ترک و دارای پین ضامن قفل‌شونده است", "ISO 10896"),
                        ChecklistItemDef("th10", "ترمز پارک خودکار هنگام توقف و آژیر دنده‌عقب/نزدیک‌شدن بوم به خطوط برق بررسی شدند", "ANSI B56.6")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۰. ادوات باربرداری، اسلینگ، شگل و اسپردر (Rigging Gear)",
                    equipTypeFilter = "slings",
                    items = listOf(
                        ChecklistItemDef("slg1", "تمامی اسلینگ‌های سیمی، زنجیری و تسمه‌ای (Webbing/Round) دارای تگ فلزی/دوختی خوانای WLL در زوایای مختلف‌اند", "ASME B30.9"),
                        ChecklistItemDef("slg2", "اسلینگ‌های تسمه‌ای پلی‌استری فاقد بریدگی لبه‌ها، سوختگی، گره‌زدگی، پوسیدگی UV یا دیده‌شدن نخ قرمز ایمنی‌اند", "EN 1492-1"),
                        ChecklistItemDef("slg3", "اسلینگ‌های زنجیری دارای گرید مشخص (G80/G100) بوده و لینک‌ها فاقد کشیدگی، ترک، سایش >۱۰٪ یا جوش‌کاری غیرمجازند", "EN 818-4"),
                        ChecklistItemDef("slg4", "شگل‌های D و کمانی (Bow/Anchor) دارای پین اصلی هم‌گرید، قفل اشپیل/مهره کامل و بدون بازشدگی دهانه >۱۰٪ هستند", "ASME B30.26"),
                        ChecklistItemDef("slg5", "اسپردر بیم‌ها، کلیدهای ورق‌گیر (Plate Clamps)، آیبولت‌ها و اتصالات چرخان دارای محاسبات مهندسی و تاریخ تست NDT معتبرند", "ASME B30.20"),
                        ChecklistItemDef("slg6", "گوشه‌گیرها/ضربه‌گیرهای محافظ اسلینگ (Edge Protectors) و قفسه نگهداری استاندارد ادوات باربرداری در محل موجود است", "ASME B30.9"),
                        ChecklistItemDef("slg7", "اسلینگ‌های سیم‌بکسلی پرس‌شده (Flemish Eye / Sleeve) فاقد ترک‌خوردگی روی فرول آلومینیومی/فولادی و له‌شدگی‌اند", "ISO 7531"),
                        ChecklistItemDef("slg8", "آیبولت‌های چرخان (Swivel Hoist Rings) دارای گشتاور سفت‌شدگی صحیح و پیچ با گرید استاندارد بدون لقی‌اند", "ASME B30.26"),
                        ChecklistItemDef("slg9", "ادوات معیوب یا فاقد تگ شناسایی فوراً با تگ قرمز خارج از سرویس (Quarantine) از کارگاه جمع‌آوری می‌شوند", "ASME B30.9"),
                        ChecklistItemDef("slg10", "تطابق زاویه بستن اسلینگ‌ها (حداقل ۴۵-۶۰ درجه افقی) و ضریب کاهش ظرفیت در جدول باربرداری رعایت شده است", "ASME B30.9")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۱. ایمنی محیط کار و عملیات باربرداری (Rigging & Site Safety)",
                    equipTypeFilter = LIFT_ALL,
                    items = listOf(
                        ChecklistItemDef("lf8", "مسیر حرکت و محدوده باربرداری خط‌کشی‌شده، تسطیح و از تردد عابرین پیاده و نقاط کور تفکیک شده است", "OSHA 1910.178"),
                        ChecklistItemDef("lf9", "عملیات تحت هدایت ریگر/علامت‌دهنده مجاز، با طناب راهنمای بار (Tag Line) و بدون عبور بار از بالای سر افراد انجام می‌شود", "ASME B30"),
                        ChecklistItemDef("lf10", "حریم ایمن از خطوط برق هوایی و تأسیسات زیرزمینی (گود/کانال زیر جک‌ها) رعایت و علامت‌گذاری شده است", "OSHA 1926.1408"),
                        ChecklistItemDef("lf11", "در باربرداری‌های سنگین/بحرانی (Critical Lift بالای ۷۵٪ ظرفیت)، طرح باربرداری (Lift Plan) تاییدشده موجود است", "ASME B30.5"),
                        ChecklistItemDef("lf12", "تجهیزات ایمنی فردی تیم ریگر (کلاه، دستکش چرمی مقاوم، کفش ایمنی، جلیقه شب‌تاب و بی‌سیم) کامل است", "OSHA 1926")
                    )
                )
            )
        ),

        // ==================== 4. ELEVATOR & ESCALATOR ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "elevator",
            name = "آسانسور و پله‌برقی",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی ایمنی و استاندارد آسانسور و پله‌برقی",
            subItems = listOf(
                ServiceSubItem("بازرسی چاه، موتورخانه، گاورنر و پاراشوت", 22_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("equipmentType", "نوع تجهیز", "sel", listOf("آسانسور کششی (با موتورخانه)", "آسانسور کششی MRL", "آسانسور هیدرولیک", "آسانسور باربر / کارگاهی", "پله‌برقی / پیاده‌رو متحرک", "بالابر کوچک‌بر / هم‌سطح‌ساز")),
                SpecFieldDef("inspectionKind", "نوع بازرسی استاندارد", "sel", listOf("بازرسی اولیه (تأییدیه استاندارد)", "بازرسی ادواری سالانه", "بازرسی پس از تعمیرات اساسی", "بازرسی پس از حادثه")),
                SpecFieldDef(
                    "appliedStandard",
                    "استاندارد مرجع ملاک عمل",
                    "combo",
                    listOf(
                        "INSO 6303-20 / 6303-50",
                        "INSO 6303-1 (پیوست ث — آسانسورهای کششی موجود)",
                        "INSO 6303-2 / 6303-20",
                        "INSO 6303-2 (پیوست ث — هیدرولیک موجود)",
                        "INSO 6303-1 (پیوست ث) / INSO 12961",
                        "INSO 6303-20 / INSO 12961",
                        "INSO 13836-1 (پله‌برقی — بازرسی اولیه)",
                        "INSO 13836-2 / INSO 22517 (پله‌برقی موجود)",
                        "INSO 6303-3 / EN 1570-1 (غذابر)",
                        "INSO 6303-3 (پیوست ث — غذابر موجود)",
                        "مبحث ۱۵ مقررات ملی (ویرایش سوم)"
                    )
                ),
                SpecFieldDef("trackingNoInso", "کد رهگیری سامانه مدیریت بازرسی / شناسه یکتا", "text"),
                SpecFieldDef("capacityKg", "ظرفیت نامی (نفر / کیلوگرم)", "text"),
                SpecFieldDef("speed", "سرعت نامی (m/s)", "text"),
                SpecFieldDef("stops", "تعداد توقف / ارتفاع طبقات", "text"),
                SpecFieldDef("travel", "طول مسیر حرکت / ارتفاع بالابری (m)", "text"),
                SpecFieldDef("driveType", "نوع سیستم محرکه", "sel", listOf("گیرلس (Gearless / PMSM)", "گیربکس‌دار (Geared)", "هیدرولیک مستقیم", "هیدرولیک غیرمستقیم (۲:۱)", "موتور دنده‌ای پله‌برقی", "چرخ‌دنده شانه (Rack & Pinion)")),
                SpecFieldDef("suspensionRatio", "ضریب تعلیق / تعداد سیم‌بکسل", "combo", listOf("1:1 (تعلیق مستقیم)", "2:1 (تعلیق دو به یک)", "4:1", "سیستم زنجیر / تسمه روکش‌دار")),
                SpecFieldDef("safetyGearType", "نوع ترمز ایمنی (پاراشوت)", "sel", listOf("تدریجی (Progressive)", "آنی (Instantaneous)", "شیر ترکیدگی + قفل پنجه", "ندارد / پله‌برقی")),
                SpecFieldDef("manufacturer", "شرکت سازنده / نصاب", "text"),
                SpecFieldDef("serialNo", "شماره سریال / پلاک", "text"),
                SpecFieldDef("yearBuilt", "سال ساخت / نصب", "text"),
                SpecFieldDef("location", "محل استقرار / شناسه تجهیز", "text")
            ),
            tests = listOf(
                TestTemplateDef("تست عملکرد پاراشوت (تدریجی/آنی) و گاورنر در سرعت تریپ", "", "manual", "قفل مطمئن کابین بدون ضربه مخرب", ELEV_CAR_INIT),
                TestTemplateDef("تست عملکرد پاراشوت و گاورنر در سرعت بازرسی با کابین خالی (پیوست ث INSO 6303-1)", "", "manual", "قفل و توقف مطمئن بدون آسیب به ریل", ELEV_PERIODIC_CAR),
                TestTemplateDef("نسبت سرعت عمل گاورنر به سرعت نامی (۱۱۵٪ تا ۱۲۵٪)", "%", "<=", "125", ELEV_ROPE_ALL),
                TestTemplateDef("تست کنتاکت پیش‌عملکرد گاورنر (قطع مدار ایمنی پیش از قفل مکانیکی)", "", "manual", "قطع فوری مدار قبل از درگیری فک", ELEV_ROPE_ALL),
                TestTemplateDef("تست سیستم محافظ حرکت ناخواسته کابین با درب باز (UCM - INSO 6303-20)", "mm", "<=", "1200", ELEV_CAR_INIT),
                TestTemplateDef("تست حفاظت از افزایش سرعت رو به بالا (ACOP - INSO 6303-20)", "", "manual", "توقف مطمئن با ترمز اضطراری / گیربکس", ELEV_TRAC_MRL_INIT),
                TestTemplateDef("تست نجات اضطراری در قطع برق (UPS / ARD / چرخ دستی / شیر دستی)", "", "manual", "هم‌ترازی ایمن و باز شدن درب", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("تست ترمز دوقلوی موتور گیرلس و نظارت مستقل باز و بسته شدن هر کفشک", "", "manual", "عملکرد مستقل دو مدار ترمز", ELEV_TRAC_MRL_ALL),
                TestTemplateDef("کنترل ارتفاع بالاسری چاه (Headroom) فضای پناه ایستاده (حداقل)", "mm", ">=", "1000", ELEV_CAR_INIT),
                TestTemplateDef("کنترل فضای پناه ایمن در چاهک (Pit Refuge Clearance)", "mm", ">=", "500", ELEV_CAR_INIT),
                TestTemplateDef("فاصله افقی آستانه درب طبقه تا آستانه کابین", "mm", "<=", "35", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("فاصله افقی لبه داخلی درب چاه تا سطح داخلی دیواره چاه", "mm", "<=", "150", ELEV_CAR_INIT),
                TestTemplateDef("حداقل فاصله ایمنی بین کابین و وزنه تعادل در کل مسیر حرکت", "mm", ">=", "50", ELEV_ROPE_ALL),
                TestTemplateDef("کورس اضافه مسیر بالا و پایین پیش از درگیری بافر (Overtravel)", "mm", ">=", "100", ELEV_CAR_ALL),
                TestTemplateDef("دقت توقف کابین در تراز طبقه (Stopping Accuracy)", "mm", "<=", "10", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("دقت هم‌ترازی مجدد در حین بارگیری و تخلیه (Leveling Accuracy)", "mm", "<=", "20", ELEV_CAR_ALL),
                TestTemplateDef("انحراف سرعت واقعی حرکت کابین از سرعت نامی پلاک", "%", "<=", "5", ELEV_CAR_ALL),
                TestTemplateDef("نیروی استاتیکی بسته شدن درب اتوماتیک کابین و طبقه", "N", "<=", "150", ELEV_CAR_ALL),
                TestTemplateDef("انرژی جنبشی درب کشویی اتوماتیک در سرعت بسته شدن", "J", "<=", "10", ELEV_ROPE_INIT),
                TestTemplateDef("عمق درگیری زبانه قفل مکانیکی درب طبقات پیش از برقراری کنتاکت", "mm", ">=", "7", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("عملکرد قفل مکانیکی و کنتاکت ایمنی تمام درب‌های طبقات (عدم حرکت با درب باز)", "", "manual", "قطع فوری مدار ایمنی در تمام طبقات", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("تست لیمیت‌گیر مکانیکی باز شدن درب کابین خارج از محدوده طبقه (Door Restrictor)", "mm", "<=", "50", "traction,mrl,hydraulic"),
                TestTemplateDef("تست سنسور پرده نوری درب (Light Curtain) از ارتفاع ۲۵mm تا ۱۶۰۰mm", "", "manual", "برگشت فوری درب بدون برخورد", ELEV_CAR_INIT),
                TestTemplateDef("تست اضافه بار کابین (Overload در ۱۱۰٪ ظرفیت نامی)", "", "manual", "هشدار صوتی/نوری و ممانعت از حرکت", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("تست ضربه‌گیرهای چاهک (Buffers) و کلید حد نهایی مسیر (Final Limit Switch)", "", "manual", "عملکرد صحیح و قطع دوطرفه تغذیه", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("اختلاف کشش بین رشته‌های سیم‌بکسل تعلیق (تنش متعادل)", "%", "<=", "5", ELEV_ROPE_ALL),
                TestTemplateDef("کاهش قطر سیم‌بکسل نسبت به قطر نامی (سایش و خوردگی مجاز)", "%", "<=", "6", ELEV_ROPE_ALL),
                TestTemplateDef("حداکثر تعداد مفتول بریده در یک گام سیم‌بکسل (6d / 30d)", "عدد", "<=", "4", ELEV_ROPE_ALL),
                TestTemplateDef("تست کشش اصطکاکی (Traction Check) در توقف اضطراری بالا و پایین با بار ۱۲۵٪", "", "manual", "توقف بدون سر خوردن سیم‌بکسل", ELEV_TRAC_MRL_INIT),
                TestTemplateDef("تست کشش اصطکاکی سیم‌بکسل با کابین خالی در بالاترین طبقه و توقف اضطراری (پیوست ث ۶۳۰۳-۱)", "", "manual", "توقف مطمئن بدون لغزش سیم‌بکسل روی فلکه", ELEV_TRAC_MRL_PERIODIC),
                TestTemplateDef("تست عدم بالارفتن کابین خالی هنگام نشست وزنه تعادل روی بافر (پیوست ث INSO 6303-1)", "", "manual", "عدم حرکت کابین و لغزش کنترل‌شده سیم‌بکسل", ELEV_TRAC_MRL_PERIODIC),
                TestTemplateDef("کنترل عمق نشست سیم‌بکسل در شیار فلکه کششی و سایش نامتوازن شیارها (پیوست ث ۶۳۰۳-۱)", "mm", "<=", "2", ELEV_TRAC_MRL_PERIODIC),
                TestTemplateDef("لقی مجموع بین کفشک راهنمای کابین/وزنه و ریل راهنما (سایش لقمه - پیوست ث ۶۳۰۳-۱)", "mm", "<=", "3", "traction_periodic,mrl_periodic,cargo_periodic"),
                TestTemplateDef("تست کلید ایمنی فلکه کششی انتهایی / وزنه کشش گاورنر چاهک", "", "manual", "قطع مدار ایمنی هنگام شل‌شدن/پارگی", ELEV_ROPE_ALL),
                TestTemplateDef("ارتفاع نرده محافظ سقف کابین در صورت فاصله افقی > ۳۰cm (INSO 6303-20)", "mm", ">=", "700", ELEV_CAR_INIT),
                TestTemplateDef("زمان تاخیر مدار حداکثر زمان کار موتور (Motor Run Timer)", "s", "<=", "45", ELEV_CAR_WITH_DUMB),
                TestTemplateDef("تست شیر ترکیدگی لوله (Rupture Valve) در سرعت افت بیش از مجاز", "", "manual", "توقف مطمئن بدون سقوط", "hydraulic,hydraulic_periodic,dumbwaiter,dumbwaiter_periodic"),
                TestTemplateDef("تست شیر محدودکننده جریان (Restrictor) در نزول دستی", "", "manual", "سرعت نزول ایمن ≤ 0.3 m/s", ELEV_HYD_ALL),
                TestTemplateDef("نسبت فشار تنظیم شیر اطمینان هیدرولیک (Relief Valve) به فشار بار کامل", "%", "<=", "140", ELEV_HYD_ALL),
                TestTemplateDef("افت آهسته کابین در توقف (Creep) در مدت ۱۰ دقیقه", "mm", "<=", "10", ELEV_HYD_ALL),
                TestTemplateDef("دمای کاری روغن مخزن پاوریونیت زیر بار مداوم", "°C", "<=", "70", ELEV_HYD_ALL),
                TestTemplateDef("تست هم‌ترازی خودکار مجدد (Anti-Creep / Re-leveling) و بازگشت خودکار طبقه پایه", "", "manual", "عملکرد صحیح در افت ≥ ۱۵mm", ELEV_HYD_ALL),
                TestTemplateDef("تست ادواری نشتی پوسته جک/سیلندر و شیر یک‌طرفه هیدرولیک (پیوست ث ۶۳۰۳-۲)", "", "manual", "بدون نشتی روغن و افت غیرمجاز در توقف", "hydraulic_periodic"),
                TestTemplateDef("تست افت سقوط بار نامی و عملکرد ترمز دنده‌ای بالابر کارگاهی (INSO 12961)", "", "manual", "قفل فوری بدون لرزش و شکست دنده", ELEV_CARGO_ALL),
                TestTemplateDef("انحراف شاغولی دکل و فاصله مجاز مهاربندی به سازه ساختمان", "mm", "<=", "25", ELEV_CARGO_ALL),
                TestTemplateDef("تست سیستم تماس اضطراری ۲طرفه کابین و آژیر با تغذیه اضطراری", "", "manual", "مکالمه شفاف به نگهبانی/سرویس‌کار", ELEV_CAR_ALL),
                TestTemplateDef("روشنایی داخل کابین در حالت بهره‌برداری عادی (INSO 6303-20)", "lux", ">=", "100", ELEV_CAR_INIT),
                TestTemplateDef("روشنایی داخل کابین در حالت بهره‌برداری عادی (پیوست ث INSO 6303-1)", "lux", ">=", "50", ELEV_PERIODIC_CAR),
                TestTemplateDef("روشنایی اضطراری داخل کابین در قطع برق (تداوم ≥ ۶۰ دقیقه)", "lux", ">=", "5", ELEV_CAR_ALL),
                TestTemplateDef("روشنایی فضای داخل چاه (در فاصله ۱ متری بالا و کف چاهک)", "lux", ">=", "50", ELEV_CAR_ALL),
                TestTemplateDef("روشنایی موتورخانه و فضای کار جلوی تابلو کنترل (MRL / موتورخانه)", "lux", ">=", "200", ELEV_CAR_ALL),
                TestTemplateDef("تراز صدای داخل کابین در حین حرکت و توقف", "dB", "<=", "65", "traction,traction_periodic,mrl,mrl_periodic,hydraulic,hydraulic_periodic"),
                TestTemplateDef("زاویه شیب پله‌برقی (حداکثر مجاز INSO 13836-1)", "°", "<=", "30", "escalator"),
                TestTemplateDef("سرعت نامی پله‌برقی با شیب تا ۳۰ درجه", "m/s", "<=", "0.75", "escalator"),
                TestTemplateDef("فاصله دندانه صفحه‌شانه تا شیار پله (Comb Plate Mesh)", "mm", "<=", "4", ELEV_ESC_ALL),
                TestTemplateDef("فاصله افقی لبه پله تا دیواره دامنه هر سمت (Skirt Clearance)", "mm", "<=", "4", ELEV_ESC_ALL),
                TestTemplateDef("فاصله بین دو پله متوالی در مسیر افقی و مایل (Step Gap)", "mm", "<=", "6", ELEV_ESC_ALL),
                TestTemplateDef("مسافت توقف ترمز اصلی پله‌برقی در سرعت ۰.۵ m/s (بدون بار - INSO 22517)", "m", "<=", "1.0", ELEV_ESC_ALL),
                TestTemplateDef("تست عملکرد ترمز اصلی پله‌برقی با بار ترمز استاندارد (Brake Load)", "", "manual", "توقف در بازه جدول INSO 13836-1", "escalator"),
                TestTemplateDef("اختلاف سرعت دستگیره متحرک (Handrail) نسبت به سرعت پله", "%", "<=", "2", ELEV_ESC_ALL),
                TestTemplateDef("زمان واکنش توقف اضطراری دکمه‌های بالا/پایین و میکروسوئیچ ورودی هندریل", "s", "<=", "1", ELEV_ESC_ALL),
                TestTemplateDef("آزمون سنسور ضربه و گیرکردن صفحه شانه (Comb Impact Switch)", "", "manual", "توقف فوری با نیروی افقی/عمودی", ELEV_ESC_ALL),
                TestTemplateDef("آزمون سوئیچ انحراف دامنه (Skirt Deflection) با نیروی ۱۵۰۰N", "mm", "<=", "4", ELEV_ESC_ALL),
                TestTemplateDef("آزمون سنسور افتادگی پله (Missing Step)، شکست زنجیر محرکه و پله", "", "manual", "توقف فوری و قفل خطا", ELEV_ESC_ALL),
                TestTemplateDef("تست کنترل افزایش سرعت (> 1.2x) و تغییر جهت ناخواسته پله‌برقی", "", "manual", "توقف فوری پیش از معکوس شدن", ELEV_ESC_ALL),
                TestTemplateDef("عملکرد ترمز کمکی پله‌برقی (Auxiliary Brake در سرعت > 1.4x یا قطع زنجیر)", "", "manual", "درگیری مستقل مکانیکی", ELEV_ESC_ALL),
                TestTemplateDef("تست ادواری ترمز اصلی، ترمز کمکی و شاسی‌های ایمنی پله‌برقی موجود (INSO 13836-2 / 22517)", "", "manual", "توقف در حد مجاز بدون لغزش و قطع کامل ایمنی", "escalator_periodic"),
                TestTemplateDef("بازرسی ادواری سایش زنجیر پله، دندانه‌های شانه و فاصله دامنه پله‌برقی موجود (INSO 22517)", "", "manual", "بدون کشیدگی زنجیر، شکستگی دندانه یا لقی", "escalator_periodic"),
                TestTemplateDef("تراز صدای موتورخانه / درایو پله‌برقی و پیاده‌رو متحرک", "dB", "<=", "70", ELEV_ESC_ALL),
                TestTemplateDef("روشنایی در سطوح ورودی، خروجی و زیر پله‌های پله‌برقی", "lux", ">=", "50", ELEV_ESC_ALL),
                TestTemplateDef("حداکثر ارتفاع داخلی کابین غذابر جهت ممانعت از ورود نفر (INSO 6303-3)", "m", "<=", "1.2", ELEV_DUMB_ALL),
                TestTemplateDef("حداکثر مساحت کف کابین غذابر (INSO 6303-3)", "m²", "<=", "1.0", ELEV_DUMB_ALL),
                TestTemplateDef("سرعت نامی مجاز بالابر غذابر (INSO 6303-3)", "m/s", "<=", "1.0", ELEV_DUMB_ALL),
                TestTemplateDef("تست سنسور شل‌شدن یا پارگی تسمه/سیم‌بکسل/زنجیر تعلیق بالابر غذابر", "", "manual", "قطع فوری تغذیه موتور", ELEV_DUMB_ALL),
                TestTemplateDef("تست ادواری قفل درب، حد بالا/پایین و سنسور تعلیق غذابر موجود (پیوست ث INSO 6303-3)", "", "manual", "عدم باز شدن درب بدون کابین و قطع مدار ایمنی", "dumbwaiter_periodic"),
                TestTemplateDef("تست پایه نگهداری تعمیرات و شیر ضدترکیدگی داک‌لولر و هم‌سطح‌ساز بار", "", "manual", "قفل مکانیکی مطمئن و بدون افت", ELEV_DUMB_ALL),
                TestTemplateDef("مقاومت عایقی مدارهای قدرت و فرمان تابلو در ولتاژ تست 500V DC", "MΩ", ">=", "1.0", ELEV_ALL),
                TestTemplateDef("مقاومت عایقی مدار ایمنی الکتریکی در ۵۰۰V DC", "MΩ", ">=", "0.5", ELEV_ALL),
                TestTemplateDef("مقاومت هم‌بندی ارت بدنه موتور، تابلو، کابین و ریل‌های راهنما", "Ω", "<=", "0.1", ELEV_ALL),
                TestTemplateDef("زمان قطع کلید محافظ جان (RCD 30mA) مدار روشنایی و پریز در 5×IΔn", "ms", "<=", "40", ELEV_ALL),
                TestTemplateDef("جریان قطع واقعی کلید محافظ جان (RCD) در آزمون رمپ", "mA", "<=", "30", ELEV_ALL)
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات فنی، استاندارد نصب و علائم بهره‌برداری",
                    equipTypeFilter = ELEV_ALL,
                    items = listOf(
                        ChecklistItemDef("el0a", "پرونده فنی کامل شامل نقشه‌های تاییدشده سازه چاه و مدار الکتریکی موجود است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("el0b", "گواهینامه بازرسی استاندارد اولیه یا تاییدیه ادواری سالانه معتبر موجود است", "INSO 6303-1 / سامانه توانمند"),
                        ChecklistItemDef("el0c", "قرارداد سرویس و نگهداری معتبر به همراه ثبت مستمر گزارش‌های سرویس ماهانه موجود است", "مبحث ۱۵ مقررات ملی"),
                        ChecklistItemDef("el0d", "پلاک مشخصات فنی و ظرفیت مجاز (نفر/کیلوگرم) در داخل کابین یا ورودی تجهیز نصب شده است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("el0e", "شماره تماس شرکت سرویس‌کار ۲۴ ساعته و دستورالعمل مکتوب نجات اضطراری در محل نصب شده است", "مبحث ۱۵ / INSO 6303-1"),
                        ChecklistItemDef("el0f", "برچسب‌های هشدار خطر برق‌گرفتگی روی درب تابلو فرمان و ورودی موتورخانه نصب و خواناست", "مبحث ۱۳ / INSO 6303-1"),
                        ChecklistItemDef("el0g", "دسترسی به موتورخانه، تابلو فرمان و چاه فقط برای افراد مجاز با قفل اختصاصی ایمن محدود شده است", "INSO 6303-1 / 13836-1"),
                        ChecklistItemDef("el0h", "کلید مثلثی اضطراری بازگشایی درب طبقات در اختیار فرد آموزش‌دیده/نگهبانی نگهداری می‌شود", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("el0i", "دفترچه ثبت گزارش خرابی‌ها، حوادث و تعمیرات در پرونده فنی ساختمان نگهداری می‌شود", "INSO 6303-1"),
                        ChecklistItemDef("el0j", "پلاک استاندارد ملی و علائم ایمنی مسیر تخلیه اضطراری به شکل خوانا نصب شده‌اند", "INSO 6303-1 / مبحث ۱۵")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. موتورخانه، فلکه‌ها و سیستم نجات کششی (بهره‌برداری ایمن)",
                    equipTypeFilter = ELEV_TRAC_ALL,
                    items = listOf(
                        ChecklistItemDef("et01", "درب موتورخانه فلزی با قفل کلیدخور مناسب بوده و به سمت بیرون باز می‌شود", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et03", "سیستم تهویه مناسب موتورخانه جهت حفظ دمای کاری مناسب تابلو و موتور فعال است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et04", "هیچ‌گونه لوله‌کشی آب، گاز یا تأسیسات غیرمرتبط از فضای موتورخانه عبور نکرده است", "INSO 6303-1 / مبحث ۱۵"),
                        ChecklistItemDef("et05", "روشنایی حداقل ۲۰۰ لوکس روی کف موتورخانه و جلوی تابلو کنترل برقرار است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et06", "کلید قطع اصلی تغذیه قدرت با قابلیت قفل‌گذاری (LOTO) در دسترس ورودی موتورخانه نصب است", "INSO 6303-1 / مبحث ۱۳"),
                        ChecklistItemDef("et07", "کلید مستقل روشنایی چاه و کابین از کلید قطع اصلی موتور جدا شده است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et08", "کپسول اطفای حریق سالم و شارژشده CO2 در ورودی موتورخانه نصب شده است", "مبحث ۳ و ۱۵"),
                        ChecklistItemDef("et09", "حفاظ مکانیکی ایمن روی فلکه کششی، فلکه هرزگرد و نقاط گیر افتادن نصب شده است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et10", "شیارهای فلکه کششی سالم بوده و فاقد سایش غیرمتعارف یا لغزش غیرمجاز است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et11", "پیچ تنظیم گاورنر دارای پلمب معتبر بوده و سرعت تریپ پلاک با سرعت نامی منطبق است", "INSO 6303-1 / 6303-50"),
                        ChecklistItemDef("et12", "روزنه‌های عبور سیم‌بکسل در کف موتورخانه دارای لبه محافظ (حداقل ۵۰mm) و غلاف ایمن است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et15", "لنت‌های ترمز موتور و سطح روغن گیربکس بدون نشتی و سایش در وضعیت سالم هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et16", "چرخ دستی نجات، اهرم آزادسازی دستی ترمز و علامت تراز طبقات روی سیم‌بکسل آماده و سالم‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("et17", "کفپوش عایق الکتریکی استاندارد جلوی تابلو فرمان پهن شده و فضای کار کافی برقرار است", "مبحث ۱۳ و ۱۵"),
                        ChecklistItemDef("et18", "کنترل فاز، حفاظت حرارتی موتور و تایمر حداکثر زمان کار موتور (Motor Run Timer) فعال‌اند", "INSO 6303-1 / 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲-ب. الزامات تکمیلی ساخت و نصب موتورخانه (بازرسی اولیه INSO 6303-20)",
                    equipTypeFilter = "traction",
                    items = listOf(
                        ChecklistItemDef("et02", "مسیر دسترسی و ابعاد مفید فضای موتورخانه مطابق حداقل‌های استاندارد جدید است", "INSO 6303-20 / مبحث ۱۵"),
                        ChecklistItemDef("et13", "قلاب/تیرآهن استاندارد با ظرفیت بار مجاز ثبت‌شده در سقف بالای موتور نصب است", "INSO 6303-20"),
                        ChecklistItemDef("et14", "سکوهای دارای اختلاف سطح بیش از ۵۰۰mm در کف موتورخانه مجهز به نرده محافظ و قرنیز هستند", "INSO 6303-20"),
                        ChecklistItemDef("et19", "ارتفاع مفید موتورخانه (حداقل ۲.۱ متر) و فضای کار ۷۰۰mm جلوی تابلو فرمان رعایت شده است", "INSO 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. سیستم آسانسور بدون موتورخانه (MRL)",
                    equipTypeFilter = ELEV_MRL_ALL,
                    items = listOf(
                        ChecklistItemDef("em01", "تابلو کنترل و نجات اضطراری بالاترین طبقه دارای قفل ایمن و شیشه دید مناسب است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em02", "برچسب راهنمای عملیات نجات و گوشی اینترکام متصل به کابین روی تابلو نصب است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em03", "نمایشگر جهت حرکت و هم‌ترازی کابین روی تابلو نجات بدون بازکردن درب چاه عمل می‌کند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em04", "باتری سیستم نجات اضطراری (UPS/ARD) و کلید آزادسازی الکتریکی ترمز سالم‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em05", "ترمز دوقلوی موتور گیرلس دارای میکروسوئیچ نظارت مستقل بر باز و بسته شدن هر دو کفشک است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em06", "گاورنر از راه دور (Remote Trip & Reset) بدون نیاز به ورود به چاه تست شده و پلمب دارد", "INSO 6303-1 / 6303-50"),
                        ChecklistItemDef("em07", "پین ایمنی مکانیکی و شاسی‌های قفل توقف کار روی سقف کابین سالم و در دسترس‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em08", "فضا و دریچه دسترسی سرویس روی سقف یا بالاترین طبقه دارای قفل و نور کافی است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em09", "فن خنک‌کننده درایو VVVF و تهویه فضای بالای چاه بدون گرفتگی و خطای دمای بالا کار می‌کند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("em10", "بست کششی مطمئن (Strain Relief) و اتصال ارت شیلد کابل‌های موتور گیرلس و انکودر برقرار است", "INSO 6303-20 / مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. پاوریونیت و ایمنی آسانسور هیدرولیک",
                    equipTypeFilter = ELEV_HYD_ALL,
                    items = listOf(
                        ChecklistItemDef("eh01", "بدنه مخزن روغن پاوریونیت سالم بوده و سینی نشت‌گیر مناسب زیر مخزن قرار دارد", "INSO 6303-2"),
                        ChecklistItemDef("eh02", "فشارسنج روغن و شیر قطع دستی مسیر بین جک و پاوریونیت سالم و بدون نشتی است", "INSO 6303-2"),
                        ChecklistItemDef("eh03", "شیلنگ‌های فشار قوی هیدرولیک دارای تاریخ تولید معتبر بوده و عاری از ترک یا سایش هستند", "INSO 6303-2"),
                        ChecklistItemDef("eh04", "شیر ترکیدگی لوله (Rupture Valve) مستقیماً روی سیلندر جک نصب و پلمب کارخانه دارد", "INSO 6303-2"),
                        ChecklistItemDef("eh05", "شیر اطمینان فشار بالا (Pressure Relief Valve) پلمب شده و با فشار مجاز پلاک منطبق است", "INSO 6303-2"),
                        ChecklistItemDef("eh06", "پمپ دستی بالابر اضطراری و شیر پایین‌آورنده دستی با سرعت کنترل‌شده سالم و فعال‌اند", "INSO 6303-2"),
                        ChecklistItemDef("eh07", "سنسور سطح حداقل روغن و ترموستات دمای بیش از حد روغن در مخزن عمل می‌کنند", "INSO 6303-2"),
                        ChecklistItemDef("eh08", "تایمر حداکثر زمان کار موتور پمپ هیدرولیک روی تابلو تنظیم و فعال است", "INSO 6303-2"),
                        ChecklistItemDef("eh09", "سیستم ضدلغزش جک (Anti-Creep / Re-leveling) و بازگشت خودکار به طبقه پایه فعال است", "INSO 6303-2"),
                        ChecklistItemDef("eh10", "کاسه‌نمدهای سرسیلندر جک بدون نشتی روغن بوده و پله‌های جک تلسکوپی هم‌زمان حرکت می‌کنند", "INSO 6303-2"),
                        ChecklistItemDef("eh11", "پایه‌های جک در چاهک کاملاً تراز بوده و شیر هواگیری سرسیلندر سالم است", "INSO 6303-2"),
                        ChecklistItemDef("eh12", "کلید ایمنی شل‌شدن سیم‌بکسل یا زنجیر در سیستم‌های هیدرولیک غیرمستقیم فعال است", "INSO 6303-2"),
                        ChecklistItemDef("eh13", "قفل پنجه یا پاراشوت مکانیکی در صورت عبور چاه از زیر فضای قابل تردد نصب و سالم است", "INSO 6303-2"),
                        ChecklistItemDef("eh14", "اتاق پاوریونیت دارای کپسول اطفای حریق، تهویه کافی و روشنایی حداقل ۲۰۰ لوکس است", "مبحث ۳ و ۱۵ / INSO 6303-2")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. آسانسور باربر و کارگاهی (حفاظت و مدار قفل)",
                    equipTypeFilter = ELEV_CARGO_ALL,
                    items = listOf(
                        ChecklistItemDef("ec01", "ریل‌ها و براکت‌های چاه از نظر استحکام متناسب با ضربه بارگیری لیفتراک و جک‌پالت سالم‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ec02", "پلاک ظرفیت بار مجاز (کیلوگرم) در ورودی تمام طبقات و داخل کابین نصب شده است", "INSO 6303-1 / INSO 12961"),
                        ChecklistItemDef("ec03", "تابلو خوانای «حمل مسافر اکیداً ممنوع» روی ورودی بالابرهای باری خالص نصب شده است", "INSO 12961 / مبحث ۱۵"),
                        ChecklistItemDef("ec04", "قفل مکانیکی و میکروسوئیچ تایید بسته بودن کامل درب‌های طبقات و کابین سالم‌اند", "INSO 6303-1 / 12961"),
                        ChecklistItemDef("ec05", "ضربه‌گیر دیواره‌های داخلی و کفپوش ضدلغزش کابین باربر در وضعیت ایمن هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ec06", "حسگر اضافه‌بار و چراغ یا آژیر هشدار هنگام حرکت کابین باربر فعال است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ec07", "دنده و چرخ‌دنده شانه (Rack & Pinion) یا درام سیم‌بکسل بدون شکستگی، سایش بیش از حد و نشتی است", "INSO 12961 / EN 12159"),
                        ChecklistItemDef("ec08", "مهاربندی دکل بالابر کارگاهی به سازه ساختمان در فواصل استاندارد طبق نقشه اجرا شده است", "INSO 12961"),
                        ChecklistItemDef("ec09", "فنس حفاظتی پایه و دروازه‌های ورودی طبقات بالابر کارگاهی مجهز به اینترلاک ایمن هستند", "INSO 12961 / EN 12159"),
                        ChecklistItemDef("ec10", "گواهینامه معتبر تست افت سقوط (Drop Test) برای پاراشوت سانتریفیوژ بالابر کارگاهی موجود است", "INSO 12961"),
                        ChecklistItemDef("ec11", "کلید قطع اضطراری بالا و پایین دکل و میکروسوئیچ‌های حد نهایی مسیر فعال‌اند", "INSO 12961"),
                        ChecklistItemDef("ec12", "روشنایی محافظ‌دار، خط ارتباط صوتی و راه نجات اضطراری کابین در وضعیت سالم است", "INSO 6303-1 / 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. چاه، ریل‌ها، سیم‌بکسل‌ها و چاهک (بهره‌برداری ایمن)",
                    equipTypeFilter = ELEV_CAR_ALL,
                    items = listOf(
                        ChecklistItemDef("es01", "دیواره چاه کاملاً بسته بوده و بین دو آسانسور در یک چاه مشترک جداکننده استاندارد نصب است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es03", "ریل‌های راهنمای کابین و وزنه تعادل کاملاً شاغولی، تراز و دارای روغن‌کاری مناسب‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es04", "لقمه و براکت‌های اتصال ریل به دیواره چاه عاری از ترک، خوردگی یا پیچ شل‌شدگی هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es05", "سیم‌بکسل‌های کششی عاری از زنگ‌زدگی، لهیدگی و مفتول بریده بیش از حد استاندارد هستند", "INSO 6303-1 / ISO 4344"),
                        ChecklistItemDef("es06", "کشش بین رشته‌های سیم‌بکسل متعادل بوده و سرسیم‌بکسلی‌ها دارای اشپیل و مهره قفل هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es07", "سیم‌بکسل گاورنر سالم بوده و سوئیچ کشش وزنه گاورنر در کف چاهک مدار ایمنی را قطع می‌کند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es08", "صفحه فلزی محافظ وزنه تعادل در چاهک (تا ارتفاع ۲.۵ متر از کف) به‌درستی نصب شده است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es09", "ضربه‌گیرهای چاهک (Buffers) و میکروسوئیچ بافرهای هیدرولیکی سالم و دارای روغن کافی هستند", "INSO 6303-1 / 6303-50"),
                        ChecklistItemDef("es10", "میکروسوئیچ‌های حد نهایی بالا و پایین مسیر (Final Limit) قبل از برخورد به بافر عمل می‌کنند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es11", "تراول‌کابل (Travel Cable) بدون کشیدگی، گره‌خوردگی یا سایش به سازه چاه حرکت می‌کند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es13", "نردبان استاندارد دسترسی چاهک و کلید توقف اضطراری قابل دسترس از ورودی و کف چاهک نصب‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("es14", "روشنایی چاه (حداقل ۵۰ لوکس)، جعبه رویزیون سقف کابین و نرده محافظ سقف کابین سالم و فعال‌اند", "INSO 6303-1 / 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶-ب. ابعاد سازه‌ای چاه، فضای پناه و بالاسری (بازرسی اولیه INSO 6303-20)",
                    equipTypeFilter = ELEV_CAR_INIT,
                    items = listOf(
                        ChecklistItemDef("es02", "حداقل ابعاد فضای پناه ایمن در بالای چاه (Headroom) برای توقف ایمن سرویس‌کار برقرار است", "INSO 6303-20"),
                        ChecklistItemDef("es12", "فضای پناه ایمن چاهک (Pit Refuge ۵۰۰mm) رعایت شده و کف چاهک خشک و عاری از آب است", "INSO 6303-20"),
                        ChecklistItemDef("es15", "فاصله افقی لبه داخلی درب چاه تا سطح داخلی دیواره روبه‌رویی چاه ≤ ۱۵۰mm رعایت شده است", "INSO 6303-20"),
                        ChecklistItemDef("es16", "جنس و استحکام مکانیکی دیواره‌های چاه و تکیه‌گاه ریل‌ها با الزامات طراحی جدید منطبق است", "INSO 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. کابین، درب‌های طبقات و ایمنی مسافر",
                    equipTypeFilter = ELEV_CAR_ALL,
                    items = listOf(
                        ChecklistItemDef("ecab01", "دیواره و کف کابین مستحکم بوده و بدون لقی، ترک‌خوردگی یا لبه تیز هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab02", "شیشه‌های سکوریت و لمینت درب و دیواره کابین دارای نشان استاندارد و بدون ترک هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab03", "تهویه کابین و فن اضطراری در وضعیت سالم و بدون انسداد دریچه‌ها برقرار است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab04", "سیستم اینترکام/تلفن اضطراری دوطرفه کابین به نگهبانی یا مرکز امداد پاسخگویی شفاف دارد", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab05", "زنگ اخبار و روشنایی اضطراری ۵ لوکس داخل کابین هنگام قطع برق به‌مدت ۶۰ دقیقه روشن می‌ماند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab07", "درگیری مکانیکی زبانه قفل تمام درب‌های طبقات حداقل ۷ میلی‌متر پیش از بسته شدن کنتاکت است", "INSO 6303-1 / 6303-50"),
                        ChecklistItemDef("ecab08", "کنتاکت تایید بسته‌بودن تمام درب‌های طبقات و درب کابین بدون هیچ‌گونه پل (Bypass) عمل می‌کند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab09", "مکانیسم بسته‌شدن خودکار فنری یا وزنه‌ای درب‌های طبقات پس از رهاسازی به‌درستی قفل می‌شود", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("ecab10", "سینی حفاظ پایین آستانه کابین (Toe Guard / Apron) با ارتفاع حداقل ۷۵۰mm سالم و پابرجاست", "INSO 6303-1 / 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷-ب. الزامات تکمیلی کابین و درب (بازرسی اولیه INSO 6303-20 / 6303-73)",
                    equipTypeFilter = ELEV_CAR_INIT,
                    items = listOf(
                        ChecklistItemDef("ecab06", "پرده نوری درب (Light Curtain ۲۵ تا ۱۶۰۰mm) و لبه ایمنی درب اتوماتیک بدون برخورد برگشت می‌دهند", "INSO 6303-20"),
                        ChecklistItemDef("ecab11", "فاصله آستانه درب طبقه تا آستانه کابین ≤ ۳۵mm بوده و لیمیت‌گیر مکانیکی درب کابین فعال است", "INSO 6303-20"),
                        ChecklistItemDef("ecab12", "برچسب «هنگام حریق از آسانسور استفاده نکنید» در تمام طبقات نصب و سناریوی حریق تایید شد", "INSO 6303-73 / مبحث ۱۵"),
                        ChecklistItemDef("ecab13", "مدار حفاظت حرکت ناخواسته کابین با درب باز (UCM) و افزایش سرعت رو به بالا (ACOP) تایید شد", "INSO 6303-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. بررسی‌های اختصاصی بازرسی ادواری آسانسورهای موجود (پیوست ث INSO 6303-1 / 6303-2)",
                    equipTypeFilter = ELEV_PERIODIC_CAR,
                    items = listOf(
                        ChecklistItemDef("ep01", "تطابق مشخصات قطعات اصلی با پرونده فنی اولیه و عدم انجام تغییرات عمده ثبت‌نشده تایید شد", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep02", "گزارش‌های سرویس و نگهداری ماهانه شرکت مجاز در طول یک سال گذشته تکمیل و مستند است", "INSO 6303-1 پیوست ث / مبحث ۱۵"),
                        ChecklistItemDef("ep03", "کف چاهک و زیر موتورخانه تمیز و عاری از آب‌گرفتگی، نشت غیرعادی روغن و مواد قابل اشتعال است", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep04", "سایش کفشک‌های راهنمای کابین و وزنه (لقی جانبی ≤ ۳mm) و روغن‌دان‌های ریل در وضعیت مناسب است", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep05", "فاصله افقی آستانه درب طبقات تا کابین ≤ ۳۵mm و سلامت حسگر لبه ایمنی یا فتوسل درب برقرار است", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep06", "علائم هشدار «هنگام حریق از آسانسور استفاده نکنید» و راهنمای نجات مسافران محبوس خوانا و کامل است", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep07", "تست ادواری عملکرد پاراشوت و گاورنر با کابین خالی در سرعت بازرسی بدون آسیب به ریل انجام شد", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep08", "پلمب پیچ تنظیم گاورنر و شیرهای ایمنی مخدوش نشده و تاریخ اعتبار کپسول اطفای حریق برقرار است", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep09", "کفشک‌های ایمنی و کلیدهای شاسی احضار طبقات، پنل داخل کابین و نمایشگر طبقات بدون نقص کار می‌کنند", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ep10", "در صورت مشاهده تغییرات عمده (تغییر سرعت، ظرفیت یا نوع تابلو/موتور)، بازرسی مجدد انطباق الزامی اعلام شد", "INSO 6303-1 پیوست ث")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸-ب. آزمون‌ها و بررسی‌های کششی موجود در بازرسی ادواری (پیوست ث INSO 6303-1)",
                    equipTypeFilter = ELEV_TRAC_MRL_PERIODIC,
                    items = listOf(
                        ChecklistItemDef("ept01", "عمق فرورفتگی سیم‌بکسل‌ها در شیارهای فلکه کششی یکنواخت بوده و سایش دیواره شیارها مجاز است", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ept02", "آزمون کشش اصطکاکی با کابین خالی در بالاترین طبقه و توقف اضطراری بدون لغزش غیرمجاز انجام شد", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ept03", "آزمون عدم بالارفتن کابین خالی هنگام استقرار وزنه تعادل روی بافرهای چاهک با موفقیت انجام شد", "INSO 6303-1 پیوست ث"),
                        ChecklistItemDef("ept04", "لقی محور فلکه‌ها، هم‌محوری کوپلینگ و عملکرد آزادسازی دستی ترمز موتور بدون گیرپاژ تایید شد", "INSO 6303-1 پیوست ث")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸-ج. آزمون‌ها و بررسی‌های هیدرولیک موجود در بازرسی ادواری (پیوست ث INSO 6303-2)",
                    equipTypeFilter = "hydraulic_periodic",
                    items = listOf(
                        ChecklistItemDef("eph01", "شیر ترکیدگی لوله دارای پلمب سالم است و در تست نزول سریع عملکرد بدون نشتی از خود نشان داد", "INSO 6303-2 پیوست ث"),
                        ChecklistItemDef("eph02", "پوسته جک، اتصالات فلنجی و لوله‌های صلب هیدرولیک عاری از تعریق و نشت روغن در فشار کاری‌اند", "INSO 6303-2 پیوست ث"),
                        ChecklistItemDef("eph03", "کیفیت و سطح روغن مخزن (عدم کف‌کردن، آلودگی آب یا تغییر رنگ شدید) و تاریخ شیلنگ‌ها تایید شد", "INSO 6303-2 پیوست ث"),
                        ChecklistItemDef("eph04", "عملکرد شیر اطمینان فشار ۱۴۰٪، تست خزش ۱۰ دقیقه‌ای و سیستم نزول دستی اضطراری تایید شدند", "INSO 6303-2 پیوست ث")
                    )
                ),
                ChecklistSectionDef(
                    title = "۹. ایمنی پله‌برقی و پیاده‌رو متحرک",
                    equipTypeFilter = ELEV_ESC_ALL,
                    items = listOf(
                        ChecklistItemDef("ee01", "شاسی توقف اضطراری قرمز رنگ بالا و پایین در دسترس بوده و دارای محافظ عدم تحریک تصادفی است", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee02", "براش‌های ایمنی دیواره دامنه (Skirt Brushes) در کل طول مسیر پله‌برقی سالم و پیوسته نصب‌اند", "INSO 13836-1"),
                        ChecklistItemDef("ee03", "کنتاکت ایمنی ورود دستگیره متحرک به بالاستراد (Handrail Entry Switch) در دو سر عمل می‌کند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee04", "سرعت دستگیره متحرک با سرعت پله همگام بوده و نوار دستگیره عاری از ترک و پارگی است", "INSO 13836-1"),
                        ChecklistItemDef("ee05", "دندانه‌های صفحه‌شانه ورودی و خروجی (Comb Plate) سالم و بدون هیچ‌گونه شکستگی یا لقی هستند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee06", "سنسور ضربه و گیرکردن صفحه شانه (Comb Impact Switch) در هر دو سمت ورودی و خروجی فعال است", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee07", "سنسور تشخیص افتادگی یا نبودن پله (Missing Step) پیش از ورود به شانه پله‌برقی را متوقف می‌کند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee08", "سوئیچ ایمنی انحراف دیواره دامنه (Skirt Deflection) در بالا و پایین مسیر عمل می‌کند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee09", "حفاظ مثلثی تقاطع سقف و دیواره (Deflector Guard) مطابق ارتفاع استاندارد نصب شده است", "INSO 13836-1"),
                        ChecklistItemDef("ee10", "خط‌کشی زرد ایمنی حاشیه پله‌ها (Demarcation Line) و روشنایی زیر پله در وضعیت مناسب هستند", "INSO 13836-1 / 13836-2"),
                        ChecklistItemDef("ee11", "پلیت‌های دسترسی سرویس بالا و پایین تراز و ضدلغزش بوده و میکروسوئیچ بازشدن ایمن دارند", "INSO 13836-1"),
                        ChecklistItemDef("ee12", "سوئیچ‌های ایمنی شل‌شدن یا پارگی زنجیر محرکه و زنجیر پله‌ها به مدار ایمنی متصل و فعال‌اند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee13", "مدار کنترل افزایش سرعت (> 1.2x) و تغییر جهت ناخواسته پله‌برقی پیش از معکوس‌شدن عمل می‌کند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee14", "ترمز اصلی الکترومغناطیسی و ترمز کمکی مکانیکی (Auxiliary Brake) بدون تاخیر درگیر می‌شوند", "INSO 13836-1 / 22517"),
                        ChecklistItemDef("ee15", "قفل مکانیکی تعمیرات زنجیر محرکه و کلید توقف اضطراری داخل موتورخانه سرویس پله‌برقی سالم‌اند", "INSO 13836-1"),
                        ChecklistItemDef("ee16", "شیشه سکوریت دیواره بالاستراد، پوشش پیچ‌ها و نرده میانی بین دو پله‌برقی مجاور ایمن و مستحکم‌اند", "INSO 13836-1"),
                        ChecklistItemDef("ee17", "تابلوی پیکتوگرام ممنوعیت کالسکه، چمدان چرخ‌دار و الزام گرفتن دستگیره در دو ورودی نصب است", "INSO 13836-1"),
                        ChecklistItemDef("ee18", "چاهک تخلیه آب (Sump Pump) و حفاظت IP تجهیزات برقی در پله‌برقی فضای باز سالم و فعال است", "INSO 13836-1")
                    )
                ),
                ChecklistSectionDef(
                    title = "۹-ب. بررسی‌های ادواری پله‌برقی و پیاده‌رو متحرک موجود (INSO 13836-2 / 22517)",
                    equipTypeFilter = "escalator_periodic",
                    items = listOf(
                        ChecklistItemDef("eep01", "کشیدگی و سایش زنجیر پله‌ها و رولرهای راهنما در محدوده مجاز دفترچه سازنده قرار دارد", "INSO 13836-2 / 22517"),
                        ChecklistItemDef("eep02", "فاصله افقی لبه پله تا دیواره دامنه (≤ ۴mm یک‌طرف / ۷mm مجموع) در کل طول مسیر کنترل شد", "INSO 22517"),
                        ChecklistItemDef("eep03", "لنت‌های ترمز اصلی و مکانیزم پین ترمز کمکی عاری از روغن‌زدگی، شکستگی و تاخیر عملکردند", "INSO 13836-2 / 22517"),
                        ChecklistItemDef("eep04", "تست توقف بدون بار در سرعت بهره‌برداری با مسافت توقف ثبت‌شده سال قبل تطبیق داده شد", "INSO 22517"),
                        ChecklistItemDef("eep05", "تمیزکاری چاهک زیرین از پرز و گریس اشتعال‌زا و تکمیل گزارش سرویس‌های دوره‌ای تایید شد", "INSO 13836-2 / مبحث ۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۰. بالابر کوچک‌بر، غذابر (Dumbwaiter) و هم‌سطح‌ساز بار",
                    equipTypeFilter = ELEV_DUMB_ALL,
                    items = listOf(
                        ChecklistItemDef("ed01", "ظرفیت اسمی (≤ ۳۰۰kg) و ابعاد داخلی کابین غذابر مطابق حدود ممانعت از ورود نفر است", "INSO 6303-3"),
                        ChecklistItemDef("ed02", "تابلو خوانای «حمل مسافر اکیداً ممنوع» همراه با ظرفیت مجاز روی تمام درب‌ها نصب است", "INSO 6303-3"),
                        ChecklistItemDef("ed03", "تمامی درب‌های طبقات مجهز به قفل مکانیکی و اینترلاک عدم بازشدن در نبود کابین هستند", "INSO 6303-3"),
                        ChecklistItemDef("ed04", "دکمه‌های ارسال و احضار منحصراً بیرون کابین نصب بوده و چراغ حضور کابین فعال است", "INSO 6303-3"),
                        ChecklistItemDef("ed05", "مکانیسم ضدسقوط (پاراشوت / قفل آنی) در صورت عبور چاه از بالای فضای قابل تردد فعال است", "INSO 6303-3"),
                        ChecklistItemDef("ed06", "سیم‌بکسل، زنجیر تعلیق و میکروسوئیچ شل‌شدگی سیستم تعلیق غذابر در وضعیت سالم هستند", "INSO 6303-3"),
                        ChecklistItemDef("ed07", "کلید حد نهایی بالا/پایین مسیر و تایمر حداکثر زمان کار موتور بالابر به‌درستی عمل می‌کنند", "INSO 6303-3"),
                        ChecklistItemDef("ed08", "دیواره چاه و درب‌های غذابر از نظر حریق‌بندی بین طبقات و بسته‌بودن درزها تایید شدند", "INSO 6303-3 / مبحث ۳"),
                        ChecklistItemDef("ed09", "بدنه داخلی کابین غذابر فاقد لبه تیز بوده و دارای گیت/درب محافظ سقوط بار است", "INSO 6303-3"),
                        ChecklistItemDef("ed10", "در هم‌سطح‌ساز بار (داک‌لولر)، سنسور ضدله‌شدگی پاخور، شیر ترکیدگی و پایه تعمیرات قفل‌شونده سالم‌اند", "EN 1570-1")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۰-ب. بررسی ادواری غذابر و داک‌لولر موجود (پیوست ث INSO 6303-3 / EN 1570-1)",
                    equipTypeFilter = "dumbwaiter_periodic",
                    items = listOf(
                        ChecklistItemDef("edp01", "سایش زبانه قفل درب‌های غذابر و عدم امکان بازشدن بدون حضور کابین در تمام طبقات کنترل شد", "INSO 6303-3 پیوست ث"),
                        ChecklistItemDef("edp02", "تست ادواری سنسور شل‌شدگی یا پارگی تسمه/زنجیر تعلیق با شبیه‌سازی قطع تنش انجام شد", "INSO 6303-3 پیوست ث"),
                        ChecklistItemDef("edp03", "لولاهای لبه متحرک (Lip) و جوش‌های پایه نگهداری تعمیرات هم‌سطح‌ساز بار عاری از ترک‌اند", "EN 1570-1"),
                        ChecklistItemDef("edp04", "نوارهای درزگیر دود/حریق درب‌های غذابر و نبود تغییرات غیراستاندارد در مدار فرمان تایید شد", "INSO 6303-3 پیوست ث")
                    )
                ),
                ChecklistSectionDef(
                    title = "۱۱. ایمنی برق، تابلو فرمان، حفاظت و ارتینگ سیستم",
                    equipTypeFilter = ELEV_ALL,
                    items = listOf(
                        ChecklistItemDef("eel01", "کلید قطع اصلی تغذیه سه فاز قابل قفل‌گذاری (LOTO) با برچسب مدارها روی تابلو نصب است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("eel02", "تغذیه روشنایی کابین، چاه و موتورخانه از کلید قطع اصلی موتور به‌طور مستقل تفکیک شده است", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("eel03", "کلید محافظ جان (RCD 30mA) مدارهای روشنایی چاه، چاهک و پریزهای سرویس نصب و فعال است", "مبحث ۱۳ / INSO 6303-1"),
                        ChecklistItemDef("eel04", "بدنه موتور، تابلو فرمان، درایو و ترانس به سیستم ارت اصلی ساختمان متصل هستند", "مبحث ۱۳ و ۱۵"),
                        ChecklistItemDef("eel05", "ریل‌های راهنما، سازه چاه، درب‌های فلزی طبقات و کابین به شبکه هم‌بندی ارت متصل شده‌اند", "INSO 6303-1 / مبحث ۱۳"),
                        ChecklistItemDef("eel06", "مدارهای قدرت از مدارهای فرمان و ایمنی داخل تابلو و داکت‌های چاه به‌درستی جدا شده‌اند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("eel07", "کابل‌ها و ترمینال‌های مدار ایمنی بدون روکش زخمی و فاقد هرگونه پل‌شدگی (Bypass) هستند", "INSO 6303-1 / 6303-20"),
                        ChecklistItemDef("eel08", "تجهیزات حفاظت اضافه‌بار و اتصال کوتاه در تابلو استاندارد بوده و فاقد فیوز دست‌ساز است", "مبحث ۱۳"),
                        ChecklistItemDef("eel09", "روشنایی اضطراری موتورخانه و جلوی تابلو کنترل در زمان قطع برق شبکه به‌درستی کار می‌کند", "INSO 6303-1 / 13836-1"),
                        ChecklistItemDef("eel10", "تغذیه اضطراری آژیر و اینترکام کابین پس از قطع کلید اصلی قدرت بدون اختلال فعال می‌ماند", "INSO 6303-1 / 6303-20")
                    )
                )
            )
        ),

        // ==================== 5. PRESSURE VESSELS & TANKS ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "pressure",
            name = "مخازن تحت فشار",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی فنی مخازن تحت فشار و ذخیره",
            subItems = listOf(
                ServiceSubItem("ضخامت‌سنجی التراسونیک، بررسی PSV و تست فشار", 26_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("vesselType", "نوع تجهیز تحت فشار", "sel", listOf("مخزن تحت فشار (عمومی)", "دیگ بخار", "دیگ / مخزن آبگرم", "مخزن هوای فشرده", "اتوکلاو", "مخزن LPG / کرایوژنیک", "مخزن ذخیره اتمسفریک (API 653)", "مبدل حرارتی", "سایر")),
                SpecFieldDef("designCode", "کد / استاندارد طراحی", "combo", listOf("ASME VIII", "ISIRI 18132", "API 510", "API 650 / 653", "BS / EN", "TEMA")),
                SpecFieldDef("fluid", "سیال داخل مخزن", "combo", listOf("هوا", "بخار", "آب", "گاز طبیعی", "LPG / آمونیاک", "هیدروکربن", "سایر")),
                SpecFieldDef("designPress", "فشار طراحی (bar)", "text"),
                SpecFieldDef("designTemp", "دمای طراحی (°C)", "text"),
                SpecFieldDef("mawp", "حداکثر فشار کاری مجاز — MAWP (bar)", "text"),
                SpecFieldDef("volume", "حجم (لیتر / مترمکعب)", "text"),
                SpecFieldDef("material", "جنس بدنه", "combo", listOf("کربن استیل (A516/St37)", "استنلس استیل (SS 304/316)", "آلیاژی", "سایر")),
                SpecFieldDef("manufacturer", "سازنده", "text"),
                SpecFieldDef("serialNo", "شماره سریال / پلاک", "text"),
                SpecFieldDef("yearBuilt", "سال ساخت", "text"),
                SpecFieldDef("location", "محل نصب / تگ تجهیز", "text")
            ),
            tests = listOf(
                TestTemplateDef("حداقل ضخامت اندازه‌گیری شده بدنه / پوسته (UT Grid)", "mm", ">=", "4", PRESS_ALL),
                TestTemplateDef("حداقل ضخامت کله‌گی / عدسی‌ها (UT)", "mm", ">=", "4", "air_vessel,steam_boiler,autoclave,lpg_cryo,heat_exchanger"),
                TestTemplateDef("حداقل ضخامت ورق کف مخزن ذخیره (UT / MFL)", "mm", ">=", "5", "storage_tank"),
                TestTemplateDef("حداقل ضخامت ورق سقف و رینگ بالایی مخزن ذخیره (UT)", "mm", ">=", "4", "storage_tank"),
                TestTemplateDef("اختلاف ضخامت با حداقل ضخامت محاسباتی مجاز (t_min)", "mm", ">=", "0.5", PRESS_ALL),
                TestTemplateDef("عمر باقیمانده تا ضخامت حداقل (حد = فاصله بازرسی بعدی)", "سال", ">=", "2", PRESS_ALL),
                TestTemplateDef("نرخ خوردگی سالانه برآوردی (Corrosion Rate)", "mm/yr", "<=", "0.25", PRESS_ALL),
                TestTemplateDef("فشار تنظیم شیر اطمینان (PSV Set Pressure) ≤ MAWP", "bar", "<=", "12", "air_vessel,steam_boiler,autoclave,lpg_cryo,heat_exchanger"),
                TestTemplateDef("شیر اطمینان دوم دیگ بخار: فشار تنظیم ≤ MAWP", "bar", "<=", "", "steam_boiler"),
                TestTemplateDef("فشار قطع کمپرسور (Cut-out) ≤ MAWP", "bar", "<=", "", "air_vessel"),
                TestTemplateDef("تست بازشدگی مجدد (Pop Test) و نشست شیر اطمینان", "", "manual", "بازشدن در فشار ست بدون نشتی", "air_vessel,steam_boiler,autoclave,lpg_cryo,heat_exchanger"),
                TestTemplateDef("فشار قطع پرشرسوئیچ بالا و پایین", "bar", "<=", "10", "air_vessel,steam_boiler,autoclave,lpg_cryo"),
                TestTemplateDef("خطای فشارسنج نصب‌شده نسبت به مانومتر مرجع", "%", "<=", "2", "air_vessel,steam_boiler,autoclave,lpg_cryo,heat_exchanger"),
                TestTemplateDef("خطای ترمومتر و کنترلر دما در چرخه استریل / فرآیند", "°C", "<=", "1.5", "autoclave,steam_boiler,heat_exchanger"),
                TestTemplateDef("تست قفل درب و اینترلاک فشار باقیمانده اتوکلاو", "", "manual", "عدم امکان بازشدن در فشار > 0.05 bar", "autoclave"),
                TestTemplateDef("تست عملکرد شیر برقی اضطراری (ESD) و شیر اضافه جریان LPG", "", "manual", "بسته‌شدن فوری در قطع هوا/برق", "lpg_cryo"),
                TestTemplateDef("فشار تست هیدرواستاتیک پوسته / لوله‌ها (ضریب ۱.۳ تا ۱.۵ طراحی)", "bar", ">=", "0", "air_vessel,steam_boiler,autoclave,lpg_cryo,heat_exchanger"),
                TestTemplateDef("مدت زمان نگهداشت فشار تست هیدرواستاتیک بدون افت", "min", ">=", "30", "air_vessel,steam_boiler,autoclave,lpg_cryo,heat_exchanger"),
                TestTemplateDef("آزمون غیرمخرب جوش‌ها، نازل‌ها و تیوب‌شیت (PT / MT / UT)", "", "manual", "فاقد ترک و ناپیوستگی", PRESS_ALL),
                TestTemplateDef("تست نشتی اتصالات، فلنج‌ها و دسته‌لوله‌های مبدل در فشار کاری", "", "manual", "بدون نشتی و اختلاط دو سیال", PRESS_ALL),
                TestTemplateDef("تست وکیوم‌باکس جوش‌های کف و زاویه کف-بدنه مخزن ذخیره (Vacuum Box)", "", "manual", "بدون حباب و نشتی", "storage_tank"),
                TestTemplateDef("شاقولی پوسته و نشست پیرامونی فونداسیون مخزن ذخیره", "mm", "<=", "15", "storage_tank"),
                TestTemplateDef("عملکرد فشار باز و خلا شیر تنفسی (PV Vent) مخزن ذخیره", "", "manual", "بازشدن روان بدون گیرکردن دیسک", "storage_tank"),
                TestTemplateDef("ضخامت رنگ و عایق پوشش ضدخوردگی (DFT) بدنه مخزن", "μm", ">=", "250", "storage_tank,lpg_cryo"),
                TestTemplateDef("اختلاف فشار دو طرف مبدل حرارتی (ΔP پوسته و تیوب)", "bar", "<=", "1.5", "heat_exchanger"),
                TestTemplateDef("مقاومت ارت هم‌بندی مخزن، سکو و لوله‌های ورودی/خروجی", "Ω", "<=", "1", PRESS_ALL)
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. شناسنامه فنی، پلاک مشخصات، بدنه و Fit-For-Service",
                    equipTypeFilter = PRESS_ALL,
                    items = listOf(
                        ChecklistItemDef("pr1", "پلاک مشخصات سازنده (MAWP، دمای طراحی، ضخامت اسمی، استاندارد، سال ساخت) خوانا و با Data Sheet منطبق است", "API 510 — ASME VIII"),
                        ChecklistItemDef("pr1b", "نقشه نقاط ضخامت‌سنجی (TML)، نرخ خوردگی، عمر باقیمانده (API 579/580) و بازه بازرسی بعدی مستند است", "API 510 — API 579/580"),
                        ChecklistItemDef("pr2", "بدنه و عدسی‌ها فاقد خوردگی حفره‌ای (Pitting)، فرورفتگی، تاول، ورقه‌شدگی و نشتی است", "API 510 — API 571"),
                        ChecklistItemDef("pr2b", "خطوط جوش طولی، محیطی، نازل‌ها، پیچ و مهره فلنج‌ها بدون ترک، آندرکات یا خوردگی‌اند", "ASME Sec VIII Div.1"),
                        ChecklistItemDef("pr2c", "پایه‌ها، سدل‌ها، بولت‌های مهاری فونداسیون و دریچه بازدید (Manway) با رعایت مجوز فضای محصور و گاززدایی (در صورت ورود) سالم‌اند", "API 510 — OSHA 1910.146"),
                        ChecklistItemDef("pr2d", "بازرس دارای صلاحیت API 510 / 653 (یا معادل) بوده و تصمیم Fit-For-Service به‌روزرسانی شده است", "API 510 / 653 — API 579")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. مخازن هوای فشرده، شیر اطمینان (PSV) و مانومتر",
                    equipTypeFilter = "air_vessel",
                    items = listOf(
                        ChecklistItemDef("pr3", "شیر اطمینان دارای گواهی کالیبراسیون، پلمب معتبر، ظرفیت کافی و مسیر تخلیه ایمن به بیرون است", "API 520 / 576"),
                        ChecklistItemDef("pr3b", "هیچ شیر قطع‌کن (Isolation Valve) در مسیر بین مخزن و شیر اطمینان نصب نشده است", "ASME VIII — API 576"),
                        ChecklistItemDef("pr4", "شیر تخلیه کندانس و رطوبت (Drain / Auto-Drain) در پایین‌ترین نقطه کف مخزن بدون گرفتگی و فعال است", "ISIRI 18132"),
                        ChecklistItemDef("pr4b", "پرشرسوئیچ قطع کمپرسور در زیر فشار تنظیم PSV عمل کرده و مانومتر دارای خط قرمز حد مجاز است", "API 576 — ISIRI 18132"),
                        ChecklistItemDef("pr4c", "شیر سه‌راهه تست زیر مانومتر، سپراتور رطوبت/روغن و شیر یک‌طرفه خط تغذیه در مسیر هوای فشرده موجود است", "ISIRI 18132"),
                        ChecklistItemDef("pr4c2", "پایه‌های مخزن هوا بدون لرزش غیرعادی با لرزه‌گیر مناسب به فونداسیون مهار شده و اتصالات خروجی دارای شل‌گیر است", "ASME VIII"),
                        ChecklistItemDef("pr4c3", "دریچه بازدید دستی (Handhole / Inspection Opening) و واشر آب‌بند آن بدون زنگ‌زدگی و نشتی است", "ASME VIII Div.1"),
                        ChecklistItemDef("pr4c4", "خروجی شیر تخلیه کندانس و خروجی اگزوز کمپرسور به سپراتور روغن-آب هدایت شده و خطر پاشش ندارد", "ISIRI 18132"),
                        ChecklistItemDef("pr4c5", "دمای هوای ورودی به مخزن و افترکولر کمپرسور در محدوده ایمن (پیشگیری از خوداشتعالی روغن داخل رسیور) است", "OSHA / CGA"),
                        ChecklistItemDef("pr4c6", "لوله‌های اتصال کوپر/فولادی مخزن به کمپرسور دارای ساپورت، عایق ارتعاش و بدون خم‌شدگی و ترک خستگی‌اند", "ASME B31.3")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. الزامات ویژه دیگ‌های بخار و ظروف پخت حرارتی",
                    equipTypeFilter = "steam_boiler",
                    items = listOf(
                        ChecklistItemDef("pr4e", "سیستم دبل کنترل سطح آب (LWCO)، عایق حرارتی لوله‌های بخار و تله‌های بخار (Steam Trap) سالم‌اند", "ASME Sec I"),
                        ChecklistItemDef("pr4f", "سختی‌سنجی آب ورودی، بلودان و شیشه آب‌نمای محافظ‌دار مطابق دستورالعمل انجام می‌شود", "ISIRI 7911"),
                        ChecklistItemDef("pr4g", "شیر اطمینان دوبل با لوله تخلیه مستقل به بیرون و بدون شیر قطع زیرین نصب شده است", "ISIRI 7911 — ASME Sec I"),
                        ChecklistItemDef("pr4h", "لوله تغذیه آب، چک‌والو خط برگشت کندانس، دماسنج و پرشرسوئیچ حدی با ریست دستی سالم‌اند", "ASME CSD-1"),
                        ChecklistItemDef("pr4i", "مقررات بازرسی داخلی (رسوب‌زدایی لوله‌های آتشخوار/آب‌خوار و نسوزهای کوره) مطابق برنامه ثبت شده است", "ISIRI 7911"),
                        ChecklistItemDef("pr4j", "سیفون (Pigtail / U-Tube) زیر فشارسنج بخار پر از آب و سالم بوده و نشانگر فشار بدون لرزش و رسوب است", "ASME Sec I"),
                        ChecklistItemDef("pr4k", "مانومتر دارای صفحه خوانا با دامنه ۱.۵ تا ۲ برابر فشار کاری و علامت قرمز حداکثر فشار مجاز (MAWP) است", "ISIRI 7911"),
                        ChecklistItemDef("pr4l", "شیرهای اصلی خروجی بخار (Main Steam Stop Valve) بدون نشتی گلند، عایق‌بندی‌شده و با ساپورت مقاوم در برابر ضربه قوچ‌اند", "ASME B31.1"),
                        ChecklistItemDef("pr4m", "تانک کندانس و منبع آب تغذیه دارای دماسنج، هواکش، کنترل سطح و تخلیه ایمن سرریز هستند", "ISIRI 7911"),
                        ChecklistItemDef("pr4n", "لوله تخلیه زیرآب (Bottom Blowdown) به تانک بلودان ایمن با فشار آزاد هدایت شده و شیر آن دوتایی و بدون نشتی است", "ASME Sec I")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. الزامات اختصاصی اتوکلاو (بیمارستانی، آزمایشگاهی و صنعتی)",
                    equipTypeFilter = "autoclave",
                    items = listOf(
                        ChecklistItemDef("pr4d", "اینترلاک مکانیکی و فشار درب اتوکلاو مانع باز شدن درب هنگام وجود فشار/بخار باقیمانده می‌شود", "ASME PVHO — EN 285"),
                        ChecklistItemDef("au2", "واشر (گسکت) سیلیکونی درب، لولا، کلمپ‌ها و مکانیسم قفل‌شونده بدون پارگی و لقی است", "EN 285 / OSHA"),
                        ChecklistItemDef("au3", "شیر اطمینان چمبر و ژاکت، فشارسنج‌های دوگانه و رکوردر ثبت دما و فشار سیکل استریل فعال‌اند", "EN 285"),
                        ChecklistItemDef("au4", "تست بووی-دیک (Bowie-Dick)، نشانگرهای بیولوژیکی و دستورالعمل تخلیه ایمن سبدها کنترل شد", "ISO 17665"),
                        ChecklistItemDef("au5", "تله بخار چمبر، فیلتر باکتری‌گیر هوای ورودی و مسیر تخلیه بخار داغ بدون ایجاد خطر سوختگی اپراتور است", "EN 285"),
                        ChecklistItemDef("au6", "شیرهای بازوئی/چرخ‌دستی قفل‌کن درب بدون لقی، ترک یا سایش رزوه و مجهز به میکروسوئیچ تایید بسته شدن کامل‌اند", "EN 285"),
                        ChecklistItemDef("au7", "پمپ وکیوم، شیر فشارشکن بخار ورودی (PRV) و گیج فشار ژاکت/محفظه کالیبره و بدون نشتی‌اند", "ISO 17665"),
                        ChecklistItemDef("au8", "سطوح داغ لوله بخار و درب در صورت تماس اپراتور دارای حفاظ حرارتی و تابلو هشدار سوختگی هستند", "OSHA 1910"),
                        ChecklistItemDef("au9", "برق تغذیه اتوکلاو دارای کلید قطع اضطراری در دسترس اپراتور، کلید RCD و اتصال ارت بدنه است", "IEC 61010-2-040"),
                        ChecklistItemDef("au10", "پرسنل اپراتور گواهینامه کار ایمن با اتوکلاو و دستکش نسوز/عینک محافظ هنگام تخلیه بار در اختیار دارند", "ISO 17665")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. مخازن LPG، آمونیاک، گازهای فشرده و کرایوژنیک",
                    equipTypeFilter = "lpg_cryo",
                    items = listOf(
                        ChecklistItemDef("lp1", "شیرهای اضافه جریان (Excess Flow Valve)، یک‌طرفه و شیرهای برقی قطع اضطراری (ESD) فعال‌اند", "NFPA 58 — ASME VIII"),
                        ChecklistItemDef("lp2", "سیستم خنک‌کننده آب‌پاش (Water Deluge / Spray) بالای مخزن و دتکتور گاز محیطی در دسترس و سالم‌اند", "NFPA 58"),
                        ChecklistItemDef("lp3", "گیج درصد حجمی (Rotogauge / Magnetic Gauge)، دماسنج و خط قرمز حداکثر پرشدگی (۸۵٪) خواناست", "NFPA 58"),
                        ChecklistItemDef("lp4", "فاصله ایمن از ساختمان‌ها، تابلوهای منع شعله، حصار پیرامونی و پاپوش بتنی نسوز پایه‌ها رعایت شده است", "NFPA 58"),
                        ChecklistItemDef("lp5", "در مخازن کرایوژنیک، وضعیت خلأ جداره دوجداره (عدم تعریق/یخ‌زدگی غیرعادی بدنه) و دیسک ترکیدگی (Rupture Disc) کنترل شد", "CGA S-1.3"),
                        ChecklistItemDef("lp6", "اواپراتور محیطی/بخار مخزن کرایوژنیک، رگولاتور فشار، گیج دیفرانسیل سطح و شیرهای فشارشکن سالم و عاری از یخ‌زدگی شدیدند", "CGA P-18"),
                        ChecklistItemDef("lp7", "شیرهای اطمینان دوتایی با منیفولد سه‌راهه تغییر مسیر (Changeover Valve) برای سرویس دوره بدون تخلیه مخزن نصب‌اند", "ASME VIII / NFPA 58"),
                        ChecklistItemDef("lp8", "بولت‌های اتصال تکیه‌گاه مخزن به فونداسیون، مسیر تخلیه خودروی سوخت‌رسان و کلمپ ارت تانکر آماده و سالم‌اند", "NFPA 58 / NFPA 77"),
                        ChecklistItemDef("lp9", "تمامی شیرها، فلنج‌ها و اتصالات دارای تگ شناسایی (Valve Tag)، کد رنگ استاندارد و دسترسی سریع بدون مانع هستند", "NFPA 58"),
                        ChecklistItemDef("lp10", "در مخازن آمونیاک، ایستگاه دوش‌واش و چشم‌شوی اضطراری، بادنما، ماسک تنفسی SCBA و دتکتور NH3 در دسترس‌اند", "IIAR / OSHA")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. مخازن ذخیره اتمسفریک و حوضچه مهار نشت (دایک)",
                    equipTypeFilter = "storage_tank",
                    items = listOf(
                        ChecklistItemDef("pr5", "شیر تنفسی (PV Vent)، شعله‌گیر (Flame Arrester) و دریچه اضطراری بام مخزن سالم است", "API 653 — API 2000"),
                        ChecklistItemDef("pr5b", "دایک (Bund Wall) پیرامونی سالم بوده، ظرفیت ۱۱۰٪ بزرگ‌ترین مخزن را دارد و شیر تخلیه آن بسته است", "NFPA 30 — API 653"),
                        ChecklistItemDef("pr6", "نردبان دسترسی، سکو، هندریل سقف و اتصال ارت بدنه و سقف شناور/ثابت سالم است", "API 653"),
                        ChecklistItemDef("pr6b", "لول‌سنج (Level Gauge) خوانا و آلارم سرریز (High-High Level Alarm) روی مخزن فعال است", "API 2350"),
                        ChecklistItemDef("pr6c", "نشست پیرامونی فونداسیون، عایق کف (Chime Seal) و خطوط تخلیه و فوم‌پاش ثابت کنار مخزن بررسی شدند", "API 653 — NFPA 11"),
                        ChecklistItemDef("pr6d", "انواع سقف شناور: وضعیت آب‌بند پیرامونی (Rim Seal)، تخلیه آب باران سقف و سیم‌های هم‌بندی شانت سالم‌اند", "API 653"),
                        ChecklistItemDef("pr6e", "لوله‌های ونت اضطراری، گیج هچ (Gauge Hatch) خودبسته‌شو و دریچه‌های نمونه‌گیری بدون فرار بخار و آسیب هستند", "API 2000"),
                        ChecklistItemDef("pr6f", "شیرهای اصلی ورودی و خروجی ریشه مخزن (Tank Root Valves) از نوع ایمن در آتش (Fire-safe) و قابل دسترس سریع‌اند", "NFPA 30"),
                        ChecklistItemDef("pr6g", "سیستم حفاظت کاتدیک کف مخزن (CP) و پتانسیل حفاظتی اندازه‌گیری‌شده در محدوده استاندارد بدون خوردگی است", "API RP 651"),
                        ChecklistItemDef("pr6h", "سازه پله حلزونی یا نردبان قفس‌دار، توری حفاظتی بالای سقف و پوشش ضدلغزش پله‌ها سالم و بدون خوردگی‌اند", "API 653 — OSHA")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. مبدل‌های حرارتی پوسته-لوله، صفحه‌ای و ظروف فرآیندی",
                    equipTypeFilter = "heat_exchanger",
                    items = listOf(
                        ChecklistItemDef("hx1", "پلاک مشخصات مجزا برای سمت پوسته (Shell Side) و سمت لوله (Tube Side) با فشار/دمای طراحی خوانا موجود است", "TEMA — ASME VIII"),
                        ChecklistItemDef("hx2", "شیر اطمینان انبساط حرارتی (Thermal Relief PSV) در هر دو مسیر پوسته و تیوب هنگام ایزوله‌شدن سیال فعال است", "API 521"),
                        ChecklistItemDef("hx3", "درزهای واشر سرپوش (Channel Cover)، فلنج‌های تیوب‌شیت و واشرهای مبدل صفحه‌ای بدون نشتی یا چکه خارجی‌اند", "API 510"),
                        ChecklistItemDef("hx4", "آزمون نشتی بین دو سمت (Tube Integrity / Hydrostatic Shell Test) عدم شکستگی تیوب و اختلاط دو سیال را تایید کرد", "ASME PCC-2"),
                        ChecklistItemDef("hx5", "پله‌های ساپورت کشویی (Sliding Saddle) آزاد برای انبساط حرارتی بوده و عایق حفاظت پرسنلی سطوح >۶۰°C نصب است", "OSHA / ASME"),
                        ChecklistItemDef("hx6", "شیرهای ونت هواگیری (Vent) و تخلیه (Drain) و گیج‌های دما/فشار ورودی و خروجی دو سیال سالم و کالیبره‌اند", "API 510"),
                        ChecklistItemDef("hx7", "در مبدل‌های صفحه‌ای، ضخامت بسته صفحه‌ها (Tightening Dimension A)، پیچ‌های جمع‌کننده و کاور پاشش نصب هستند", "TEMA / ASME"),
                        ChecklistItemDef("hx8", "مفتول‌ها، پیچ و مهره فلنج‌های کله‌گی و دسته‌لوله‌ها دارای طول درگیری کامل رزوه و بدون خوردگی گلوانیک‌اند", "ASME PCC-1"),
                        ChecklistItemDef("hx9", "مسیر شیربند و تخلیه جهت ایزولاسیون ایمن با فلنج کور (Blind Flange / Spectacle Blind) در تعمیرات تعبیه شده است", "OSHA 1910.147"),
                        ChecklistItemDef("hx10", "پاکسازی، ضخامت‌سنجی تیوب‌شیت/نازل‌ها و کنترل خوردگی بافل‌ها/تیوب‌ها مطابق برنامه بازرسی ثبت شده است", "API 510")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. هم‌بندی الکتریکی، عایق حرارتی و علائم ایمنی محیطی",
                    equipTypeFilter = PRESS_ALL,
                    items = listOf(
                        ChecklistItemDef("pr7", "بدنه مخزن و جامپر فلنج‌های سیالات قابل اشتعال به شبکه ارت هم‌بندی متصل است", "NFPA 77"),
                        ChecklistItemDef("pr8", "تابلوی هشدار مشخصات سیال، حریم ایمنی، SDS و کپسول اطفای متناسب در مجاورت مخزن نصب است", "آیین‌نامه ظروف تحت فشار"),
                        ChecklistItemDef("pr9", "در صورت وجود عایق حرارتی، درزهای روکش آلومینیومی بدون نفوذ آب باران (پیشگیری از خوردگی زیر عایق CUI) است", "API RP 583"),
                        ChecklistItemDef("pr10", "دسترسی سکوها، نردبان‌ها، نورپردازی محوطه و محافظ حرارتی سطوح داغ برای بازرسی و بهره‌برداری ایمن فراهم است", "OSHA 1910")
                    )
                )
            )
        ),

        // ==================== 6. BOILER ROOM ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "boilerroom",
            name = "موتورخانه",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی ایمنی موتورخانه و مشعل",
            subItems = listOf(
                ServiceSubItem("آنالیز احتراق، تست کنترلرها، شیر اطمینان و ایمنی گاز", 19_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("fuelType", "نوع سوخت اصلی", "sel", listOf("گاز طبیعی", "گازوئیل", "دوگانه‌سوز", "مازوت", "سایر")),
                SpecFieldDef("boilerType", "نوع تجهیز / دیگ غالب", "sel", listOf("دیگ بخار", "دیگ آبگرم", "ترکیبی (بخار + آبگرم)", "چیلر جذبی / تراکمی", "بوسترپمپ و کلکتور")),
                SpecFieldDef("boilerCount", "تعداد دیگ / دستگاه", "text"),
                SpecFieldDef("totalCapacity", "ظرفیت کل (kcal/h یا ton/h یا TR)", "text"),
                SpecFieldDef("burnerModel", "نوع و مدل مشعل / مدولاسیون", "combo", listOf("گازی فن‌دار تک‌مرحله", "گازی دومرحله / مدولار", "دوگانه‌سوز صنعتی", "اتمسفریک", "ندارد (چیلر/پمپ)")),
                SpecFieldDef("operatingPressure", "فشار و دمای کاری طراحی (bar / °C)", "text"),
                SpecFieldDef("chimneyType", "جنس و نوع دودکش", "combo", listOf("گالوانیزه عایق‌دار دوجداره", "استیل نسوز", "فولادی با عایق پشم‌سنگ", "آجری / بتنی")),
                SpecFieldDef("safetyDevice", "وضعیت شیرهای اطمینان (PSV) و LWCO", "combo", listOf("پلمب معتبر و کالیبره", "نیاز به کالیبراسیون / تعویض", "فاقد پلمب معتبر")),
                SpecFieldDef("buildingUse", "کاربری ساختمان / واحد", "combo", listOf("اداری", "بیمارستانی", "صنعتی", "مسکونی", "تجاری", "هتل", "استخر و ورزشی")),
                SpecFieldDef("location", "محل استقرار موتورخانه", "combo", listOf("زیرزمین اول/دوم", "همکف / اتاق مجزا", "بام (پشت‌بام)", "سوله صنعتی"))
            ),
            tests = listOf(
                TestTemplateDef("غلظت گاز مونوکسید کربن (CO) در دودکش", "ppm", "<=", "200", "steam,hot_water,chiller,gas_train"),
                TestTemplateDef("غلظت اکسیژن (O₂) در گاز دودکش", "%", "<=", "6", "steam,hot_water,gas_train"),
                TestTemplateDef("غلظت NOx در گاز دودکش", "ppm", "<=", "120", "steam,hot_water,gas_train"),
                TestTemplateDef("راندمان احتراق مشعل (آنالیز احتراق)", "%", ">=", "82", "steam,hot_water,gas_train"),
                TestTemplateDef("دمای گاز دودکش خروجی در بار کامل", "°C", "<=", "250", "steam,hot_water,gas_train"),
                TestTemplateDef("مکش و فشار منفی دودکش (Draft Test)", "", "manual", "مکش مثبت بدون پس‌زدن دود", "steam,hot_water,chiller,gas_train"),
                TestTemplateDef("غلظت اکسیژن محیطی و CO داخل موتورخانه در حین کارکرد کامل", "ppm", "<=", "25", BOILER_ALL),
                TestTemplateDef("فشار منظم گاز ورودی پس از رگولاتور", "mbar", "<=", "25", "gas_train,steam,hot_water"),
                TestTemplateDef("زمان تریپ و قطع مشعل با افت یا افزایش فشار گاز", "s", "<=", "3", "gas_train"),
                TestTemplateDef("تست تریپ دتکتور گاز در ۲۰٪ LEL و قطع شیر برقی", "", "manual", "قطع فوری جریان گاز", "gas_train,steam,hot_water,pump_piping"),
                TestTemplateDef("تست نشتی رگولاتور و شیرهای برقی دوگانه قطار گاز", "", "manual", "بدون نشتی و افت فشار", "gas_train"),
                TestTemplateDef("فشار پمپ سوخت مایع و نشتی خطوط / فیلتر", "bar", ">=", "7", "steam,hot_water,gas_train"),
                TestTemplateDef("مخزن روزانه سوخت: نشتی، سرریز و دایک", "", "manual", "سالم و ایمن", "steam,hot_water,gas_train"),
                TestTemplateDef("زمان واکنش قطع شعله مشعل (فتوسل / میله یون)", "s", "<=", "3", "steam,hot_water,gas_train"),
                TestTemplateDef("عملکرد قطع‌کن کم‌آبی (LWCO) و آلارم سطح پایین", "", "manual", "قطع ایمن مشعل", "steam"),
                TestTemplateDef("فشار بخار کاری / کنترل حد بالای فشار بخار High Limit (≤ ست PSV)", "bar", "<=", "10", "steam,pump_piping"),
                TestTemplateDef("کنترل حد بالای دمای آب (High Limit Aquastat)", "°C", "<=", "95", "hot_water,pump_piping"),
                TestTemplateDef("اختلاف فشار دو سر صافی / پمپ سیرکولاسیون گرمایش", "bar", "<=", "1.5", "hot_water,chiller,pump_piping"),
                TestTemplateDef("تست فشار پیش‌شارژ منبع انبساط دیافراگمی و عمل‌کرد شیر هواگیری", "bar", ">=", "1", "hot_water,pump_piping"),
                TestTemplateDef("لرزش و صدای مجاز الکتروپمپ‌های سیرکولاسیون و بوستر", "dB", "<=", "82", "pump_piping,chiller"),
                TestTemplateDef("تست خطای کلید جریان آب (Flow Switch) در مسیر چیلر / دیگ", "", "manual", "قطع ایمن ظرف <= 3 ثانیه", "chiller,pump_piping"),
                TestTemplateDef("میزان خلأ ژنراتور / ابزوربر چیلر جذبی (مقدار نشتی)", "mmHg", "<=", "5", "chiller"),
                TestTemplateDef("غلظت کلر آزاد / تست میکروبی آب تشتک برج خنک‌کن", "ppm", ">=", "1", "chiller"),
                TestTemplateDef("اختلاف دمای رفت و برگشت برج خنک‌کن / چیلر (ΔT طراحی)", "°C", ">=", "4", "chiller"),
                TestTemplateDef("دمای سطح خارجی جداره عایق‌شده دیگ و کلکتورها", "°C", "<=", "55", "steam,hot_water,pump_piping"),
                TestTemplateDef("سختی کل آب سختی‌گیر ورودی مدار گرمایش/چیلر", "ppm", "<=", "50", BOILER_ALL),
                TestTemplateDef("تست بازشدن دستی/عملکرد شیر اطمینان دیگ و منبع", "", "manual", "بدون گرفتگی و نشتی", BOILER_ALL),
                TestTemplateDef("مقاومت ارت بدنه دیگ‌ها، مشعل‌ها، کلکتور، پمپ‌ها و تابلو", "Ω", "<=", "0.1", BOILER_ALL)
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. تهویه هوا، دودکش و ایمنی عمومی موتورخانه",
                    equipTypeFilter = BOILER_ALL,
                    items = listOf(
                        ChecklistItemDef("br1", "دریچه تامین هوای تازه احتراق با مساحت استاندارد باز و بدون مسدودشدگی موجود است", "مبحث ۱۴ و ۱۷"),
                        ChecklistItemDef("br1b", "قطر، شیب، آب‌بندی و عایق دودکش و کلاهک H با ارتفاع استاندارد بالای بام اجرا شده است", "مبحث ۱۷ — NFPA 54"),
                        ChecklistItemDef("br1c", "شیر قطع دستی اضطراری گاز و کلید قطع برق اضطراری موتورخانه در بیرون درب ورودی نصب است", "مبحث ۱۴ و ۱۷"),
                        ChecklistItemDef("br1d", "درب موتورخانه مقاوم در برابر حریق و خودبسته‌شو بوده و موتورخانه فاقد انبارش مواد قابل اشتعال است", "مبحث ۳ — مبحث ۱۴"),
                        ChecklistItemDef("br1e", "کف موتورخانه تمیز، بدون آب‌گرفتگی/نشت روغن و مجهز به کف‌شوی یا پمپ کف‌کش است", "مبحث ۱۴"),
                        ChecklistItemDef("br1f", "تهویه بالا و پایین موتورخانه متناسب با توان حرارتی کل تجهیزات برای خروج گرما و گازهای سبک/سنگین فعال است", "مبحث ۱۴")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. قطار گاز، دتکتور نشت و سیستم ایمنی مشعل",
                    equipTypeFilter = "gas_train",
                    items = listOf(
                        ChecklistItemDef("br2", "شیر قطع سریع، صافی، رگولاتور، گیج فشار و شیرهای برقی دوگانه (Double Solenoid) روی قطار گاز نصب و سالم‌اند", "NFPA 85 — مبحث ۱۷"),
                        ChecklistItemDef("br2a", "پرشرسوئیچ حداقل و حداکثر فشار گاز به مدار فرمان مشعل متصل و تست شد", "EN 676 — NFPA 85"),
                        ChecklistItemDef("br2c", "دتکتور گاز شهری و CO بالای مشعل و دیگ نصب و متصل به شیر برقی قطع‌کن و آژیر اخطار است", "مبحث ۱۷ — شرکت ملی گاز"),
                        ChecklistItemDef("br2d", "فتوسل / الکترود یونیزاسیون تمیز و سالم بوده و جرقه/شعله بدون انفجار اولیه تشکیل می‌شود", "EN 676"),
                        ChecklistItemDef("br2e", "لوله‌کشی گاز با رنگ استاندارد زرد، دارای بست محکم و عاری از هرگونه نشتی در اتصالات است", "مبحث ۱۷"),
                        ChecklistItemDef("br2f", "دمپر هوای ورودی مشعل، پیش‌تخلیه کوره (Pre-purge) و خط تخلیه هواکش رگولاتور (Vent Line) به بیرون هدایت شده‌اند", "NFPA 85"),
                        ChecklistItemDef("br2g", "سیستم بررسی نشتی شیرهای برقی (Valve Proving System) در مشعل‌های بالای ۱۲۰۰kW نصب و سالم است", "EN 676 / NFPA 85"),
                        ChecklistItemDef("br2h", "شیرهای سوزنی زیر گیج فشار گاز، شیر تخلیه هوای قطار و عایق دی‌الکتریک ورودی کنتور سالم و بدون نشتی‌اند", "مبحث ۱۷"),
                        ChecklistItemDef("br2i", "تغییر وضعیت سوخت مشعل‌های دوگانه‌سوز، پمپ گازوئیل، صافی سوخت مایع و شیلنگ‌های انعطاف‌پذیر سالم‌اند", "EN 267"),
                        ChecklistItemDef("br2j", "لبه مشعل در دیگ محکم و آب‌بند شده (بدون نشت گاز داغ کوره) و میکروسوئیچ بازبودن لولای مشعل فعال است", "EN 676")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. دیگ بخار، شیشه آب‌نما و کنترلرهای ایمنی بخار",
                    equipTypeFilter = "steam",
                    items = listOf(
                        ChecklistItemDef("br3s", "شیر اطمینان دیگ بخار دارای پلمب معتبر، بدون شیر قطع زیرین و با لوله تخلیه ایمن به بیرون است", "ASME I — ISIRI 7911"),
                        ChecklistItemDef("br5", "شیشه آب‌نما (Sight Glass) با حفاظ شیشه‌ای، شیر تست و شیر بلودان در دیگ بخار سالم و شفاف است", "ISIRI 7911"),
                        ChecklistItemDef("br5s1", "دو کنترلر مستقل سطح آب (LWCO) با تست تخلیه دستی (Blowdown) و قطع فوری مشعل تست شدند", "ASME CSD-1"),
                        ChecklistItemDef("br5s2", "کنترلر فشار کاری، پرشرسوئیچ حدی (High Pressure Cutout) با ریست دستی و سختی‌گیر در مدار فعال‌اند", "ISIRI 7911"),
                        ChecklistItemDef("br5s3", "پمپ تغذیه آب دیگ (رزرو/اصلی)، شیر یک‌طرفه خط تغذیه و تانک کندانس بدون رسوب و نشتی‌اند", "ASME Sec I"),
                        ChecklistItemDef("br5s4", "عایق بدنه دیگ بخار، دریچه انفجاری کوره و نشانگر دمای آب تغذیه سالم و خوانا هستند", "ISIRI 7911"),
                        ChecklistItemDef("br5s5", "تست بلودان مداوم و متناوب (TDS Control) و گزارش شیمی آب دیگ بخار مطابق برنامه روزانه ثبت می‌شود", "ISIRI 7911"),
                        ChecklistItemDef("br5s6", "سیفون Uشکل زیر مانومتر بخار، شیر سه‌راهه کالیبراسیون و شیر برقی/دستی بلودان بدون گرفتگی و نشتی‌اند", "ASME Sec I"),
                        ChecklistItemDef("br5s7", "دسترسی ایمن به سکو و پله بالای دیگ بخار برای کنترل شیرهای اصلی و اطمینان با نرده محافظ مهیاست", "OSHA 1910"),
                        ChecklistItemDef("br5s8", "تایمر و کنترلر پس‌تخلیه کوره، پلاک ظرفیت بخار (kg/h) و برگه‌های معاینه فنی سالانه دیگ بخار کامل است", "ISIRI 7911")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. دیگ آبگرم، ترموستات‌ها و منبع کوئل‌دار",
                    equipTypeFilter = "hot_water",
                    items = listOf(
                        ChecklistItemDef("br3", "شیر اطمینان دیگ آبگرم و منبع کوئل‌دار دارای پلمب معتبر، بدون شیر قطع زیرین و با لوله تخلیه ایمن است", "ASME IV"),
                        ChecklistItemDef("br3b", "ترموستات کار، ترموستات حدی (High Limit) و دماسنج/فشارسنج‌های دیگ سالم و کالیبره‌اند", "مبحث ۱۴"),
                        ChecklistItemDef("br5b", "منبع انبساط باز/بسته، لوله سرریز، خط تعادل فشار و شیر هواگیری اتوماتیک سالم است", "مبحث ۱۴"),
                        ChecklistItemDef("br5c", "آکوستات ضد یخ‌زدگی، شیر مخلوط سه‌راهه/چهارراهه و پرکن اتوماتیک آب سالم و کالیبره‌اند", "مبحث ۱۴"),
                        ChecklistItemDef("br5d", "پرهیز از تغذیه آب سرد مستقیم به دیگ داغ، سختی‌سنجی آب مدار و سلامت لوله‌های فایر-تیوب کنترل شد", "آیین‌نامه حفاظت فنی"),
                        ChecklistItemDef("br5e", "بدنه پره‌های چدنی یا تیوب‌های دیگ فولادی بدون ترک، زنگ‌زدگی یا نشت آب در درزهای عقب و جلو است", "مبحث ۱۴"),
                        ChecklistItemDef("br5f", "کلید جریان آب (Flow Switch) جهت جلوگیری از روشن‌شدن مشعل در زمان توقف پمپ سیرکولاسیون فعال است", "ASME IV"),
                        ChecklistItemDef("br5g", "جداره عایق دیگ و درب عقبی/جلو کوره عاری از پشم‌شیشه رهاشده، دودزدگی و شکستگی آجر نسوز است", "مبحث ۱۴ و ۱۹"),
                        ChecklistItemDef("br5h", "شیر تخلیه رسوب کف دیگ، خط برگشت بای‌پس ضدتعریق و شیرهای ایزولاسیون ورودی و خروجی سالم‌اند", "مبحث ۱۴"),
                        ChecklistItemDef("br5i", "کنترل دمای آب مصرفی بهداشتی منبع کوئل‌دار (پیشگیری از سوختگی و کنترل رشد باکتری لژیونلا >=60°C) برقرار است", "ASHRAE 188")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. چیلر جذبی، برج خنک‌کن، پمپ‌های کندانسور و هواساز",
                    equipTypeFilter = "chiller",
                    items = listOf(
                        ChecklistItemDef("ch1", "کلید جریان آب (Flow Switch) در مدار اواپراتور و کندانسور چیلر و حفاظت ضد یخ‌زدگی فعال‌اند", "ASHRAE 15"),
                        ChecklistItemDef("ch2", "پمپ خلأ (Purge Unit)، شیرهای اطمینان/راپچر دیسک ژنراتور و سنسور دمای سوخت سالم‌اند", "ASHRAE 15"),
                        ChecklistItemDef("ch3", "فن برج خنک‌کن دارای گارد حفاظتی، کلید قطع تعمیراتی مجزا در کنار برج و نردبان ایمن است", "مبحث ۱۴ — OSHA"),
                        ChecklistItemDef("ch4", "حوضچه برج خنک‌کن تمیز و عاری از جلبک/رسوب بوده و برنامه گندزدایی برای کنترل لژیونلا اجرا می‌شود", "ASHRAE 188"),
                        ChecklistItemDef("ch5", "در چیلر تراکمی، پرشرسوئیچ فشار بالا/پایین مبرد، هیتر کارتل، نشت‌یاب مبرد و تهویه مکانیکی اضطراری فعال‌اند", "ASHRAE 15"),
                        ChecklistItemDef("ch6", "سطح پکینگ‌ها و قطره گیر (Drift Eliminator) برج خنک‌کن سالم، تمیز و بدون پاشش آب به محیط اطراف است", "ASHRAE 188"),
                        ChecklistItemDef("ch7", "لرزه‌گیرهای پایه‌های چیلر، لوله‌های اواپراتور/کندانسور و عایق الاستومری بخاربند بدون تعریق‌اند", "مبحث ۱۴ و ۱۹"),
                        ChecklistItemDef("ch8", "در چیلرهای جذبی شعله‌مستقیم، تمام تجهیزات ایمنی قطار گاز و دودکش مطابق استاندارد دیگ تست شده‌اند", "NFPA 85"),
                        ChecklistItemDef("ch9", "کابل‌کشی موتورهای فن هواساز/برج خنک‌کن، ترموستات ضد یخ (Freezestat) کویل هواساز و دمپر دود/حریق سالم‌اند", "مبحث ۳ و ۱۴"),
                        ChecklistItemDef("ch10", "در اتاق چیلرهای تراکمی دارای مبرد، تجهیزات تنفسی اضطراری، دتکتور نشت و برگه ایمنی مبرد (SDS) موجود است", "ASHRAE 15")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. پمپ‌خانه، کلکتور، منبع انبساط و عایق‌کاری لوله‌ها",
                    equipTypeFilter = "pump_piping",
                    items = listOf(
                        ChecklistItemDef("pp1", "کلیه کوپلینگ‌های پمپ‌های سیرکولاسیون، کندانسور و تغذیه دارای حفاظ مکانیکی محکم و هم‌محوری شفت‌اند", "آیین‌نامه حفاظت فنی"),
                        ChecklistItemDef("pp2", "لرزه‌گیرهای لاستیکی/فلزی ورودی و خروجی پمپ‌ها، ساپورت‌های فنری لوله‌ها و شیرهای یک‌طرفه سالم‌اند", "مبحث ۱۴"),
                        ChecklistItemDef("pp3", "کلکتورهای رفت و برگشت دارای برچسب رنگ‌بندی مسیر (قرمز/آبی/سبز)، گیج فشار، ترمومتر و شیر تخلیه‌اند", "مبحث ۱۴"),
                        ChecklistItemDef("pp4", "تمامی لوله‌های بخار، آب داغ و کلکتورها عایق‌کاری حرارتی و روکش آلومینیومی بدون پشم‌شیشه رهاشده دارند", "مبحث ۱۹"),
                        ChecklistItemDef("pp5", "منابع کوئل‌دار/دوجداره، دی‌اریتور، منبع انبساط بسته (فشار باد پیش‌شارژ تیوب) و شیر فشارشکن سالم‌اند", "مبحث ۱۴"),
                        ChecklistItemDef("pp6", "صافی‌های Y-Strainer تمیز، مکانیکال سیل/پکینگ پمپ‌ها بدون چکه شدید و فنداسیون بتنی پمپ‌ها سالم‌اند", "ASME B73"),
                        ChecklistItemDef("pp7", "بوسترپمپ آبرسانی/آتش‌نشانی دارای کلید فشار، منبع تحت فشار سالم، پمپ رزرو و تست چرخش نوبتی (Lead-Lag) است", "مبحث ۱۴ و ۱۶"),
                        ChecklistItemDef("pp8", "پایش دما و صدای بیرینگ الکتروپمپ‌ها بدون لرزش غیرعادی و نصب گیج مکش و دهش روی پمپ‌ها انجام شده است", "ASME B73"),
                        ChecklistItemDef("pp9", "اتصال زمین بدنه تمام الکتروموتورها و شاسی فلزی پمپ‌ها، و کلید قطع محلی تعمیراتی کنار بوسترپمپ نصب است", "مبحث ۱۳"),
                        ChecklistItemDef("pp10", "مسیر رفت و آمد بین لوله‌ها و کلکتورها فاقد لوله کم‌ارتفاع یا مانع خطرناک بوده و کف‌پله‌های عبور دارای حفاظ‌اند", "آیین‌نامه حفاظت فنی")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. تابلو برق موتورخانه، روشنایی اضطراری و اطفاء حریق",
                    equipTypeFilter = BOILER_ALL,
                    items = listOf(
                        ChecklistItemDef("br2b", "تجهیزات الکتریکی و تابلو برق موتورخانه دارای IP مناسب، کلید محافظ جان (RCD) و ارت بدنه هستند", "مبحث ۱۳ و ۱۴"),
                        ChecklistItemDef("br4", "روشنایی اضطراری و مدار دتکتور گاز مستقل از کلید قطع اضطراری پمپ‌ها/مشعل عمل می‌کنند", "مبحث ۳ و ۱۳"),
                        ChecklistItemDef("br6", "کپسول آتش‌نشانی پودر و CO2 استاندارد در ورودی موتورخانه نصب و دستورالعمل بهره‌برداری نصب است", "مبحث ۳ — NFPA 10"),
                        ChecklistItemDef("br7", "فشار و دمای کاری تجهیزات در تابلوی کنترل مرکزی / BMS با لیبل شفاف مشخص و کالیبراسیون آنالایزر ISO/IEC 17025 معتبر است", "مبحث ۱۴ — ISO/IEC 17025")
                    )
                )
            )
        ),

        // ==================== 7. INDUSTRIAL ELECTRICAL ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "electrical",
            name = "ایمنی برق صنعتی و تابلوها",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی ایمنی تابلوهای برق و ترموگرافی",
            subItems = listOf(
                ServiceSubItem("بازرسی تابلوهای قدرت، ترموگرافی و تست حفاظت الکتریکی", 21_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("substationName", "نام پست / تابلو اصلی تحت بازرسی", "text"),
                SpecFieldDef("panelVoltage", "سطح ولتاژ کاری", "combo", listOf("400V / 230V (فشار ضعیف)", "6.6kV", "11kV", "20kV (فشار متوسط)", "33kV", "DC Solar (تا 1500V)")),
                SpecFieldDef("ratedCurrent", "جریان نامی کلید اصلی / شینه (A)", "combo", listOf("100A", "250A", "400A", "630A", "1000A", "1600A", "2500A", "3200A")),
                SpecFieldDef("ipRating", "درجه حفاظت تابلو (IP / IK)", "combo", listOf("IP31", "IP41", "IP54", "IP65", "IP66", "Ex d / Ex e")),
                SpecFieldDef("earthingScheme", "سیستم زمین و حفاظت شوک", "sel", listOf("TN-S", "TN-C-S", "TT", "IT")),
                SpecFieldDef("panelForm", "نوع فرم‌بندی داخلی / نوع تابلو", "combo", listOf("Form 1", "Form 2b", "Form 3b", "Form 4b", "سلول MV (AIS/GIS)", "تابلو MCC کشویی / VFD")),
                SpecFieldDef("exClass", "منطقه خطرناک ضدانفجار (Ex Zone)", "combo", listOf("ناحیه غیرخطرناک", "Zone 0 / 20", "Zone 1 / 21", "Zone 2 / 22")),
                SpecFieldDef("arcFlashPpe", "سطح انرژی حادثه قوس / رده PPE", "combo", listOf("Cat 1 (≥4 cal/cm²)", "Cat 2 (≥8 cal/cm²)", "Cat 3 (≥25 cal/cm²)", "Cat 4 (≥40 cal/cm²)", "نیاز به مطالعه قوس")),
                SpecFieldDef("backupPower", "منبع تغذیه اضطراری / پشتیبان", "combo", listOf("ندارد", "دیزل‌ژنراتور + ATS", "UPS + باتری", "دیزل‌ژنراتور + UPS", "نیروگاه خورشیدی / اینورتر")),
                SpecFieldDef("thermographyCamera", "تجهیز ترموگرافی و کالیبراسیون", "combo", listOf("دوربین حرارتی کالیبره IR", "تست عایقی و RCD مولتی‌فانکشن", "هر دو (ترموگرافی + تست حفاظت)")),
                SpecFieldDef("ambientLoad", "درصد بارگذاری و دمای محیط اتاق برق", "text"),
                SpecFieldDef("location", "محل دقیق استقرار پست / تابلو", "text")
            ),
            tests = listOf(
                TestTemplateDef("حداکثر دمای نقاط اتصال شین‌ها و کلیدها در ترموگرافی", "°C", "<=", "70", ELEC_ALL),
                TestTemplateDef("حداکثر دمای کابل‌های قدرت و سرکابل‌ها در ترموگرافی", "°C", "<=", "65", "lv,mv,gen,solar,mcc_vfd"),
                TestTemplateDef("اختلاف دمای بین فازها در نقاط مشابه (ΔT)", "°C", "<=", "15", "lv,mv,gen,ex_elec,mcc_vfd"),
                TestTemplateDef("عدم تعادل ولتاژ بین سه فاز", "%", "<=", "2", "lv,gen,mcc_vfd"),
                TestTemplateDef("عدم تعادل جریان بین سه فاز در بار کاری", "%", "<=", "10", "lv,gen,mcc_vfd"),
                TestTemplateDef("اعوجاج هارمونیک کل ولتاژ (THD-V)", "%", "<=", "5", "lv,mv,solar,mcc_vfd"),
                TestTemplateDef("ضریب توان (Power Factor) در خروجی تابلوی خازنی", "", ">=", "0.9", "lv"),
                TestTemplateDef("مقاومت عایقی شین‌باس و فیدرها (1000V DC)", "MΩ", ">=", "10", "lv,gen,ex_elec,mcc_vfd"),
                TestTemplateDef("مقاومت عایقی استرینگ‌های DC خورشیدی (1000V DC)", "MΩ", ">=", "10", "solar"),
                TestTemplateDef("ولتاژ مدار باز (Voc) استرینگ‌های DC در محدوده ایمن طراحی", "V", "<=", "1000", "solar"),
                TestTemplateDef("عدم نشتی جریان به زمین در مدار DC اینورتر (Riso)", "MΩ", ">=", "1", "solar"),
                TestTemplateDef("جریان خطای اتصال زمین در آرایه DC خورشیدی (GFDI)", "A", "<=", "1", "solar"),
                TestTemplateDef("دمای ترموگرافی جانکشن‌باکس پنل‌ها، کانکتورهای MC4 و بدنه اینورتر", "°C", "<=", "75", "solar"),
                TestTemplateDef("مقاومت عایقی سیم‌پیچ و سلول فشار متوسط (2500V DC)", "MΩ", ">=", "100", "mv"),
                TestTemplateDef("ولتاژ شکست عایقی روغن ترانسفورماتور (BDV Test)", "kV", ">=", "40", "mv"),
                TestTemplateDef("فشار گاز SF6 در سلول‌های GIS / RMU فشار متوسط", "bar", ">=", "1.2", "mv"),
                TestTemplateDef("زمان قطع کلید حفاظت نشتی جریان (RCD 30mA)", "ms", "<=", "40", "lv,gen,ex_elec,solar,mcc_vfd"),
                TestTemplateDef("امپدانس حلقه خطا (Zs) در دورترین فیدر و پریز صنعتی", "Ω", "<=", "1.15", "lv,ex_elec,mcc_vfd"),
                TestTemplateDef("مقاومت ارت بدنه تابلو، سینی و درب لولادار", "Ω", "<=", "0.1", ELEC_ALL),
                TestTemplateDef("مقاومت اتصال ارت نول ترانسفورماتور و بدنه پست MV", "Ω", "<=", "2", "mv"),
                TestTemplateDef("تست عملکرد رله اضافه‌جریان و ارت‌فالت (50/51/50N) سلول MV", "", "manual", "تریپ صحیح با تزریق ثانویه", "mv"),
                TestTemplateDef("زمان سوئیچ چنج‌اور اتوماتیک ژنراتور / ATS / UPS", "s", "<=", "10", "gen"),
                TestTemplateDef("ولتاژ و دانسیته الکترولیت / تست بار باتری استارت دیزل و UPS", "V", ">=", "12.4", "gen"),
                TestTemplateDef("تست اینترلاک مکانیکی/برقی جلوگیری از پارالل ناخواسته شبکه و ژنراتور", "", "manual", "قفل قطعی هم‌زمان", "gen"),
                TestTemplateDef("تست عملکرد شاسی توقف اضطراری بیرون اتاق دیزل‌ژنراتور", "", "manual", "خاموشی فوری ژنراتور", "gen"),
                TestTemplateDef("تست عملکرد رله حفاظت ضدجزیره‌ای (Anti-Islanding) اینورتر", "s", "<=", "2", "solar"),
                TestTemplateDef("تداوم ارت تجهیزات ضدانفجار و گشتاور بست گلند Ex", "Ω", "<=", "0.5", "ex_elec"),
                TestTemplateDef("مقاومت عایقی کابل و موتور تجهیزات محیط‌های خطرناک Ex (500/1000V)", "MΩ", ">=", "10", "ex_elec"),
                TestTemplateDef("بازرسی فاصله گپ شعله‌گیر (Flameproof Gap) محفظه Ex d با فیلرگیج", "mm", "<=", "0.15", "ex_elec"),
                TestTemplateDef("آزمون عملکرد کلید قفل‌دار LOTO و تایید قطع بی‌برق (Zero Energy Test)", "", "manual", "عدم ولتاژ در تست دو مرحله‌ای", "ex_elec"),
                TestTemplateDef("تست سنسور گاز و قطع خودکار تغذیه غیر Ex هنگام هشدار محیطی", "", "manual", "قطع سریع منبع غیر ایمن", "ex_elec"),
                TestTemplateDef("تست تریپ رله اضافه‌بار حرارتی، کنترل فاز و توقف اضطراری کشوهای MCC", "", "manual", "قطع فوری فرمان موتور", "mcc_vfd"),
                TestTemplateDef("دمای هیت‌سینک درایو VFD و سلامت فن‌های خنک‌کننده", "°C", "<=", "60", "mcc_vfd"),
                TestTemplateDef("روشنایی اضطراری اتاق برق، پست و تابلوهای کنترل", "lux", ">=", "50", ELEC_ALL)
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات، تابلوهای هشدار و حریم کار اتاق برق",
                    equipTypeFilter = ELEC_ALL,
                    items = listOf(
                        ChecklistItemDef("elc1", "کف‌پوش عایق لاستیکی استاندارد (IEC 61111) جلوی تابلو، نقشه تک‌خطی و لیبل قوس الکتریکی نصب است", "NFPA 70E — مبحث ۱۳"),
                        ChecklistItemDef("elc1b", "لیبل‌گذاری کامل کلیدها، فیدرها، تابلوی هشدار ولتاژ بالا و علائم کمک‌های اولیه برق‌گرفتگی موجود است", "OSHA 1910.303"),
                        ChecklistItemDef("el3", "حداقل فاصله کارکرد ایمن (۱۰۰ تا ۱۵۰cm) جلوی تابلوها آزاد بوده و مسیر خروج دوم و نور اضطراری برقرار است", "مبحث ۱۳ — NFPA 70E"),
                        ChecklistItemDef("el3b", "دمای اتاق برق، تهویه مناسب و عدم وجود نشتی رطوبت/لوله آب بالای تابلوها کنترل شد", "مبحث ۱۳"),
                        ChecklistItemDef("el3c", "اتاق برق و پست‌ها عاری از انبارش اقلام متفرقه و کارتن بوده و درب دارای قفل و بازشو به سمت بیرون است", "مبحث ۳ و ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. ساختار داخلی تابلوهای فشار ضعیف (LV) و بانک خازنی",
                    equipTypeFilter = "lv",
                    items = listOf(
                        ChecklistItemDef("elc2", "سپر پلکسی حفاظت شین‌های برق‌دار (IP2X)، ترمینال‌پوش و ارت درب لولادار تابلو کامل است", "IEC 61439"),
                        ChecklistItemDef("elc2b", "کابل‌ها دارای وایرشو و سرسیم پرس‌شده، رنگ‌بندی استاندارد و گلند ورودی آب‌بند در کف/سقف تابلو هستند", "IEC 61439 — مبحث ۱۳"),
                        ChecklistItemDef("elc2c", "کنتاکتورها، فیوزها و خازن‌های بانک خازنی فاقد آثار داغ‌شدگی، تغییر رنگ، دودزدگی یا بادکردگی هستند", "NFPA 70B"),
                        ChecklistItemDef("elc2d", "درب کابینت تابلو دارای قفل و درزگیر کامل بوده و روزنه باز جهت ورود گردوغبار یا جوندگان وجود ندارد", "IEC 60529 (IP)"),
                        ChecklistItemDef("elc2e", "رله حفاظت نشتی زمین (ELR/RCD)، برق‌گیر (SPD) و تست تریپ کلید هوایی ACB/MCCB سالم و کالیبره‌اند", "IEC 61439"),
                        ChecklistItemDef("elc2f", "بست شینه‌ها، ساپورت کابل‌ها در برابر تنش اتصال کوتاه و تفکیک کامل مدار قدرت و فرمان رعایت شده است", "IEC 61439"),
                        ChecklistItemDef("elc2g", "بانک خازنی دارای رگولاتور سالم، مقاومت تخلیه سریع روی سلول‌ها، فیوز/کنتاکتور خازنی و تهویه مناسب است", "IEC 61921"),
                        ChecklistItemDef("elc2h", "رنگ‌بندی فازها (L1/L2/L3)، شین نول (آبی) و شین ارت (زرد-سبز) روی مقره‌های مجزا و بدون اتصال مشترک اجرا شده است", "مبحث ۱۳"),
                        ChecklistItemDef("elc2i", "توری‌های فیلتر فن تابلو تمیز و ترموستات کنترل دما/هیتر ضدتعریق داخل تابلو به درستی عمل می‌کنند", "IEC 61439"),
                        ChecklistItemDef("elc2j", "سنسورها و نمایشگرهای آمپرمتر/ولتمتر روی درب تابلو دقیق بوده و دسترسی سریع به کلید اصلی (Main Breaker) آزاد است", "OSHA 1910.303")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. پست فشار متوسط (MV) و ترانسفورماتور قدرت",
                    equipTypeFilter = "mv",
                    items = listOf(
                        ChecklistItemDef("elc4", "تجهیزات ایمنی ولتاژ بالا (دستکش عایق معتبر، چکمه، عصای نجات، ارت موقت و فازمتر MV کالیبره) موجود است", "OSHA 1910.269"),
                        ChecklistItemDef("elc5", "اینترلاک مکانیکی/کلیدی سلول‌های MV (سکسیونر، دژنکتور و ارت‌سوئیچ) برای جلوگیری از خطای مانور سالم است", "IEC 62271"),
                        ChecklistItemDef("elc5b", "سطح روغن ترانسفورماتور، رنگ رطوبت‌گیر سیلیکاژل، رله بوخهلتس و ترمومتر/بوشینگ‌ها در وضعیت سالم‌اند", "IEC 60076"),
                        ChecklistItemDef("elc5c", "گارد محافظ اطراف ترانس، حوضچه جمع‌آوری روغن و کپسول CO2 / سیستم اطفاء اتوماتیک در پست موجود است", "مبحث ۱۳ — NFPA 850"),
                        ChecklistItemDef("elc5d", "فشار گاز SF6 سلول‌های GIS/RMU، نشانگر خازنی ولتاژ و هیتر ضدتعریق داخل سلول‌ها در محدوده نرمال‌اند", "IEC 62271-200"),
                        ChecklistItemDef("elc5e", "آرسترهای سرخط، زمین حفاظتی حصار پست و تابلو دستورالعمل مانور و قطع و وصل نصب شده‌اند", "IEEE C2"),
                        ChecklistItemDef("elc5f", "در ترانسفورماتور خشک (Dry Type)، تمیزی سیم‌پیچ‌ها، فن خنک‌کننده و سنسور دمای PT100 (آلارم و تریپ) بررسی شد", "IEC 60076-11"),
                        ChecklistItemDef("elc5g", "رله‌های حفاظتی میکروپروسسوری، باتری شارژر DC تغذیه مدار تریپ و پریز تست تزریق ثانویه سالم‌اند", "IEC 60255"),
                        ChecklistItemDef("elc5h", "ترانشه‌های کابل‌کشی داخل پست دارای درپوش کامل فلزی/بتنی و درزگیر ضدحریق در محل ورود کابل‌ها (Fire Stop) هستند", "NFPA 850"),
                        ChecklistItemDef("elc5i", "تابلوهای قفل‌گذاری مانور، چارت شماره‌گذاری فیدرها و شماره اضطراری دیسپاچینگ در پست MV نصب‌اند", "OSHA 1910.269")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. دیزل‌ژنراتور، تابلو چنج‌اور (ATS) و اتاق باتری UPS",
                    equipTypeFilter = "gen",
                    items = listOf(
                        ChecklistItemDef("elc6", "قطعات دوار، تسمه‌ها و لوله اگزوز داغ دیزل‌ژنراتور دارای حفاظ و عایق حرارتی ایمن‌اند", "NFPA 110"),
                        ChecklistItemDef("elc7", "مخزن سوخت روزانه دیزل دارای سینی نشت‌گیر (Spill Tray)، شیر قطع اضطراری و شیلنگ بدون نشتی است", "NFPA 37"),
                        ChecklistItemDef("elc8", "تهویه اتاق باتری UPS برای تخلیه هیدروژن فعال و سرقطب‌ها تمیز و بدون سولفاتگی هستند", "IEEE 484"),
                        ChecklistItemDef("elc9", "شاسی توقف اضطراری ژنراتور در بیرون اتاق و اینترلاک مکانیکی/الکتریکی تابلو ATS بررسی شد", "NFPA 110"),
                        ChecklistItemDef("elc9b", "دوشواش/چشم‌شوی اضطراری در اتاق باتری اسیدی، پیش‌گرم‌کن آب/روغن ژنراتور و تست استارت اتوماتیک سالم‌اند", "NFPA 110 — OSHA"),
                        ChecklistItemDef("elc9c", "دمپر ورودی و خروجی هوای رادیاتور دیزل، سنسور دمای آب/فشار روغن پایین و آلارم خطا در کنترلر تست شدند", "NFPA 110"),
                        ChecklistItemDef("elc9d", "کابین سایلنت / اگزوز دیزل عاری از نشت دود به داخل اتاق بوده و ارت نول ژنراتور و شاسی موتور کامل است", "NFPA 110 — مبحث ۱۳"),
                        ChecklistItemDef("elc9e", "تجهیزات UPS دارای بای‌پس دستی ایمن، فاصله کافی خنک‌کاری پشت رک و تست انتقال بدون وقفه بار (Zero Break) هستند", "IEC 62040"),
                        ChecklistItemDef("elc9f", "رک باتری‌های UPS دارای دی‌سی بریکر اختصاصی، فیوز محافظ، فاصله عایقی و عاری از تورم بدنه باتری‌هاست", "IEEE 484"),
                        ChecklistItemDef("elc9g", "دفترچه ثبت تست هفتگی ژنراتور (زیر بار/بی‌بار)، کپسول اطفای CO2 و گوشی حفاظتی صدا در اتاق دیزل موجود است", "NFPA 110")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. تأسیسات برقی ضدانفجار (Ex) و سیستم قفل‌گذاری (LOTO)",
                    equipTypeFilter = "ex_elec",
                    items = listOf(
                        ChecklistItemDef("ex1", "تجهیزات برقی نصب‌شده در Zone 0/1/2 دارای گواهی معتبر ATEX/IECEx و گپ شعله‌گیر تمیز هستند", "IEC 60079-17"),
                        ChecklistItemDef("ex2", "تمام گلندها از نوع Ex d/Ex e دارای واشر آب‌بندی، پلاگ کورکن فلزی در سوراخ‌های بدون استفاده و بدون شکستگی‌اند", "IEC 60079-14"),
                        ChecklistItemDef("ex3", "پلاک مشخصات کلاس دما (T1-T6) و گروه گاز متناسب با مواد محیط بررسی شده و تغییر غیرمجاز وجود ندارد", "IEC 60079-17"),
                        ChecklistItemDef("ex4", "پیچ‌های درب محفظه‌های ضدجرقه (Flameproof) کامل، گریس‌کاری استاندارد و بدون آسیب رزوه هستند", "IEC 60079-17"),
                        ChecklistItemDef("elc10", "سیستم قفل و برچسب‌گذاری (LOTO) شامل قفل اختصاصی، هسپ و تگ هشدار برای تعمیرات ایمن اجرا می‌شود", "OSHA 1910.147"),
                        ChecklistItemDef("ex5", "حفاظ شیشه‌ای چراغ‌های روشنایی Ex و دکمه‌های فرمان/آژیر ضدجرقه بدون ترک، کدورت شدید یا نشت رطوبت‌اند", "IEC 60079-17"),
                        ChecklistItemDef("ex6", "مدارهای ذاتاً ایمن (Intrinsic Safety - Ex i) دارای کابل‌های آبی متمایز، بریر زنر/گالوانیک ایزوله و جداسازی از کابل قدرتند", "IEC 60079-11"),
                        ChecklistItemDef("ex7", "در تابلوهای فشار مثبت (Ex px/pz)، فشارسنج پرج هوا/گاز خنثی، زمان پیش‌تخلیه و اینترلاک قطع برق در افت فشار فعال‌اند", "IEC 60079-2"),
                        ChecklistItemDef("ex8", "پریزها و دوشاخه‌های صنعتی در منطقه خطرناک دارای اینترلاک مکانیکی ضدجرقه (عدم قطع زیر بار) هستند", "IEC 60079-14"),
                        ChecklistItemDef("ex9", "موتورهای برقی Ex دارای ترموستات سیم‌پیچ، یاتاقان‌های بدون داغ‌شدن غیرعادی و ارت مجزای بدنه هستند", "IEC 60079-17")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. نیروگاه خورشیدی، استرینگ‌های DC و اینورتر",
                    equipTypeFilter = "solar",
                    items = listOf(
                        ChecklistItemDef("sl1", "کابل‌های DC دارای روکش مقاوم در برابر اشعه UV با عایق دوتایی، فیوز سررشته و کانکتور MC4 استانداردند", "IEC 62446-1"),
                        ChecklistItemDef("sl2", "تابلو DC Combiner دارای کلید قطع زیر بار (DC Isolator)، برق‌گیر SPD تایپ II و برچسب ولتاژ دوگانه AC/DC است", "IEC 62548"),
                        ChecklistItemDef("sl3", "فریم آلومینیومی تمام پنل‌ها، سازه فلزی و اینورتر با واشر دنده‌ای ضدخوردگی به شبکه ارت هم‌بندی متصل‌اند", "IEC 62446-1"),
                        ChecklistItemDef("sl4", "دوربین ترموگرافی نقاط داغ (Hot-spot) پنل‌ها و تهویه فضای اینورتر بدون انسداد کنترل شد", "IEC TS 62446-3"),
                        ChecklistItemDef("sl5", "کلید قطع اضطراری آتشنشانی (Rapid Shutdown / DC Fireman Switch) و تابلوهای هشدار ولتاژ DC در بام نصب‌اند", "NEC 690.12 — IEC 62548"),
                        ChecklistItemDef("sl6", "کابل‌های DC در مسیر استراکچر با بست‌های مقاوم UV و بدون سایش به لبه‌های تیز فلزی مهار شده‌اند", "IEC 62548"),
                        ChecklistItemDef("sl7", "تمام کانکتورهای MC4 جفت‌شده هم‌برند/هم‌مدل بوده و هیچ اتصال آویزان روی سقف یا در مسیر جریان آب وجود ندارد", "IEC 62446-1"),
                        ChecklistItemDef("sl8", "حفاظت ضدجزیره‌ای اینورتر و رله کنترل ولتاژ/فرکانس سمت AC با شبکه توزیع منطبق و فعال است", "IEEE 1547 / IEC 62109"),
                        ChecklistItemDef("sl9", "در سیستم‌های هیبریدی/باتری‌دار، BMS باتری لیتیوم، فیوز DC پرقدرت، تهویه و دتکتور دود اتاق تجهیزات سالم‌اند", "NFPA 855"),
                        ChecklistItemDef("sl10", "دسترسی ایمن بام، راهروهای نگهداری بدون خطر سقوط روی پنل‌ها و تابلوهای دو منبع تغذیه (PV + شبکه) نصب‌اند", "IEC 62446-1")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. تابلوهای کنترل موتور (MCC) و درایو سرعت متغیر (VFD)",
                    equipTypeFilter = "mcc_vfd",
                    items = listOf(
                        ChecklistItemDef("mc1", "کشوهای کشویی/ثابت MCC دارای اینترلاک مکانیکی درب بوده و بدون قطع کلید اصلی باز نمی‌شوند", "IEC 61439-2"),
                        ChecklistItemDef("mc2", "شیلد کابل‌های موتور خروجی درایو VFD در دو سمت با بست ارت ۳۶۰ درجه به زمین حفاظتی متصل شده است", "IEC 61800-5-1"),
                        ChecklistItemDef("mc3", "فن‌های خنک‌کننده، فیلترهای هوا و هیت‌سینک درایوهای VFD و سافت‌استارترها تمیز و بدون هشدار دمای بالا هستند", "IEC 61800"),
                        ChecklistItemDef("mc4", "تخلیه خازن‌های DC Bus پیش از سرویس (تابلو هشدار زمان انتظار تخلیه) و عملکرد شاسی‌های لوکال/ریموت تست شدند", "NFPA 70E"),
                        ChecklistItemDef("mc5", "حفاظت‌های بی‌متال/رله الکترونیکی موتور، کنترل فاز، حفاظت تک‌فازشدن و سیستم LOTO کشوها بررسی شد", "OSHA 1910.147"),
                        ChecklistItemDef("mc6", "دکمه توقف اضطراری کنار موتورهای صنعتی (Local E-Stop) و تداوم ارت بدنه الکتروموتورها تایید گردید", "IEC 60204-1"),
                        ChecklistItemDef("mc7", "چوک‌های خط AC/DC، مقاومت‌های ترمز (Braking Resistors) و حفاظ حرارتی آن‌ها با جریان درایو متناسب و سالم‌اند", "IEC 61800-5-1"),
                        ChecklistItemDef("mc8", "کانال‌های شینه افقی/عمودی پشت کشوها و عایق‌کاری ریل کشوهای MCC بدون آثار جرقه، گردوغبار رسانا یا آسیب مکانیکی‌اند", "IEC 61439-2"),
                        ChecklistItemDef("mc9", "سیستم مدار ایمنی توقف گشتاور (STO - Safe Torque Off) در درایوها و رله ایمنی ماشین بدون پل‌شدن عمل می‌کند", "IEC 61800-5-2"),
                        ChecklistItemDef("mc10", "در تابلوهای با توان بالا، فیلترهای هارمونیک پسیو/اکتیو و کنتاکتورهای بای‌پس سافت‌استارتر بدون داغ‌شدن غیرعادی‌اند", "IEEE 519")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. ابزار عایق، کابل‌کشی محوطه و تجهیزات ایمنی فردی (Arc Flash)",
                    equipTypeFilter = ELEC_ALL,
                    items = listOf(
                        ChecklistItemDef("elc11", "کابل‌کشی موقت غیرایمن، سیم‌های لخت، دوشاخه‌های شکسته و انشعابات غیراصولی در محوطه وجود ندارد", "OSHA 1926.405"),
                        ChecklistItemDef("elc12", "پرسنل برق دارای مدرک صلاحیت، ابزار عایق ۱۰۰۰V و تجهیزات حفاظت فردی ضدقوس (Arc Flash PPE) هستند", "NFPA 70E"),
                        ChecklistItemDef("elc13", "کپسول اطفاء حریق غیرهادی (CO2) در دسترس بوده و آموزش احیای قلبی-ریوی (CPR) پرسنل ثبت شده است", "OSHA 1910.269"),
                        ChecklistItemDef("elc14", "سوابق بازرسی دوره‌ای، نقشه‌های اصلاح‌شده (As-Built) و چک‌لیست تست RCD ماهانه در اتاق کنترل بایگانی شده است", "NFPA 70B"),
                        ChecklistItemDef("elc15", "مدارهای روشنایی اضطراری راه‌های خروج و اتاق برق پس از قطع برق اصلی حداقل ۹۰ دقیقه فعال باقی می‌مانند", "مبحث ۳ و ۱۳")
                    )
                )
            )
        ),

        // ==================== 8. WORK AT HEIGHT ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "workatheight",
            name = "کار در ارتفاع، داربست و لایف‌لاین",
            category = CostCenter.INSPECTION.name,
            reportTitle = "گزارش بازرسی ایمنی کار در ارتفاع، داربست و سیستم‌های توقف سقوط",
            subItems = listOf(
                ServiceSubItem("بازرسی فنی داربست (Scafftag)، لایف‌لاین و تجهیزات سقوط", 20_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("workType", "نوع عملیات و سیستم کار در ارتفاع", "combo", listOf("داربست فلزی ثابت/متحرک", "لایف‌لاین افقی/عمودی", "کلایمر و سبد معلق", "راپل صنعتی (Rope Access)", "نردبان و بازشوهای ارتفاع", "بالابر نفربر متحرک (MEWP)")),
                SpecFieldDef("maxHeightM", "حداکثر ارتفاع کار (متر)", "text"),
                SpecFieldDef("anchorType", "نوع نقطه اتصال (Anchor Point)", "combo", listOf("لایف‌لاین افقی دائمی (EN 795-C)", "تیرآهن سازه / Beam Clamp", "انکر بولت شیمیایی/مکانیکی", "داربست مستقل لوله و بست", "کارگاه دوطنابی راپل")),
                SpecFieldDef("loadClass", "کلاس بارگذاری داربست / ظرفیت سکو", "combo", listOf("کلاس ۱ (۷۵ kg/m²)", "کلاس ۲ سبک (۱۵۰ kg/m²)", "کلاس ۳ متوسط (۲۰۰ kg/m²)", "کلاس ۴ سنگین (۳۰۰ kg/m²)", "سبد نفر (۲۰۰-۳۲۰ kg)")),
                SpecFieldDef("scaffoldFoundation", "نوع بستر و تکیه‌گاه زیر داربست/بالابر", "combo", listOf("بتن مسلح / کف صنعتی", "خاک کوبیده‌شده + الوار Sole Board", "سقف / دال سازه با جک زیرین", "نما / پاراپت بام")),
                SpecFieldDef("fallProtection", "تجهیزات توقف سقوط و مهار نفرات", "combo", listOf("هارنس تمام‌تنه + لنیارد دوگانه جاذب شوک", "هارنس + قفل‌کن جمع‌شونده (SRL)", "کیت دوطنابی راپل + ASAP", "حفاظ جمعی (نرده استاندارد ۱۱۰cm)")),
                SpecFieldDef("harnessTagStatus", "وضعیت گواهی و بازرسی ۶ماهه تجهیزات PPE", "sel", listOf("معتبر و دارای تگ ردیابی", "ناقص / بدون تاریخ بازرسی معتبر", "نیاز به تعویض / خارج از رده")),
                SpecFieldDef("scafftagStatus", "وضعیت برچسب ایمنی داربست / تجهیز (Scafftag)", "sel", listOf("سبز — آماده بهره‌برداری", "زرد — محدودیت و الزام هارنس", "قرمز — ممنوعیت کار / غیرایمن", "فاقد برچسب")),
                SpecFieldDef("clearanceHeight", "فضای آزاد سقوط (Fall Clearance) تا سطح زیرین (m)", "text"),
                SpecFieldDef("windSpeedLimit", "سرعت باد محیط و شرایط جوی هنگام بازرسی", "combo", listOf("آرام (< ۲۰ km/h)", "ملایم (۲۰ تا ۳۵ km/h)", "شدید (> ۴۰ km/h — توقف کار)", "بارانی / لغزنده")),
                SpecFieldDef("rescuePlan", "طرح نجات اضطراری و مجوز کار (PTW)", "sel", listOf("کیت نجات + تیم آموزش‌دیده آماده + PTW", "ناقص / بدون تمرین نجات", "ندارد")),
                SpecFieldDef("workLocation", "محل دقیق استقرار / سوله / نمای کار", "text")
            ),
            tests = listOf(
                TestTemplateDef("بار کششی نقطه اتصال (Anchor Point EN 795)", "kN", ">=", "22", "lifeline,rope,cradle"),
                TestTemplateDef("پیش‌تنیدگی (Pre-tension) سیم‌بکسل لایف‌لاین افقی", "kN", ">=", "0.8", "lifeline"),
                TestTemplateDef("حداکثر افتادگی سیم‌بکسل لایف‌لاین زیر بار آزمون", "cm", "<=", "30", "lifeline"),
                TestTemplateDef("حداکثر فاصله سقوط آزاد محاسبه‌شده (Free Fall)", "m", "<=", "1.8", "lifeline,rope,mewp"),
                TestTemplateDef("عمق فضای آزاد سقوط (Fall Clearance) تا سطح زیرین", "m", ">=", "4", "lifeline,rope,scaffold,cradle,mewp"),
                TestTemplateDef("ظرفیت کششی انکر و بست‌های استاندارد لایف‌لاین بدون تغییر شکل", "", "manual", "عدم تغییر شکل دائمی در تست کشش", "lifeline"),
                TestTemplateDef("تست عملکرد قفل‌کن خودکار سقوط (Fall Arrester / SRL)", "", "manual", "قفل فوری بدون لغزش", "lifeline,rope,scaffold,ladder"),
                TestTemplateDef("تست کشش دستی مکانیسم قفل کارابین دوضامنه و جاذب شوک هارنس", "", "manual", "بسته شدن خودکار و سلامت نشانگر", "lifeline,rope,cradle,mewp"),
                TestTemplateDef("تست ترمز خودکار طناب فرود (Descender / ASAP) در بار کاری", "", "manual", "توقف ایمن با رها کردن دسته", "rope"),
                TestTemplateDef("قطر و کشش طناب نیمه‌استاتیک استاندارد راپل (EN 1891 Type A)", "mm", ">=", "10.5", "rope"),
                TestTemplateDef("آزمون گره‌ها، دو کارگاه مستقل و تعویض مسیر (Pass Obstruction)", "", "manual", "انتقال ایمن و بدون افت تنش", "rope"),
                TestTemplateDef("بررسی گواهی معاینه و سلامت برچسب سالانه کیت طناب و یراق‌آلات", "", "manual", "تاریخ معتبر و بدون خرابی", "rope,lifeline"),
                TestTemplateDef("ضخامت دیواره لوله استاندارد داربست فلزی", "mm", ">=", "3.2", "scaffold"),
                TestTemplateDef("قطر بیرونی استاندارد لوله داربست (اسکفولد)", "mm", ">=", "48.3", "scaffold"),
                TestTemplateDef("شاغولی پایه‌های داربست (انحراف مجاز در کل ارتفاع)", "mm", "<=", "25", "scaffold"),
                TestTemplateDef("گشتاور سفتی بست‌های داربست (Torque Wrench Check)", "N·m", ">=", "50", "scaffold"),
                TestTemplateDef("حداکثر فاصله مهارهای اتصال به سازه (Tie-in) داربست", "m", "<=", "4", "scaffold"),
                TestTemplateDef("فاصله لبه سکوی کار داربست تا دیواره کار", "cm", "<=", "20", "scaffold"),
                TestTemplateDef("ارتفاع نرده محافظ بالایی سکوی کار داربست / MEWP", "cm", ">=", "100", "scaffold,ladder,mewp,cradle"),
                TestTemplateDef("ارتفاع قرنیز پاخور (Toe Board) سکوی داربست / سبد", "cm", ">=", "15", "scaffold,cradle,mewp"),
                TestTemplateDef("فاصله حریم ایمن داربست و بالابر از خطوط برق فشار ضعیف/متوسط", "m", ">=", "3", "scaffold,ladder,mewp,cradle"),
                TestTemplateDef("زاویه استقرار نردبان پرتابل (نسبت ۴ به ۱)", "deg", ">=", "70", "ladder"),
                TestTemplateDef("میزان هم‌پوشانی پله‌های نردبان تلسکوپی / ارتفاع تداوم بالای سکو", "cm", ">=", "100", "ladder"),
                TestTemplateDef("فاصله یکنواخت بین پله‌های نردبان و تست عدم لغزش پایه‌ها", "cm", "<=", "30", "ladder"),
                TestTemplateDef("آزمون تحمل بار استاتیک نردبان پرتابل / ایستاده (حداقل ۱.۵ برابر)", "", "manual", "بدون خمش، ترک یا لقی پله", "ladder"),
                TestTemplateDef("آزمون اتصال و سلامت سبد محافظ نردبان ثابت (یا لایف‌لاین عمودی)", "", "manual", "یکپارچه و قفل‌کن فعال", "ladder"),
                TestTemplateDef("تست عایق بودن نردبان فایبرگلاس جهت کار در مجاورت تابلو و تجهیزات برق", "", "manual", "عدم رسانایی و سلامت روکش", "ladder"),
                TestTemplateDef("تست ترمز اضطراری ثانویه (Overspeed Lock) و بالابر کلایمر", "", "manual", "قفل فوری با انحراف مجاز", "cradle"),
                TestTemplateDef("عملکرد کلید حد بالایی و شاسی‌های توقف اضطراری سبد کلایمر", "", "manual", "توقف آنی در ارتفاع مجاز", "cradle"),
                TestTemplateDef("آزمون پایین‌آورنده دستی و رهاسازی ایمن کلایمر هنگام قطع برق", "", "manual", "نزول کنترل‌شده بدون شوک", "cradle"),
                TestTemplateDef("قطر و سلامت سیم‌بکسل‌های اصلی و ایمنی کلایمر (بدون مفتول بریده)", "mm", ">=", "8", "cradle"),
                TestTemplateDef("کنترل زاویه تراز بودن سبد کلایمر (تراز بودن دو سر سبد در حرکت)", "deg", "<=", "3", "cradle"),
                TestTemplateDef("تست عملکرد میکروسوئیچ و قفل وزنه تعادل تیرآهن بام کلایمر", "", "manual", "وزنه‌های قفل‌شده طبق محاسبه", "cradle"),
                TestTemplateDef("عملکرد سنسور شیب (Tilt Alarm) و پایین‌آورنده اضطراری دستی MEWP", "", "manual", "آژیر در شیب مجاز و نزول ایمن", "mewp"),
                TestTemplateDef("تست حسگر اضافه بار سبد (Load Sensing) و Pothole Protection", "", "manual", "قفل حرکت بالا/جلو در اضافه‌بار", "mewp"),
                TestTemplateDef("تست عملکرد کنترل زمینی (Ground Override) و کلید پایی MEWP", "", "manual", "برتری فرمان زمینی در اضطرار", "mewp"),
                TestTemplateDef("آزمون سرعت خزش حرکت در ارتفاع بالا و فشار تایر/جک تثبیت‌کننده MEWP", "", "manual", "کاهش خودکار سرعت در بازشدن بوم", "mewp"),
                TestTemplateDef("سرعت باد مجاز در زمان انجام کار در ارتفاع", "km/h", "<=", "40", WAH_ALL),
                TestTemplateDef("بازبینی مستندات معاینه پزشکی ارتفاع‌نوردی، PTW و کیت نجات", "", "manual", "تأیید و تکمیل پیش از شروع کار", WAH_ALL)
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. بازرسی سازه داربست، جایگاه کار و دسترسی",
                    equipTypeFilter = "scaffold",
                    items = listOf(
                        ChecklistItemDef("wh1", "پایه‌ها روی بستر مستحکم با صفحه کف (Base Plate) و الوار زیرپایه (Sole Board) بدون فرونشست مستقرند", "EN 12811 — OSHA 1926.451"),
                        ChecklistItemDef("wh1b", "دستک‌های عرضی/طولی، مهاربندهای قطری (Bracing) و مهار به سازه ثابت (Tie-in) در فواصل استاندارد نصب‌اند", "BS 5973 — EN 12811"),
                        ChecklistItemDef("wh2", "نرده محافظ بالایی (۱۰۰-۱۱۰cm)، میانی (۵۰cm) و قرنیز پاخور (۱۵cm) در تمام لبه‌های باز نصب شده است", "OSHA 1926.451"),
                        ChecklistItemDef("wh2b", "تخته‌های زیرپایی فلزی/چوبی بدون ترک و پوسیدگی، با فاصله <۲.۵cm و مهارشده روی جایگاه کار نصب‌اند", "آیین‌نامه کار در ارتفاع"),
                        ChecklistItemDef("wh2c", "نردبان دسترسی ایمن با مهار بالا و تداوم ۱ متر بالای سکو (یا پلکان داربستی) و دریچه دسترسی برقرار است", "OSHA 1926.451"),
                        ChecklistItemDef("wh2d", "برچسب وضعیت داربست (Scafftag سبز/قرمز) با تاریخ و امضای بازرس و فاصله ایمن از خطوط برق رعایت شده است", "آیین‌نامه کار در ارتفاع"),
                        ChecklistItemDef("wh2e", "لوله‌ها و بست‌های ثابت/گردان فاقد خمیدگی، زنگ‌زدگی عمیق، ترک یا جوشکاری تعمیری غیراستانداردند", "BS 1139 — EN 74"),
                        ChecklistItemDef("wh2f", "در داربست‌های متحرک، چرخ‌ها دارای ترمز قفل‌شونده فعال، نسبت ارتفاع به عرض قاعده <= ۳ و قفل‌شدن حین کار برقرار است", "OSHA 1926.452"),
                        ChecklistItemDef("wh2g", "بازه آویز تخته سکو (Overhang) بین ۵ تا ۳۰ سانتی‌متر رعایت شده و توری حفاظتی سقوط اشیاء در بخش‌های مشرف نصب است", "EN 12811"),
                        ChecklistItemDef("wh2h", "بازرسی دوره‌ای هفتگی و بازرسی ویژه پس از باد شدید (>۴۰km/h) یا تغییر سازه توسط فرد ذیصلاح ثبت شده است", "آیین‌نامه کار در ارتفاع")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. لایف‌لاین، هارنس تمام‌تنه و تجهیزات توقف سقوط",
                    equipTypeFilter = "lifeline",
                    items = listOf(
                        ChecklistItemDef("wh3", "تسمه‌ها، دوخت‌ها، D-Ring پشتی، سگک‌ها و کارابین‌های قفل‌شونده دوضامنه فاقد زدگی و پوسیدگی‌اند", "EN 361 — ANSI Z359"),
                        ChecklistItemDef("wh3b", "لنیارد جاذب شوک دوگانه (Twin-tail) جهت اتصال ۱۰۰٪ در جابجایی و برچسب بازرسی دوره‌ای هارنس موجود است", "EN 355 — EN 365"),
                        ChecklistItemDef("wh3c", "کلیپس‌ها، تنشنر، جاذب شوک خط و اتصالات انکر لایف‌لاین افقی/عمودی بدون خوردگی و شل‌شدگی‌اند", "EN 795"),
                        ChecklistItemDef("wh4", "فاصله آزاد سقوط (Clearance Distance) و جلوگیری از اثر پاندولی (Swing Fall) محاسبه و کنترل شد", "ANSI Z359.2"),
                        ChecklistItemDef("wh4b", "استفاده از کلاه ایمنی چانه‌بنددار مخصوص کار در ارتفاع و مهار ابزارهای دستی (Tool Lanyard) رعایت می‌شود", "آیین‌نامه کار در ارتفاع"),
                        ChecklistItemDef("wh4c", "تکیه‌گاه‌ها و نقاط انکر سازه‌ای (Beam Clamp / Eyebolt) دارای تاییدیه مقاومت حداقل ۲۲kN به ازای هر نفرند", "EN 795"),
                        ChecklistItemDef("wh4d", "حداکثر تعداد نفرات مجاز هم‌زمان روی هر اسپن لایف‌لاین افقی با پلاک طراحی و تنش خط مطابقت دارد", "EN 795-C"),
                        ChecklistItemDef("wh4e", "شاطل (Glider / Shuttle) متحرک لایف‌لاین از نوع بازشونده یا عبوری روان از روی براکت‌های میانی (Pass-through) بدون گیر کردن است", "EN 795 / EN 353"),
                        ChecklistItemDef("wh4f", "در لایف‌لاین عمودی ریل/سیم‌بکسل نردبان، قفل‌کن سقوط جهت صحیح نصب (Arrow Up) و فاصله لنیارد اتصال کوتاه (<۳۰cm) دارد", "EN 353-1 / EN 353-2"),
                        ChecklistItemDef("wh4g", "تراما استرپ (Trauma Suspension Relief Strap) روی هارنس جهت پیشگیری از شوک تعلیق نصب شده است", "ANSI Z359.2")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. کلایمر، سبد نفر معلق و بالابر نمای ساختمان",
                    equipTypeFilter = "cradle",
                    items = listOf(
                        ChecklistItemDef("wh5", "سیم‌بکسل بار و سیم‌بکسل ثانویه ایمنی (Safety Wire) مستقل با وزنه تعادل بام ایمن و قفل‌شده است", "EN 1808"),
                        ChecklistItemDef("wh5b", "ترمز ضدسقوط، کلید حد بالایی، شاسی توقف اضطراری و شیر پایین‌آورنده دستی در قطع برق تست شدند", "EN 1808"),
                        ChecklistItemDef("wh5c", "نرده‌های سبد، کف ضدلغزش، تابلو ظرفیت مجاز (نفر/کیلوگرم) و اتصال لایف‌لاین مستقل نفرات برقرار است", "OSHA 1926.452"),
                        ChecklistItemDef("wh5d", "تست روزانه پیش از کار و کالیبراسیون دوره‌ای وینچ کششی، کابل برق معلق و محافظ اضافه‌بار ثبت شده است", "EN 1808"),
                        ChecklistItemDef("wh5e", "استابلایزرها/سازه بام (Parapet Clamp / Outrigger Beam) دارای محاسبات ضریب اطمینان ۴ برابر بار کاری‌اند", "EN 1808"),
                        ChecklistItemDef("wh5f", "طول سیم‌بکسل‌ها به گونه‌ای است که در پایین‌ترین سطح، حداقل ۳ دور یا قید انتهایی مطمئن باقی می‌ماند و وزنه انتهایی کشش نصب است", "EN 1808"),
                        ChecklistItemDef("wh5g", "اتصال زمین حفاظتی، کلید RCD 30mA تابلو تغذیه کلایمر و راهنمای کابل معلق برای جلوگیری از گیرکردن در نمای ساختمان سالم‌اند", "EN 1808 — IEC 60364"),
                        ChecklistItemDef("wh5h", "طراحی قفل مکانیکی وزنه‌های تعادل (ضدسرقت و ضدسقوط از بام) با پین یا پیچ قفل‌شونده تایید شده است", "OSHA 1926.451"),
                        ChecklistItemDef("wh5i", "نقاط مهار لایف‌لاین عمودی مستقل نفرات روی سازه بام کاملاً جدا از تیرهای تعلیق کلایمر نصب شده‌اند", "OSHA 1926.451(g)"),
                        ChecklistItemDef("wh5j", "سطح دیوار و نمای مقابل دارای غلطک فاصله‌گذار (Wall Rollers) بدون کوبش و چرخش بیش از حد سبد است", "EN 1808")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. کار با طناب و راپل صنعتی (Rope Access)",
                    equipTypeFilter = "rope",
                    items = listOf(
                        ChecklistItemDef("rp1", "سیستم دوطنابی مستقل (طناب کاری Working Line + طناب پشتیبان Safety Line) با انکرهای مجزا برقرار است", "ISO 22846 — IRATA ICOP"),
                        ChecklistItemDef("rp2", "گارد لبه‌های تیز (Rope Protector / Edge Roller) در مسیر عبور طناب از لبه بام و نبشی‌ها نصب شده است", "ISO 22846"),
                        ChecklistItemDef("rp3", "ابزار فرود اتوماتیک (Descender)، بک‌آپ متحرک (ASAP)، صندلی کار و گره‌های انتهای طناب استانداردند", "EN 12841 — EN 1891"),
                        ChecklistItemDef("rp4", "تکنسین‌ها دارای مدرک معتبر (سطح ۱/۲/۳)، ثبت لاگ‌بوک کارکرد و حضور حداقل ۲ نفر برای نجات متقابل‌اند", "IRATA ICOP"),
                        ChecklistItemDef("rp5", "تاریخچه مصرف طناب‌ها و تجهیزات فلزی بدون سابقه سقوط شدید یا تماس با مواد شیمیایی اسیدی ثبت و بررسی شد", "ISO 22846"),
                        ChecklistItemDef("rp6", "شماره سریال منحصر‌به‌فرد و گواهی بازرسی شش‌ماهه روی تمام طناب‌ها، هارنس‌ها و ابزارهای فلزی ثبت و قابل پیگیری است", "EN 365 — IRATA"),
                        ChecklistItemDef("rp7", "انتهای طناب‌های کاری و ایمنی دارای گره ایست (Stopper Knot) و فاصله کافی تا زمین/موانع است", "ISO 22846"),
                        ChecklistItemDef("rp8", "در محیط‌های جوشکاری، برشکاری یا پاشش شیمیایی، از طناب و کاورهای مقاوم به حرارت/آرامید و محافظ جرقه استفاده می‌شود", "IRATA ICOP"),
                        ChecklistItemDef("rp9", "سرپرست تیم (لول ۳) در محل کار حضور مستمر دارد و کیت نجات سریع (Pre-rigged Rescue Kit) در کارگاه آماده است", "IRATA ICOP"),
                        ChecklistItemDef("rp10", "کلیه ابزارهای برقی/دستی سنگین با لنیارد مجزا (نه روی هارنس بدن فرد در بالای ۵kg) به صندلی یا خط جدا مهار شده‌اند", "ISO 22846")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. نردبان‌ها، استپ‌لدر و بازشوهای کف و سقف",
                    equipTypeFilter = "ladder",
                    items = listOf(
                        ChecklistItemDef("wh6", "نردبان‌های پرتابل دارای پایه ضدلغزش، زاویه ۷۵ درجه (نسبت ۴:۱) و مهارشده در بالا بدون تکیه‌گاه سست هستند", "OSHA 1926.1053"),
                        ChecklistItemDef("ld2", "نردبان‌های دوطرفه (A-Frame) دارای بازوی قفل‌شونده سالم بوده و از بالاترین پله به عنوان جای پا استفاده نمی‌شود", "EN 131"),
                        ChecklistItemDef("ld3", "نردبان‌های ثابت بالای ۳ تا ۶ متر دارای سبد محافظ (Safety Cage) یا ریل/لایف‌لاین عمودی سقوط‌گیر هستند", "OSHA 1910.23"),
                        ChecklistItemDef("wh7", "کلیه بازشوهای کف، سقف و داکت‌ها دارای پوشش مقاوم برچسب‌دار یا نرده حفاظتی استاندارد هستند", "OSHA 1926.501"),
                        ChecklistItemDef("ld4", "در عملیات برقی، نردبان‌های مورد استفاده کاملاً فایبرگلاس/عایق (Non-conductive) و فاقد پله لق یا روغن‌زده‌اند", "OSHA 1910.269"),
                        ChecklistItemDef("ld5", "در صعود و فرود از نردبان قانون سه‌نقطه تماس (Three-point Contact) و حمل ابزار با کیف کمری/طناب بالابر رعایت می‌شود", "OSHA 1926.1053"),
                        ChecklistItemDef("ld6", "استقرار نردبان در مجاورت درب‌های بازشونده یا مسیر تردد خودروها با قفل درب، تابلو هشدار و فرد نگهبان ایمن شده است", "EN 131"),
                        ChecklistItemDef("ld7", "قفل‌های اتوماتیک پله‌های نردبان کشویی/تلسکوپی در جای خود قفل شده و پله‌ها بدون گریس و لیزخوردگی‌اند", "EN 131-6"),
                        ChecklistItemDef("ld8", "سکوهای استراحت نردبان‌های ثابت بلند (هر ۶ تا ۹ متر) دارای گیت ورودی خودبسته‌شو و نرده حفاظتی استانداردند", "OSHA 1910.23"),
                        ChecklistItemDef("ld9", "سقف‌های شیب‌دار یا شکننده (آزبست/پلی‌کربنات/ایرانیت) دارای تخته عبور (Crawling Board)، توری زیرکار و تابلو هشدارند", "آیین‌نامه کار در ارتفاع")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. بالابر نفربر متحرک (MEWP / آکاردئونی / بوم‌لیفت)",
                    equipTypeFilter = "mewp",
                    items = listOf(
                        ChecklistItemDef("mw1", "درب ورودی خودبسته‌شو، نرده محافظ سبد، قرنیز پاخور و نقطه اتصال استاندارد هارنس داخل سبد سالم‌اند", "EN 280 — ANSI A92.20"),
                        ChecklistItemDef("mw2", "پانل کنترل بالا و کنترل زمینی (Ground Override)، شاسی توقف اضطراری بالا/پایین و کلید پایی فعال‌اند", "EN 280"),
                        ChecklistItemDef("mw3", "سیستم پایین‌آورنده اضطراری در قطع برق/موتور، سنسور اضافه‌بار و آلارم شیب زمین تست و تایید شدند", "ANSI A92.20"),
                        ChecklistItemDef("mw4", "گارد ضدچاله‌افتادگی (Pothole Protection) در بالابر آکاردئونی و جک‌های تثبیت‌کننده بدون نشتی روغن سالم‌اند", "EN 280"),
                        ChecklistItemDef("mw5", "بوق، چراغ گردان، حرکت با سبد پایین یا سرعت خزش ایمن و فاصله حریم خطوط برق رعایت می‌شود", "ANSI A92.22"),
                        ChecklistItemDef("mw6", "گواهینامه اپراتور (IPAF / معادل معتبر) و چک‌لیست بازرسی روزانه پیش از بهره‌برداری در سبد موجود است", "ANSI A92.22"),
                        ChecklistItemDef("mw7", "تایرها بدون بریدگی و کم‌بادی (یا لاستیک توپر سالم)، پیچ و مهره چرخ‌ها و پین‌های مفصل بوم کامل و بدون لقی‌اند", "EN 280"),
                        ChecklistItemDef("mw8", "در بوم‌لیفت‌ها، استفاده تمام افراد سبد از هارنس با لنیارد مهاری کوتاه (Restraint Lanyard) جهت جلوگیری از پرتاب الزامی است", "ANSI A92.22"),
                        ChecklistItemDef("mw9", "استحکام خاک، شیب سطح مسیر، پوشش چاله‌ها و صفحات زیر جک‌ها (Outrigger Pads) پیش از بالا بردن سبد بررسی شد", "EN 280"),
                        ChecklistItemDef("mw10", "در بالابرهای برقی/دیزلی، حفاظت باتری/شارژر، شیلنگ‌های هیدرولیک بوم و برچسب ظرفیت و ارتفاع مجاز در سبد خواناست", "EN 280")
                    )
                ),
                ChecklistSectionDef(
                    title = "۷. مجوز کار در ارتفاع (PTW)، حریم خطرات و طرح نجات",
                    equipTypeFilter = WAH_ALL,
                    items = listOf(
                        ChecklistItemDef("wh8", "طرح نجات اضطراری افراد آویزان (Rescue Plan) برای پیشگیری از شوک تعلیق و کیت نجات آماده است", "ANSI Z359.2"),
                        ChecklistItemDef("wh9", "مجوز کار در ارتفاع (PTW)، گواهینامه آموزش و معاینه پزشکی عدم سرگیجه/ترس از ارتفاع نفرات کنترل شد", "آیین‌نامه کار در ارتفاع"),
                        ChecklistItemDef("wh10", "محوطه زیر عملیات ارتفاعی برای جلوگیری از سقوط اشیاء نوارکشی، توری ایمنی و تابلودهی شده است", "OSHA 1926.501"),
                        ChecklistItemDef("wh11", "بادسنج دستی یا اطلاع‌رسانی هواشناسی جهت توقف عملیات در وزش باد بالای ۴۰km/h، رعدوبرق یا یخبندان برقرار است", "آیین‌نامه کار در ارتفاع"),
                        ChecklistItemDef("wh12", "فاصله حریم ایمن از خطوط برق هوایی، لوله‌های داغ و تجهیزات متحرک (جرثقیل سقفی/لیفتراک) با سیستم LOTO ایزوله شده است", "OSHA 1926")
                    )
                ),
                ChecklistSectionDef(
                    title = "۸. تجهیزات حفاظت فردی، انبارش و بازرسی قبل از کار",
                    equipTypeFilter = WAH_ALL,
                    items = listOf(
                        ChecklistItemDef("wh13", "تجهیزات کار در ارتفاع در محیط خشک، خنک، دور از نور خورشید مستقیم، اسیدها و اشیاء تیز نگهداری می‌شوند", "EN 365"),
                        ChecklistItemDef("wh14", "تمامی تجهیزات حفاظت فردی (هارنس، کارابین، کلاه چانه‌بنددار، کفش ایمنی ضدلغزش) دارای گواهی CE/ANSI معتبرند", "EN 365"),
                        ChecklistItemDef("wh15", "دفترچه ردیابی و بازرسی دوره‌ای شش‌ماهه/سالانه توسط بازرس ذیصلاح برای تمام ادوات سقوط‌گیر تکمیل شده است", "EN 365"),
                        ChecklistItemDef("wh16", "تجهیزاتی که سقوط را متوقف کرده‌اند یا دارای آسیب‌دیدگی و اتمام عمر مفید سازنده‌اند فوراً از رده خارج و علامت‌گذاری شده‌اند", "ANSI Z359"),
                        ChecklistItemDef("wh17", "کفش ایمنی استاندارد با زیره ضدلغزش، لباس کار فیت بدون بخش آویزان و تجهیزات ارتباطی بی‌سیم در ارتفاع فراهم است", "آیین‌نامه کار در ارتفاع")
                    )
                )
            )
        ),

        // ==================== 9. TRAINING COURSE (UNCHANGED) ====================
        ServiceTemplate(
            workspaceId = workspaceId,
            memberUids = listOf(uid),
            createdByUid = uid,
            code = "training",
            name = "دوره آموزشی ایمنی",
            category = CostCenter.TRAINING.name,
            reportTitle = "پرونده برگزاری دوره آموزشی و صدور گواهینامه",
            subItems = listOf(
                ServiceSubItem("برگزاری دوره، آزمون نظری/عملی و صدور گواهینامه", 35_000_000.0)
            ),
            specFields = listOf(
                SpecFieldDef("courseTopic", "عنوان دوره", "text"),
                SpecFieldDef("hours", "مدت دوره (ساعت)", "text")
            ),
            tests = listOf(
                TestTemplateDef("نمره آزمون کتبی (از ۱۰۰)", "نمره", ">=", "70", ""),
                TestTemplateDef("نمره ارزیابی عملی (از ۱۰۰)", "نمره", ">=", "70", "")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. الزامات برگزاری دوره",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("tr1", "لیست حضور و غیاب و سرفصل‌های استاندارد دوره تکمیل شده است", "مرکز تحقیقات و تعلیمات حفاظت فنی"),
                        ChecklistItemDef("tr2", "تجهیزات کارگاهی / PPE آموزشی در اختیار فراگیران قرار گرفته است", "استاندارد آموزش HSE"),
                        ChecklistItemDef("tr3", "ارزیابی اثربخشی آموزش و مدارک هویتی فراگیران تطبیق داده شده است", "ISO 10015")
                    )
                )
            )
        )
    )
}
