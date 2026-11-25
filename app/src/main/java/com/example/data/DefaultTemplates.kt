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
        AccountDef("1100", "بانک / صندوق", AccountNature.ASSET),
        AccountDef("1200", "حساب‌های دریافتنی", AccountNature.ASSET),
        AccountDef("1300", "اسناد دریافتنی (چک)", AccountNature.ASSET),
        AccountDef("1400", "مالیات ورودی (خرید)", AccountNature.ASSET),
        AccountDef("1500", "تنخواه‌گردان کارشناسان", AccountNature.ASSET),
        AccountDef("2100", "بدهی به کارشناسان / مدرسین", AccountNature.LIABILITY),
        AccountDef("2200", "حساب‌های پرداختنی تأمین‌کنندگان", AccountNature.LIABILITY),
        AccountDef("2300", "مالیات بر ارزش افزوده فروش", AccountNature.LIABILITY),
        AccountDef("2400", "کسورات قانونی (مالیات و بیمه)", AccountNature.LIABILITY),
        AccountDef("2500", "اسناد پرداختنی", AccountNature.LIABILITY),
        AccountDef("3100", "سرمایه", AccountNature.EQUITY),
        AccountDef("3200", "برداشت شرکا", AccountNature.EQUITY),
        AccountDef("3300", "سود (زیان) انباشته", AccountNature.EQUITY),
        AccountDef("3400", "مانده افتتاحیه", AccountNature.EQUITY),
        AccountDef("4100", "درآمد خدمات بازرسی و ایمنی", AccountNature.REVENUE),
        AccountDef("4200", "درآمد دوره‌های آموزشی", AccountNature.REVENUE),
        AccountDef("5100", "کارمزد کارشناسان و حق‌التدریس", AccountNature.EXPENSE),
        AccountDef("5200", "هزینه تجهیزات و کالیبراسیون", AccountNature.EXPENSE),
        AccountDef("5300", "هزینه‌های عمومی و برگزاری دوره", AccountNature.EXPENSE),
        AccountDef("5400", "اجاره و آب‌وبرق", AccountNature.EXPENSE),
        AccountDef("5500", "حمل و ایاب‌ذهاب", AccountNature.EXPENSE),
        AccountDef("5600", "تبلیغات و بازاریابی", AccountNature.EXPENSE)
    )

    fun accountName(code: String): String =
        chartOfAccounts.firstOrNull { it.code == code }?.name ?: "حساب $code"

    fun accountNature(code: String): AccountNature =
        chartOfAccounts.firstOrNull { it.code == code }?.nature ?: AccountNature.EXPENSE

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
     * Facility / equipment filter choices per service code so tests & checklists dynamically adapt.
     */
    fun filterOptionsForService(serviceCode: String): List<Pair<String, String>> = when (serviceCode) {
        "earthing" -> listOf(
            "" to "همه بخش‌ها",
            "hosp" to "بیمارستان / مراکز درمانی",
            "proc" to "پتروشیمی / پالایشگاه / Ex",
            "ind" to "صنعتی / کارخانه",
            "pwr" to "نیروگاه / پست برق",
            "com" to "ساختمان اداری / تجاری",
            "single" to "تک‌تجهیز (مخزن/تابلو/ژنراتور)"
        )
        "fire" -> listOf(
            "" to "همه بخش‌ها",
            "alarm" to "اعلام حریق و دتکتورها",
            "sprinkler" to "اطفاء آبی / اسپرینکلر و پمپ",
            "extinguisher" to "خاموش‌کننده‌های دستی"
        )
        "lifting" -> listOf(
            "" to "همه بخش‌ها",
            "overhead" to "جرثقیل سقفی / دروازه‌ای",
            "mobile" to "جرثقیل موبایل / تاورکرین",
            "forklift" to "لیفتراک / ریچتراک"
        )
        "elevator" -> listOf(
            "" to "همه بخش‌ها",
            "traction" to "آسانسور کششی",
            "hydraulic" to "آسانسور هیدرولیک",
            "escalator" to "پله‌برقی"
        )
        "pressure" -> listOf(
            "" to "همه بخش‌ها",
            "air_vessel" to "مخزن هوای فشرده",
            "steam_boiler" to "دیگ بخار تحت فشار",
            "storage_tank" to "مخزن ذخیره اتمسفریک"
        )
        "boilerroom" -> listOf(
            "" to "همه بخش‌ها",
            "steam" to "دیگ بخار",
            "hot_water" to "دیگ آبگرم",
            "gas_train" to "موتورخانه گازسوز"
        )
        "electrical" -> listOf(
            "" to "همه بخش‌ها",
            "lv" to "تابلوهای فشار ضعیف (LV)",
            "mv" to "پست و سلول فشار متوسط (MV)",
            "gen" to "دیزل‌ژنراتور / UPS"
        )
        "workatheight" -> listOf(
            "" to "همه بخش‌ها",
            "scaffold" to "داربست فلزی و جایگاه کار",
            "lifeline" to "لایف‌لاین و هارنس",
            "cradle" to "کلایمر و سبد نفر"
        )
        else -> emptyList()
    }

    fun defaultServices(workspaceId: String, uid: String): List<ServiceTemplate> = listOf(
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
                SpecFieldDef("facility", "کاربری محل", "text"),
                SpecFieldDef("systemType", "نوع سیستم زمین", "combo", listOf("TN-S", "TN-C-S", "TN-C", "TT", "IT")),
                SpecFieldDef("voltageLevel", "سطح ولتاژ (kV)", "combo", listOf("0.4", "6.6", "20", "63", "132")),
                SpecFieldDef("soilType", "نوع خاک", "combo", listOf("رسی", "شنی", "سنگی", "مخلوط رس و شن", "مرطوب")),
                SpecFieldDef("electrodeType", "نوع الکترود اصلی", "combo", listOf("میل‌راد عمودی", "صفحه‌ای", "شبکه (Grid)", "هم‌پتانسیل فونداسیون")),
                SpecFieldDef("testMethod", "روش اندازه‌گیری", "combo", listOf("افت پتانسیل (۳/۴ سیمه)", "کلمپ ارت", "تداوم / هم‌بندی"))
            ),
            tests = listOf(
                TestTemplateDef("مقاومت زمین الکترود / شبکه ارت اصلی", "Ω", "<=", "5", ""),
                TestTemplateDef("مقاومت زمین تجهیز (اتصال اختصاصی)", "Ω", "<=", "10", "single"),
                TestTemplateDef("تداوم هم‌بندی بدنه‌ها و سازه‌ها تا MET", "Ω", "<=", "0.1", ""),
                TestTemplateDef("امپدانس حلقه خطا (Zs) در مدارهای اصلی", "Ω", "<=", "1.15", ""),
                TestTemplateDef("جریان خطای احتمالی اتصال کوتاه (Ipf)", "kA", ">=", "0.5", ""),
                TestTemplateDef("مقاومت هم‌بندی اضافی اتاق عمل / ICU", "Ω", "<=", "0.2", "hosp"),
                TestTemplateDef("مقاومت عایقی مدارها / کابل‌ها (500V DC)", "MΩ", ">=", "1", ""),
                TestTemplateDef("زمان قطع RCD در 1×IΔn", "ms", "<=", "300", ""),
                TestTemplateDef("زمان قطع RCD در 5×IΔn", "ms", "<=", "40", ""),
                TestTemplateDef("جریان قطع واقعی RCD (تست رمپ)", "mA", "<=", "30", ""),
                TestTemplateDef("اختلاف پتانسیل بین نول و ارت (N-PE)", "V", "<=", "2", "com,hosp"),
                TestTemplateDef("مقاومت چاه صاعقه‌گیر (LPS)", "Ω", "<=", "10", "proc,ind,com"),
                TestTemplateDef("هم‌بندی تانک‌فارم و مسیرهای Ex", "Ω", "<=", "1", "proc"),
                TestTemplateDef("پتانسیل گام و تماس در پست برق", "V", "<=", "50", "pwr")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات و بازرسی چشمی شبکه ارت",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("e1", "نقشه‌های تک‌خطی، چاه ارت و شناسنامه تجهیزات در دسترس است", "مبحث ۱۳ — IEC 60364"),
                        ChecklistItemDef("e2", "جوش احتراقی/اتصالات کلمپی بدون خوردگی و سستی؛ دسترسی به حوضچه بازرسی مناسب است", "IEEE 80 — مبحث ۱۳"),
                        ChecklistItemDef("e3", "شین اصلی زمین (MET) دارای برچسب شناسایی و کلید جداکننده آزمون است", "IEC 60364-5-54"),
                        ChecklistItemDef("e3b", "سطح مقطع هادی‌های حفاظتی (PE) و هم‌بندی متناسب با هادی فاز انتخاب شده است", "IEC 60364-5-54")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. تابلو برق، حفاظت RCD و هم‌بندی عمومی",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("e4", "در سیستم TN-S پایین‌دست تابلوی اصلی اتصال N و PE جداست", "مبحث ۱۳"),
                        ChecklistItemDef("e5", "تجهیزات حفاظت نشتی زمین (RCD) در مدارهای پریز و فضاهای مرطوب سالم و تست شده است", "IEC 60364-4-41"),
                        ChecklistItemDef("e6", "لوله‌های آب، گاز، اسکلت فلزی و سینی کابل‌ها به هم‌بندی اصلی متصل‌اند", "مبحث ۱۳ — مبحث ۱۷")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. فضاهای پزشکی گروه ۲ (اتاق عمل / ICU)",
                    equipTypeFilter = "hosp",
                    items = listOf(
                        ChecklistItemDef("h1", "سیستم IT پزشکی با ترانس ایزولاسیون و مانیتور عایقی (IMD) دارای آلارم سالم", "IEC 60364-7-710"),
                        ChecklistItemDef("h2", "شین هم‌پتانسیل اضافی (EPR) به تخت، قاب‌ها و لوله‌های فلزی هم‌بند است (≤ 0.2 Ω)", "IEC 60364-7-710")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. مناطق خطرناک و الکتریسیته ساکن (Ex / پتروشیمی)",
                    equipTypeFilter = "proc",
                    items = listOf(
                        ChecklistItemDef("p1", "گیره‌ها و کابل‌های هم‌بندی تانکر و بارگیری سیالات قابل اشتعال سالم و پیوسته است", "NFPA 77 — API RP 2003"),
                        ChecklistItemDef("p2", "گلندها و اتصالات ارت تجهیزات ضدجرقه متناسب با Zone 1/2 اجرا شده است", "IEC 60079-14"),
                        ChecklistItemDef("p3", "فلنج‌ها و خطوط لوله حاوی مواد قابل اشتعال دارای جامپر هم‌بندی مطمئن هستند", "API RP 2003")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. صاعقه‌گیر (LPS) و پست‌های برق",
                    equipTypeFilter = "ind,pwr,com",
                    items = listOf(
                        ChecklistItemDef("l1", "هادی‌های نزولی صاعقه‌گیر بدون خم تند و با کلمپ آزمون مستقل متصل‌اند", "IEC 62305-3"),
                        ChecklistItemDef("l2", "برق‌گیرها (SPD) کلاس I/II سالم و بدون نشانگر خرابی هستند", "IEC 62305-4"),
                        ChecklistItemDef("l3", "فاصله جداسازی (Separation Distance) سیستم صاعقه‌گیر از تجهیزات بام رعایت شده است", "IEC 62305-3")
                    )
                )
            )
        ),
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
                SpecFieldDef("panelType", "نوع پنل اعلام حریق", "sel", listOf("متعارف (Conventional)", "آدرس‌پذیر (Addressable)")),
                SpecFieldDef("pumpCount", "تعداد پمپ اطفاء", "text"),
                SpecFieldDef("buildingUse", "کاربری ساختمان", "combo", listOf("اداری", "تجاری", "صنعتی", "مسکونی", "بیمارستانی"))
            ),
            tests = listOf(
                TestTemplateDef("ولتاژ باتری پشتیبان پنل در حالت قطع برق", "V", ">=", "24", "alarm"),
                TestTemplateDef("زمان پاسخ دتکتور دود / حرارت", "s", "<=", "30", "alarm"),
                TestTemplateDef("تراز صدای آژیر حریق در دورترین نقطه", "dB", ">=", "65", "alarm"),
                TestTemplateDef("فشار استاتیک خط اصلی اطفاء (Jockey)", "bar", ">=", "6", "sprinkler"),
                TestTemplateDef("دبی و فشار پمپ اصلی در تست جریان", "bar", ">=", "5.5", "sprinkler"),
                TestTemplateDef("فشار انتهایی جعبه هیدرانت / شیر تست اسپرینکلر", "bar", ">=", "4.5", "sprinkler"),
                TestTemplateDef("عملکرد استارت خودکار پمپ دیزل / الکتروپمپ با افت فشار", "", "manual", "راه‌اندازی فوری زیر ۱۰ ثانیه", "sprinkler"),
                TestTemplateDef("تست عملکرد سوئیچ جریان (Flow Switch)", "", "manual", "ارسال آلارم صحیح", "sprinkler"),
                TestTemplateDef("روشنایی چراغ اضطراری مسیر خروج در قطع برق", "lux", ">=", "10", ""),
                TestTemplateDef("فشار گیج خاموش‌کننده‌های پودر و گاز", "", "manual", "در محدوده سبز", "extinguisher"),
                TestTemplateDef("تست وزنی کپسول CO2 (کاهش وزن مجاز)", "%", "<=", "10", "extinguisher")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. سیستم اعلام حریق و باتری پشتیبان",
                    equipTypeFilter = "alarm",
                    items = listOf(
                        ChecklistItemDef("f1", "پنل مرکزی فاقد خطای زون/باتری و نقشه‌های زون‌بندی در کنار پنل نصب است", "NFPA 72 — مبحث ۳"),
                        ChecklistItemDef("f2", "شستی‌های اعلام حریق در مسیر خروج بدون مانع و ارتفاع استاندارد نصب شده‌اند", "NFPA 72"),
                        ChecklistItemDef("f2b", "کابل‌کشی اعلام حریق از نوع مقاوم در برابر حریق (Fire Resistant) با بست فلزی است", "BS 5839")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. شبکه اطفاء آبی، پمپ‌خانه و اسپرینکلر",
                    equipTypeFilter = "sprinkler",
                    items = listOf(
                        ChecklistItemDef("f3", "شیرهای اصلی شبکه اطفاء باز، قفل یا دارای سوئیچ مانیتورینگ هستند", "NFPA 13 / 25"),
                        ChecklistItemDef("f4", "مخزن ذخیره آب آتش‌نشانی پر و شناور/فشارشکن سالم است", "NFPA 20"),
                        ChecklistItemDef("f4b", "فاصله آزاد زیر سر اسپرینکلرها (حداقل ۴۵ سانتی‌متر) رعایت شده و سر اسپرینکلرها رنگ‌نشده‌اند", "NFPA 13"),
                        ChecklistItemDef("f4c", "جعبه‌های آتش‌نشانی (F-Box) دارای شیلنگ سالم، نازل برنجی و بدون پوسیدگی هستند", "NFPA 14")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. خاموش‌کننده‌های دستی و علائم خروج",
                    equipTypeFilter = "extinguisher",
                    items = listOf(
                        ChecklistItemDef("f5", "کپسول‌های آتش‌نشانی دارای برچسب شارژ معتبر، پین پلمب و شیلنگ سالم‌اند", "NFPA 10"),
                        ChecklistItemDef("f6", "چراغ‌های خروج اضطراری و تابلوهای راهنما در مسیرهای فرار فعال هستند", "مبحث ۳"),
                        ChecklistItemDef("f7", "درب‌های خروج اضطراری به سمت بیرون باز شده، مجهز به پنیک‌بار و بدون قفل هستند", "NFPA 101")
                    )
                )
            )
        ),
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
                SpecFieldDef("swl", "ظرفیت اسمی (تن - SWL)", "text"),
                SpecFieldDef("serial", "شماره سریال / پلاک", "text"),
                SpecFieldDef("maker", "سازنده و سال ساخت", "text")
            ),
            tests = listOf(
                TestTemplateDef("تست بار دینامیک (110% SWL)", "ton", ">=", "0", ""),
                TestTemplateDef("تست بار استاتیک (125% SWL)", "ton", ">=", "0", "overhead,mobile"),
                TestTemplateDef("خیز تیر اصلی زیر بار نامی (نسبت به دهانه)", "mm", "<=", "15", "overhead"),
                TestTemplateDef("لقی و سایش دهانه قلاب (درصد افزایش نسبت به اسم)", "%", "<=", "10", ""),
                TestTemplateDef("لقی شفت و گلوگاه قلاب (NDT مایع نافذ PT/MT)", "", "manual", "فاقد ترک سطحی", ""),
                TestTemplateDef("تعداد مفتول بریده سیم‌بکسل در طول یک گام (6d)", "عدد", "<=", "3", "overhead,mobile"),
                TestTemplateDef("ضخامت شاخک لیفتراک در پاشنه (% از ضخامت اولیه)", "%", ">=", "90", "forklift"),
                TestTemplateDef("تست افت فشار جک دکل با بار نامی در ۱۰ دقیقه", "mm", "<=", "25", "forklift"),
                TestTemplateDef("عملکرد لیمیت سوئیچ بالا و پایین و ترمز اضطراری", "", "manual", "توقف ایمن بدون لغزش", ""),
                TestTemplateDef("مقاومت ارت ریل و بدنه جرثقیل سقفی", "Ω", "<=", "0.1", "overhead")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مدارک، ظرفیت اسمی و سیم‌بکسل",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("lf1", "پلاک ظرفیت (SWL)، دفترچه تعمیرات و گواهینامه اپراتور موجود است", "ASME B30.2 / B56.1"),
                        ChecklistItemDef("lf2", "سیم‌بکسل / زنجیر فاقد پارگی مفتول بیش از حد مجاز، خوردگی یا پیچ‌خوردگی است", "ISO 4309"),
                        ChecklistItemDef("lf2b", "شیار قرقره‌ها و درام بدون سایش نامتقارن و حداقل ۳ دور سیم‌بکسل رزرو روی درام باقی است", "ASME B30.2")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. قلاب، ترمزها و سیستم کنترل ایمنی",
                    equipTypeFilter = "overhead,mobile",
                    items = listOf(
                        ChecklistItemDef("lf3", "قلاب دارای ضامن ایمنی (Safety Latch) سالم و بدون ترک سطحی است", "ASME B30.10"),
                        ChecklistItemDef("lf4", "کلید توقف اضطراری (E-Stop) و محدودکننده اضافه بار (Load Limiter) فعال است", "ASME B30.2"),
                        ChecklistItemDef("lf4b", "ریموت کنترل / کلید فرمان دارای برچسب جهت حرکت واضح و بدون آسیب‌دیدگی کابل است", "ASME B30.16"),
                        ChecklistItemDef("lf4c", "جک‌های تعادل (Outriggers) و شیب‌سنج جرثقیل موبایل سالم و بدون نشتی است", "ASME B30.5")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. لیفتراک، شاخک‌ها و دکل",
                    equipTypeFilter = "forklift",
                    items = listOf(
                        ChecklistItemDef("lf5", "کمربند ایمنی، حفاظ بالاسری (FOPS)، چراغ گردان و بوق دنده‌عقب سالم‌اند", "ASME B56.1"),
                        ChecklistItemDef("lf6", "شاخک‌ها بدون ترک جوش، خمیدگی و قفل پین شاخک سالم است", "ISO 5057"),
                        ChecklistItemDef("lf7", "ترمز دستی و پایی، شیلنگ‌های هیدرولیک و تایرها دارای سلامت کامل هستند", "ASME B56.1")
                    )
                )
            )
        ),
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
                SpecFieldDef("capacityKg", "ظرفیت (کیلوگرم / نفر)", "text"),
                SpecFieldDef("stops", "تعداد توقف", "text"),
                SpecFieldDef("speed", "سرعت نامی (m/s)", "text")
            ),
            tests = listOf(
                TestTemplateDef("تست عملکرد پاراشوت و گاورنر در سرعت تریپ", "", "manual", "قفل مطمئن کابین", "traction,hydraulic"),
                TestTemplateDef("تست نجات اضطراری (Blackout / UPS / دستی)", "", "manual", "تراز شدن و باز شدن درب", "traction,hydraulic"),
                TestTemplateDef("فاصله لبه آستانه درب طبقه تا کابین", "mm", "<=", "35", "traction,hydraulic"),
                TestTemplateDef("هم‌ترازی کف کابین با کف طبقه (Leveling)", "mm", "<=", "10", "traction,hydraulic"),
                TestTemplateDef("نیروی قفل و کلید ایمنی درب طبقات", "", "manual", "قطع مدار ایمنی", "traction,hydraulic"),
                TestTemplateDef("تست اضافه بار (Overload 110%)", "", "manual", "بوق هشدار و عدم حرکت", "traction,hydraulic"),
                TestTemplateDef("تست شیر ترکیدگی لوله (Rupture Valve)", "", "manual", "توقف بدون سقوط", "hydraulic"),
                TestTemplateDef("مقاومت ارت بدنه تابلو، موتور و ریل‌ها", "Ω", "<=", "0.1", ""),
                TestTemplateDef("فاصله دندانه شانه تا پله پله‌برقی", "mm", "<=", "4", "escalator")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. موتورخانه، تابلو کنترل و حفاظ‌ها",
                    equipTypeFilter = "traction,hydraulic",
                    items = listOf(
                        ChecklistItemDef("el1", "قفل درب موتورخانه، تهویه، روشنایی و کلید قطع اصلی در دسترس و برچسب‌دار است", "EN 81-20 — ISIRI 6303"),
                        ChecklistItemDef("el2", "مخزن روغن، شیلنگ فشار قوی و عایق حرارتی در آسانسور هیدرولیک سالم است", "EN 81-20"),
                        ChecklistItemDef("el2b", "حفاظ فلکه کششی، گاورنر و دستورالعمل نجات اضطراری روی تابلو نصب است", "ISIRI 6303")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. چاه، کابین، درب‌ها و ارتباط اضطراری",
                    equipTypeFilter = "traction,hydraulic",
                    items = listOf(
                        ChecklistItemDef("el3", "تلفن/اینترکام اضطراری و روشنایی اضطراری کابین در قطع برق فعال می‌شود", "EN 81-20"),
                        ChecklistItemDef("el4", "ضربه‌گیرهای چاهک (Buffers) و کلید توقف چاهک سالم و در دسترس‌اند", "ISIRI 6303"),
                        ChecklistItemDef("el4b", "چشمی / پرده نوری درب کابین و آینه‌کاری/پلاک ظرفیت داخل کابین سالم و معتبر است", "EN 81-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. ایمنی پله‌برقی",
                    equipTypeFilter = "escalator",
                    items = listOf(
                        ChecklistItemDef("el5", "شاسی توقف اضطراری بالا و پایین، براش دامنه‌ها و کلید دستگیره متحرک فعال است", "EN 115-1"),
                        ChecklistItemDef("el6", "هم‌زمانی سرعت دستگیره و پله و سلامت صفحه‌شانه ورودی و خروجی کنترل شد", "EN 115-1")
                    )
                )
            )
        ),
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
                SpecFieldDef("fluid", "سیال داخل مخزن", "text"),
                SpecFieldDef("designPress", "فشار طراحی (bar)", "text"),
                SpecFieldDef("volume", "حجم (لیتر / مترمکعب)", "text")
            ),
            tests = listOf(
                TestTemplateDef("حداقل ضخامت اندازه‌گیری شده بدنه (UT)", "mm", ">=", "4", ""),
                TestTemplateDef("حداقل ضخامت کله‌گی / عدسی‌ها (UT)", "mm", ">=", "4", "air_vessel,steam_boiler"),
                TestTemplateDef("نرخ خوردگی سالانه برآوردی (Corrosion Rate)", "mm/yr", "<=", "0.25", ""),
                TestTemplateDef("فشار تنظیم شیر اطمینان (PSV Set Pressure)", "bar", "<=", "12", "air_vessel,steam_boiler"),
                TestTemplateDef("تست بازشدگی مجدد (Pop Test) شیر اطمینان", "", "manual", "بازشدن در فشار ست و نشست مجدد", "air_vessel,steam_boiler"),
                TestTemplateDef("خطای فشارسنج نصب‌شده نسبت به مرجع", "%", "<=", "2", ""),
                TestTemplateDef("مقاومت ارت هم‌بندی مخزن و سکو", "Ω", "<=", "1", ""),
                TestTemplateDef("تست هیدرواستاتیک (در صورت الزام دوره‌ای)", "", "manual", "بدون افت فشار و نشتی", "")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. پلاک مشخصات، بدنه و اتصالات جوش",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("pr1", "پلاک مشخصات سازنده خوانا و سابقه بازرسی/تعمیرات جوش موجود است", "API 510 — ASME VIII"),
                        ChecklistItemDef("pr2", "بدنه و تکیه‌گاه‌ها فاقد خوردگی حفره‌ای، فرورفتگی یا نشتی است", "API 510"),
                        ChecklistItemDef("pr2b", "خطوط جوش طولی و محیطی و نازل‌ها بدون ترک، آندرکات یا نشتی بررسی شدند", "ASME Sec VIII Div.1")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. تجهیزات ایمنی فشار (PSV / مانومتر / تخلیه)",
                    equipTypeFilter = "air_vessel,steam_boiler",
                    items = listOf(
                        ChecklistItemDef("pr3", "شیر اطمینان دارای گواهی کالیبراسیون، پلمب معتبر و مسیر تخلیه ایمن است", "API 520 / 576"),
                        ChecklistItemDef("pr4", "شیر تخلیه رطوبت در کف مخزن هوا بدون گرفتگی و فعال است", "ISIRI 18132"),
                        ChecklistItemDef("pr4b", "پرشرسوئیچ قطع کمپرسور در زیر فشار تنظیم PSV عمل می‌کند و شیر جداساز قبل از PSV وجود ندارد", "API 576")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. مخازن ذخیره اتمسفریک و دایک",
                    equipTypeFilter = "storage_tank",
                    items = listOf(
                        ChecklistItemDef("pr5", "تنفس‌کننده (PV Vent)، شعله‌گیر و دایک پیرامونی سالم و بدون ترک است", "API 653 — API 2000"),
                        ChecklistItemDef("pr6", "نردبان دسترسی، هندریل سقف و اتصال ارت سقف شناور/ثابت سالم است", "API 653")
                    )
                )
            )
        ),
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
                SpecFieldDef("fuelType", "نوع سوخت اصلی", "sel", listOf("گاز طبیعی", "گازوئیل", "دوگانه‌سوز")),
                SpecFieldDef("boilerCount", "تعداد دیگ", "text"),
                SpecFieldDef("buildingUse", "کاربری ساختمان", "combo", listOf("اداری", "بیمارستانی", "صنعتی", "مسکونی"))
            ),
            tests = listOf(
                TestTemplateDef("غلظت CO در گاز دودکش", "ppm", "<=", "200", ""),
                TestTemplateDef("راندمان احتراق مشعل", "%", ">=", "82", ""),
                TestTemplateDef("فشار منظم گاز ورودی پس از رگولاتور", "mbar", "<=", "25", "gas_train"),
                TestTemplateDef("تست تریپ دتکتور گاز در ۲۰٪ LEL و قطع شیر برقی", "", "manual", "قطع فوری جریان گاز", "gas_train"),
                TestTemplateDef("تست قطع شعله مشعل (Flame Failure / فتوسل)", "s", "<=", "3", ""),
                TestTemplateDef("عملکرد قطع‌کن کم‌آبی (LWCO) و آلارم سطح پایین", "", "manual", "قطع ایمن مشعل", "steam"),
                TestTemplateDef("کنترل حد بالای دمای آب (High Limit)", "°C", "<=", "95", "hot_water"),
                TestTemplateDef("مقاومت ارت بدنه دیگ‌ها، پمپ‌ها و تابلو", "Ω", "<=", "0.1", "")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. تهویه، قطار گاز و دودکش",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("br1", "تهویه هوای احتراق کافی، مسیر دودکش بدون نشتی و شیر قطع اضطراری گاز در دسترس است", "مبحث ۱۴ و ۱۷"),
                        ChecklistItemDef("br2", "شیرهای ایمنی دوگانه قطار گاز و اتصالات فاقد نشتی هستند", "NFPA 85"),
                        ChecklistItemDef("br2b", "تجهیزات الکتریکی موتورخانه دارای IP مناسب و روشنایی اضطراری در دسترس است", "مبحث ۱۳ و ۱۴")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. ایمنی دیگ بخار و آبگرم",
                    equipTypeFilter = "steam,hot_water",
                    items = listOf(
                        ChecklistItemDef("br3", "شیر اطمینان دیگ دارای پلمب معتبر و لوله تخلیه ایمن به بیرون است", "ASME I / IV"),
                        ChecklistItemDef("br4", "تابلو برق، ارت بدنه دیگ‌ها، خاموش‌کننده و دتکتور دود/گاز موتورخانه فعال هستند", "مبحث ۳ و ۱۳"),
                        ChecklistItemDef("br5", "شیشه آب‌نما (Sight Glass)، شیر بلودان و منبع انبساط/سختی‌گیر بررسی و سالم است", "ISIRI 7911")
                    )
                )
            )
        ),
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
                SpecFieldDef("substationName", "نام پست / تابلو اصلی", "text"),
                SpecFieldDef("panelVoltage", "سطح ولتاژ کاری", "combo", listOf("400V (فشار ضعیف)", "6.6kV", "20kV (فشار متوسط)")),
                SpecFieldDef("ipRating", "درجه حفاظت تابلو (IP)", "combo", listOf("IP41", "IP54", "IP65", "Ex d"))
            ),
            tests = listOf(
                TestTemplateDef("حداکثر دمای نقاط اتصال شین‌ها در ترموگرافی", "°C", "<=", "70", ""),
                TestTemplateDef("اختلاف دمای فازها (ΔT Thermography)", "°C", "<=", "15", ""),
                TestTemplateDef("عدم تعادل ولتاژ بین سه فاز", "%", "<=", "2", "lv,gen"),
                TestTemplateDef("مقاومت عایقی شین‌باس و فیدرها (1000V DC)", "MΩ", ">=", "10", "lv"),
                TestTemplateDef("مقاومت عایقی سیم‌پیچ و سلول فشار متوسط (2500V DC)", "MΩ", ">=", "100", "mv"),
                TestTemplateDef("زمان قطع کلید حفاظت نشتی جریان (RCD 30mA)", "ms", "<=", "40", "lv"),
                TestTemplateDef("مقاومت ارت بدنه تابلو و درب لولادار", "Ω", "<=", "0.1", ""),
                TestTemplateDef("زمان سوئیچ چنج‌اور اتوماتیک ژنراتور / UPS", "s", "<=", "10", "gen")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. تابلوهای برق، شین‌بندی و حریم دسترسی",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("elc1", "کف‌پوش عایق جلوی تابلو، نقشه مدار داخل درب و برچسب هشدار قوس الکتریکی (Arc Flash) نصب است", "NFPA 70E — مبحث ۱۳"),
                        ChecklistItemDef("elc2", "سپر پلکسی حفاظت شین‌های برق‌دار، ترمینال‌پوش و ارت درب تابلو کامل است", "IEC 61439"),
                        ChecklistItemDef("elc3", "حداقل فاصله کارکرد ایمن (حداقل ۱۰۰ سانتی‌متر) جلوی تابلو بدون انسداد است", "مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. پست فشار متوسط، دیزل‌ژنراتور و LOTO",
                    equipTypeFilter = "mv,gen",
                    items = listOf(
                        ChecklistItemDef("elc4", "تجهیزات ایمنی ولتاژ بالا (دستکش عایق معتبر، قلاب نجات، چراغ قوه و چکمه عایق) در پست موجود است", "OSHA 1910.269"),
                        ChecklistItemDef("elc5", "اینترلاک مکانیکی کلیدهای MV و سیستم قفل و برچسب‌گذاری (LOTO) قابل اعمال است", "OSHA 1910.147")
                    )
                )
            )
        ),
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
                SpecFieldDef("maxHeightM", "حداکثر ارتفاع کار (متر)", "text"),
                SpecFieldDef("anchorType", "نوع نقطه اتصال (Anchor)", "combo", listOf("لایف‌لاین افقی دائمی", "تیرآهن سازه / اسلینگ", "داربست مستقل لوله و بست")),
                SpecFieldDef("loadClass", "کلاس بارگذاری داربست", "combo", listOf("سبک (۱۵۰ kg/m²)", "متوسط (۲۰۰ kg/m²)", "سنگین (۳۰۰ kg/m²)"))
            ),
            tests = listOf(
                TestTemplateDef("بار کششی نقطه اتصال (Anchor Point Strength)", "kN", ">=", "22", "lifeline"),
                TestTemplateDef("پره بار (Pre-tension) سیم‌بکسل لایف‌لاین افقی", "kN", ">=", "0.8", "lifeline"),
                TestTemplateDef("حداکثر افتادگی سیم‌بکسل لایف‌لاین زیر بار آزمون", "cm", "<=", "30", "lifeline"),
                TestTemplateDef("شاغولی پایه‌های داربست (انحراف مجاز در کل ارتفاع)", "mm", "<=", "25", "scaffold"),
                TestTemplateDef("فاصله لبه سکوی کار داربست تا دیواره کار", "cm", "<=", "20", "scaffold"),
                TestTemplateDef("آزمون ترمز اضطراری و بالابر موتوردار کلایمر", "", "manual", "قفل فوری با انحراف مجاز", "cradle")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. بازرسی داربست و جایگاه کار",
                    equipTypeFilter = "scaffold",
                    items = listOf(
                        ChecklistItemDef("wh1", "پاپیه (Base Plate) و زیرپایی چوبی سالم، دستک‌های عرضی، مهاربند مورب و مهار به سازه کامل است", "EN 12811 — OSHA 1926.451"),
                        ChecklistItemDef("wh2", "نرده محافظ میانی/بالایی، قرنیز پاخور (Toe Board)، تخته زیرپایی محکم و برچسب سبز (Scafftag) نصب است", "OSHA 1926.451")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. لایف‌لاین، هارنس و طرح نجات",
                    equipTypeFilter = "lifeline",
                    items = listOf(
                        ChecklistItemDef("wh3", "تسمه‌های هارنس تمام‌تنه، سگک‌ها، لنیارد جاذب شوک و کارابین‌های قفل‌شونده فاقد زدگی و پوسیدگی‌اند", "EN 361 — ANSI Z359"),
                        ChecklistItemDef("wh4", "فاصله آزاد سقوط (Clearance) محاسبه شده و طرح نجات افراد آویزان (Rescue Plan) تدوین شده است", "ANSI Z359.2")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. سبد نفر و کلایمر معلق",
                    equipTypeFilter = "cradle",
                    items = listOf(
                        ChecklistItemDef("wh5", "سیم‌بکسل ثانویه ایمنی (Safety Wire) مستقل از سیم‌بکسل بار و وزنه تعادل بام ایمن است", "EN 1808")
                    )
                )
            )
        ),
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
