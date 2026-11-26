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

    fun inspectionServiceCodes(): Set<String> = setOf(
        "earthing", "fire", "lifting", "elevator", "pressure", "boilerroom", "electrical", "workatheight"
    )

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
                TestTemplateDef("مقاومت زمین الکترود / شبکه ارت اصلی (روش افت پتانسیل)", "Ω", "<=", "5", ""),
                TestTemplateDef("مقاومت ویژه خاک محل احداث ارت (روش ونر ۴ میله)", "Ω·m", "<=", "100", ""),
                TestTemplateDef("مقاومت زمین تجهیز (اتصال اختصاصی / چاه فرعی)", "Ω", "<=", "10", "single"),
                TestTemplateDef("مقاومت ارت سیستم ایمنی ویژه یا مخابراتی / اتاق سرور", "Ω", "<=", "2", "com,hosp"),
                TestTemplateDef("تداوم هم‌بندی بدنه‌ها و سازه‌ها تا شین MET", "Ω", "<=", "0.1", ""),
                TestTemplateDef("پیوستگی هادی حفاظتی مدارهای فرعی و پریزها (R2)", "Ω", "<=", "0.5", ""),
                TestTemplateDef("امپدانس حلقه خطا (Zs) در مدارهای اصلی و تابلو توزیع", "Ω", "<=", "1.15", ""),
                TestTemplateDef("جریان خطای احتمالی اتصال کوتاه (Ipf)", "kA", ">=", "0.5", ""),
                TestTemplateDef("مقاومت هم‌بندی اضافی اتاق عمل / ICU / بخش ویژه", "Ω", "<=", "0.2", "hosp"),
                TestTemplateDef("مقاومت عایقی مدارهای تک‌فاز و سه‌فاز (500V DC)", "MΩ", ">=", "1", ""),
                TestTemplateDef("زمان قطع کلید نشتی جریان RCD در 1×IΔn", "ms", "<=", "300", ""),
                TestTemplateDef("زمان قطع کلید نشتی جریان RCD در 5×IΔn", "ms", "<=", "40", ""),
                TestTemplateDef("جریان قطع واقعی RCD (تست رمپ)", "mA", "<=", "30", ""),
                TestTemplateDef("اختلاف پتانسیل بین نول و ارت (N-PE) در زیر بار", "V", "<=", "2", "com,hosp"),
                TestTemplateDef("مقاومت چاه صاعقه‌گیر (LPS) مستقل", "Ω", "<=", "10", "proc,ind,com"),
                TestTemplateDef("هم‌بندی تانک‌فارم، فلنج‌ها و مسیرهای ضدانفجار Ex", "Ω", "<=", "1", "proc"),
                TestTemplateDef("ولتاژ تماس مجاز در حالت عادی / خطا (پست و صنعتی)", "V", "<=", "50", "pwr,ind"),
                TestTemplateDef("پتانسیل گام و تماس در پست برق فشار قوی", "V", "<=", "50", "pwr"),
                TestTemplateDef("بررسی توالی فاز و صحت اتصال نول به شین اصلی", "", "manual", "تطابق کامل", "")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات فنی و شناسنامه شبکه ارت",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("e1", "نقشه‌های تک‌خطی، چاه ارت، مسیر مش و شناسنامه تجهیزات در دسترس است", "مبحث ۱۳ — IEC 60364-6"),
                        ChecklistItemDef("e1b", "سوابق تست‌های دوره‌ای قبلی و گواهی کالیبراسیون دستگاه ارت‌تستر معتبر موجود است", "ISO/IEC 17020 — مبحث ۱۳"),
                        ChecklistItemDef("e1c", "چاه‌ها و حوضچه‌های بازرسی دارای شماره‌گذاری و پلاک شناسایی خوانا هستند", "IEC 60364-5-54")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. چاه ارت، حوضچه بازرسی و شین اصلی زمین (MET)",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("e2", "جوش احتراقی/اتصالات کلمپی بدون خوردگی و سستی و دسترسی حوضچه بازرسی مناسب است", "IEEE 80 — مبحث ۱۳"),
                        ChecklistItemDef("e2b", "حوضچه بازرسی عاری از نخاله، آب‌گرفتگی دائمی و مواد خورنده است", "ISIRI 5951"),
                        ChecklistItemDef("e3", "شین اصلی زمین (MET) دارای مقره عایق، برچسب شناسایی و کلید/رابط جداکننده آزمون است", "IEC 60364-5-54"),
                        ChecklistItemDef("e3b", "سطح مقطع هادی‌های حفاظتی (PE) و هم‌بندی متناسب با هادی فاز انتخاب شده است", "IEC 60364-5-54 جدول ۵۴.۲"),
                        ChecklistItemDef("e3c", "هادی ارت در مسیر عبور از دیوار، کف یا فضای باز دارای حفاظت مکانیکی (لوله فولادی/PVC) است", "مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. تابلوهای برق، حفاظت RCD و هم‌بندی عمومی",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("e4", "در سیستم TN-S پایین‌دست تابلوی اصلی اتصال هادی N و PE کاملاً جداست", "مبحث ۱۳ — IEC 60364"),
                        ChecklistItemDef("e5", "تجهیزات حفاظت نشتی زمین (RCD) در مدارهای پریز، فضاهای مرطوب و محوطه نصب و تست شده‌اند", "IEC 60364-4-41"),
                        ChecklistItemDef("e6", "لوله‌های فلزی آب، گاز، آتش‌نشانی، اسکلت فلزی و سینی کابل‌ها به هم‌بندی اصلی متصل‌اند", "مبحث ۱۳ — مبحث ۱۷"),
                        ChecklistItemDef("e6b", "درب‌های لولادار و صفحات نصب داخل تابلوهای برق با سیم افشان مجزا ارت شده‌اند", "IEC 61439"),
                        ChecklistItemDef("e6c", "اتصال ارت تجهیزات به‌صورت شاخه‌ای/موازی اجرا شده و اتصال سری بین بدنه‌ها وجود ندارد", "IEC 60364-5-54")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. فضاهای پزشکی گروه ۱ و ۲ (اتاق عمل / ICU / دیالیز)",
                    equipTypeFilter = "hosp",
                    items = listOf(
                        ChecklistItemDef("h1", "سیستم IT پزشکی با ترانس ایزولاسیون و مانیتور عایقی (IMD) دارای آلارم نوری و صوتی فعال است", "IEC 60364-7-710"),
                        ChecklistItemDef("h2", "شین هم‌پتانسیل اضافی (EPR) به تخت، چراغ سیالیتیک، گازهای طبی و لوله‌ها هم‌بند است (≤ 0.2 Ω)", "IEC 60364-7-710"),
                        ChecklistItemDef("h3", "پریزهای ایزوله پزشکی دارای برچسب متمایز و تغذیه مستقل با کلید مینیاتوری مشخص‌اند", "مبحث ۱۳ — HTM 06-01"),
                        ChecklistItemDef("h4", "کف‌پوش‌های آنتی‌استاتیک اتاق عمل و پیوستگی اتصال ارت آن‌ها مطابق استاندارد است", "IEC 60364-7-710")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. مناطق خطرناک و الکتریسیته ساکن (Ex / پتروشیمی / مخازن)",
                    equipTypeFilter = "proc",
                    items = listOf(
                        ChecklistItemDef("p1", "گیره‌ها، قرقره‌ها و کابل‌های هم‌بندی تانکر و بارگیری سیالات قابل اشتعال سالم و پیوسته است", "NFPA 77 — API RP 2003"),
                        ChecklistItemDef("p2", "گلندها و اتصالات ارت داخلی و خارجی تجهیزات ضدانفجار متناسب با Zone 1/2 اجرا شده است", "IEC 60079-14"),
                        ChecklistItemDef("p3", "فلنج‌ها و خطوط لوله حاوی مواد قابل اشتعال دارای جامپر هم‌بندی مطمئن و بدون رنگ‌خوردگی زیر پیچ هستند", "API RP 2003"),
                        ChecklistItemDef("p4", "مخازن ذخیره، اسکله‌ها، پمپ‌های انتقال و کف‌های ضدجرقه به شبکه ارت مستقل هم‌بندی شده‌اند", "NFPA 77")
                    )
                ),
                ChecklistSectionDef(
                    title = "۶. سیستم صاعقه‌گیر (LPS)، برق‌گیر (SPD) و پست‌های برق",
                    equipTypeFilter = "ind,pwr,com",
                    items = listOf(
                        ChecklistItemDef("l1", "هادی‌های نزولی صاعقه‌گیر بدون خم‌های حاد (<۹۰ درجه) و مجهز به کلمپ آزمون (Test Clamp) هستند", "IEC 62305-3"),
                        ChecklistItemDef("l1b", "پوشش حفاظتی میله‌ها/قفس فارادی بام (روش کره غلتان / زاویه حفاظت) کل سازه را پوشش می‌دهد", "IEC 62305-3"),
                        ChecklistItemDef("l2", "برق‌گیرها (SPD) کلاس I/II سالم، دارای نشانگر سبز و فیوز پشتیبان استاندارد هستند", "IEC 62305-4"),
                        ChecklistItemDef("l3", "فاصله جداسازی (Separation Distance) سیستم صاعقه‌گیر از کولرها، دودکش و تجهیزات بام رعایت شده است", "IEC 62305-3")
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
                TestTemplateDef("ولتاژ باتری پشتیبان پنل در حالت قطع برق اصلی", "V", ">=", "24", "alarm"),
                TestTemplateDef("زمان تعویض خودکار تغذیه پنل به باتری بک‌آپ", "s", "<=", "5", "alarm"),
                TestTemplateDef("ولتاژ خط زون / لوپ SLC در حالت عادی", "V", ">=", "18", "alarm"),
                TestTemplateDef("زمان پاسخ دتکتور دود / حرارت با اسپری و هیتر تست", "s", "<=", "30", "alarm"),
                TestTemplateDef("تراز صدای آژیر حریق در دورترین نقطه و داخل اتاق‌ها", "dB", ">=", "65", "alarm"),
                TestTemplateDef("فشار استاتیک خط اصلی اطفاء (نگهداری توسط Jockey)", "bar", ">=", "6", "sprinkler"),
                TestTemplateDef("عملکرد روشن/خاموش اتوماتیک پمپ جوکی در فشار ست", "", "manual", "تنظیم صحیح بدون نوسان", "sprinkler"),
                TestTemplateDef("دبی و فشار پمپ اصلی (الکتروپمپ) در تست جریان", "bar", ">=", "5.5", "sprinkler"),
                TestTemplateDef("فشار انتهایی جعبه هیدرانت / شیر تست انتهای خط اسپرینکلر", "bar", ">=", "4.5", "sprinkler"),
                TestTemplateDef("زمان استارت خودکار پمپ دیزل / الکتروپمپ با افت فشار", "s", "<=", "10", "sprinkler"),
                TestTemplateDef("ولتاژ باتری استارت پمپ دیزل آتش‌نشانی", "V", ">=", "24", "sprinkler"),
                TestTemplateDef("تست عملکرد بدون وقفه پمپ دیزل و پایداری دمای موتور", "", "manual", "کارکرد پایدار بدون نشتی و آلارم", "sprinkler"),
                TestTemplateDef("تست عملکرد سوئیچ جریان (Flow Switch) و ارسال آلارم به پنل", "", "manual", "ارسال آلارم صحیح", "sprinkler"),
                TestTemplateDef("تست هیدرواستاتیک شیلنگ‌های جعبه‌های آتش‌نشانی (F-Box)", "bar", ">=", "12", "sprinkler"),
                TestTemplateDef("روشنایی چراغ اضطراری و تابلوهای خروج در مسیر فرار", "lux", ">=", "10", ""),
                TestTemplateDef("فشار گیج خاموش‌کننده‌های پودر و گاز در ناحیه سبز", "", "manual", "در محدوده سبز", "extinguisher"),
                TestTemplateDef("تست وزنی کپسول CO2 (درصد کاهش وزن مجاز)", "%", "<=", "10", "extinguisher"),
                TestTemplateDef("بررسی اعتبار تاریخ شارژ و تست هیدرواستاتیک ۵ ساله کپسول‌ها", "", "manual", "معتبر و دارای پلمب", "extinguisher")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. پنل مرکزی، دتکتورها، شستی‌ها و سیم‌کشی اعلام حریق",
                    equipTypeFilter = "alarm",
                    items = listOf(
                        ChecklistItemDef("f1", "پنل مرکزی فاقد خطای Fault/Disable بوده و نقشه زون‌بندی خوانا در کنار پنل نصب است", "NFPA 72 — مبحث ۳"),
                        ChecklistItemDef("f1b", "باتری پشتیبان پنل ظرفیت کارکرد ۲۴ ساعته آماده و ۳۰ دقیقه آلارم را دارد", "NFPA 72 — BS 5839"),
                        ChecklistItemDef("f2", "شستی‌های اعلام حریق در مسیرهای خروج در ارتفاع ۱.۴ متری بدون مانع و دارای شیشه سالم‌اند", "NFPA 72"),
                        ChecklistItemDef("f2b", "کابل‌کشی اعلام حریق از نوع مقاوم در برابر حریق (Fire Resistant) با بست‌های فلزی و عاری از چسب برق است", "BS 5839-1"),
                        ChecklistItemDef("f2c", "دتکتورها فاقد پوشش رنگ/پلاستیک بوده و فاصله ۵۰cm از دیوار و دریچه تهویه رعایت شده است", "NFPA 72")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. پمپ‌خانه آتش‌نشانی، مخزن ذخیره و شبکه اسپرینکلر / هیدرانت",
                    equipTypeFilter = "sprinkler",
                    items = listOf(
                        ChecklistItemDef("f3", "شیرهای کنترلی (OS&Y) خط مکش و رانش کاملاً باز، قفل‌شده یا متصل به سوپرویزوری سوئیچ هستند", "NFPA 13 / 25"),
                        ChecklistItemDef("f4", "مخزن ذخیره آب آتش‌نشانی پر، دارای نشانگر سطح، شناور سالم و لوله‌کشی مستقل از مصرفی است", "NFPA 20 — NFPA 22"),
                        ChecklistItemDef("f4a", "الکتروپمپ اصلی، جوکی‌پمپ و دیزل‌پمپ روی حالت Auto قرار داشته و سوخت دیزل بیش از ۷۵٪ پر است", "NFPA 20 / 25"),
                        ChecklistItemDef("f4b", "فاصله آزاد حداقل ۴۵ سانتی‌متر زیر سر اسپرینکلرها رعایت شده و سر اسپرینکلرها رنگ‌نشده‌اند", "NFPA 13"),
                        ChecklistItemDef("f4c", "جعبه‌های آتش‌نشانی (F-Box) و هیدرانت‌های محوطه دارای شیلنگ سالم، نازل برنجی، آچار و تست دوره‌ای هستند", "NFPA 14"),
                        ChecklistItemDef("f4d", "آچار تعویض و حداقل ۶ عدد سر اسپرینکلر زاپاس در کابینت پمپ‌خانه موجود و سیامی ورودی آتش‌نشانی آزاد است", "NFPA 13 / 14")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. خاموش‌کننده‌های دستی و چرخ‌دار",
                    equipTypeFilter = "extinguisher",
                    items = listOf(
                        ChecklistItemDef("f5", "کپسول‌های آتش‌نشانی دارای برچسب شارژ معتبر، پین پلمب، نازل و شیلنگ بدون ترک‌خوردگی‌اند", "NFPA 10"),
                        ChecklistItemDef("f5b", "نوع ماده خاموش‌کننده (پودر، CO2، فوم، بیوورسال) متناسب با کلاس خطر حریق هر بخش انتخاب شده است", "NFPA 10 — ISIRI 18118"),
                        ChecklistItemDef("f5c", "کپسول‌ها روی پایه دیواری/استند استاندارد در ارتفاع ۱ تا ۱.۵ متر نصب و با تابلوی راهنما مشخص شده‌اند", "مبحث ۳ — NFPA 10"),
                        ChecklistItemDef("f5d", "شعاع دسترسی تا نزدیک‌ترین خاموش‌کننده مطابق مقررات (حداکثر ۱۵ تا ۲۳ متر) رعایت شده است", "NFPA 10")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. راه‌های خروج، درب‌های فرار، روشنایی و کنترل دود",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("f6", "چراغ‌های خروج اضطراری و تابلوهای EXIT در راهروها، پاگردها و بالای درب‌ها روشن و فعال‌اند", "مبحث ۳ — NFPA 101"),
                        ChecklistItemDef("f7", "درب‌های خروج اضطراری مقاوم در برابر حریق بوده، به سمت خروج باز شده و مجهز به پنیک‌بار بدون قفل زنجیری هستند", "NFPA 101 — مبحث ۳"),
                        ChecklistItemDef("f7b", "راه‌پله فرار عاری از هرگونه انبارش، کابل‌کشی غیرمجاز و مواد قابل اشتعال است", "مبحث ۳"),
                        ChecklistItemDef("f7c", "سیستم فشار مثبت راه‌پله (Pressurization) یا اگزاست دود در حالت فرمان اعلام حریق فعال می‌شود", "NFPA 92 — مبحث ۳"),
                        ChecklistItemDef("f7d", "نقشه راه‌های خروج اضطراری و محل تجمع ایمن (Muster Point) در طبقات نصب شده است", "ISO 23601")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. سیستم‌های اطفاء اتوماتیک ویژه (اتاق سرور / هود صنعتی)",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("f8", "سیستم اطفاء گازی اتاق سرور/تابلو برق (FM200/IG/CO2) دارای آژیر پیش‌اخطار، تایمر و شاسی Hold/Abort است", "NFPA 2001"),
                        ChecklistItemDef("f9", "سیستم اطفاء هود آشپزخانه صنعتی دارای قطع‌کن خودکار گاز/برق، کلید دستی و پتوی نسوز است", "NFPA 96 / 17A")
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
                TestTemplateDef("تست بار دینامیک (110% SWL) و عملکرد ترمزها", "ton", ">=", "0", ""),
                TestTemplateDef("تست بار استاتیک (125% SWL) به مدت ۱۰ دقیقه", "ton", ">=", "0", "overhead,mobile"),
                TestTemplateDef("میزان افت بار در تست نگهداشت استاتیک (۱۰ دقیقه)", "mm", "<=", "0", "overhead,mobile"),
                TestTemplateDef("خیز تیر اصلی زیر بار نامی (نسبت به دهانه L/800)", "mm", "<=", "15", "overhead"),
                TestTemplateDef("لقی و سایش دهانه قلاب (درصد افزایش نسبت به اسم)", "%", "<=", "10", ""),
                TestTemplateDef("لقی شفت، سایش زین و آزمون غیرمخرب قلاب (NDT: PT/MT)", "", "manual", "فاقد ترک و تغییر شکل", ""),
                TestTemplateDef("تعداد مفتول بریده سیم‌بکسل در طول یک گام (6d)", "عدد", "<=", "3", "overhead,mobile"),
                TestTemplateDef("کاهش قطر سیم‌بکسل بر اثر سایش و خوردگی", "%", "<=", "7", "overhead,mobile"),
                TestTemplateDef("هم‌محوری و انحراف طولی حرکت پل و کالسکه روی ریل", "mm", "<=", "10", "overhead"),
                TestTemplateDef("ضخامت شاخک لیفتراک در پاشنه (% از ضخامت اولیه)", "%", ">=", "90", "forklift"),
                TestTemplateDef("سایش پاشنه شاخک لیفتراک (حداکثر کاهش مجاز)", "%", "<=", "10", "forklift"),
                TestTemplateDef("تست افت فشار جک دکل با بار نامی در ۱۰ دقیقه", "mm", "<=", "25", "forklift"),
                TestTemplateDef("عملکرد ترمز سرویس و ترمز پارک لیفتراک در شیب ۱۵٪", "", "manual", "توقف و نگهداشت کامل", "forklift"),
                TestTemplateDef("عملکرد لیمیت‌سوئیچ بالا/پایین، Anti-Two-Block و E-Stop", "", "manual", "توقف ایمن بدون لغزش", ""),
                TestTemplateDef("عملکرد شاخص لحظه بار و گشتاور (LMI / RCI)", "", "manual", "هشدار دقیق در ۹۰٪ و قطع در ۱۰۵٪", "mobile"),
                TestTemplateDef("مقاومت ارت ریل و بدنه جرثقیل سقفی", "Ω", "<=", "0.1", "overhead")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مدارک فنی، ظرفیت اسمی، سیم‌بکسل و اتصالات باربرداری",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("lf1", "پلاک ظرفیت (SWL)، جدول بار (Load Chart)، دفترچه تعمیرات و گواهینامه اپراتور موجود است", "ASME B30.2 / B56.1"),
                        ChecklistItemDef("lf2", "سیم‌بکسل / زنجیر بالابر فاقد پارگی مفتول بیش از حد مجاز، له‌شدگی (Birdcaging) یا پیچ‌خوردگی است", "ISO 4309"),
                        ChecklistItemDef("lf2b", "شیار قرقره‌ها و درام بدون سایش نامتقارن بوده و حداقل ۳ دور سیم‌بکسل رزرو روی درام باقی است", "ASME B30.2"),
                        ChecklistItemDef("lf2c", "بست انتهای سیم‌بکسل (گوه/کرپی/پرس)، شگل‌ها و اسلینگ‌ها دارای تگ ظرفیت و سلامت کامل‌اند", "ASME B30.26"),
                        ChecklistItemDef("lf2d", "سازه اصلی، تیرها، جوش‌ها، پیچ‌های اتصال و ریل‌ها فاقد ترک، خمش یا شل‌شدگی‌اند", "FEM 1.001 — ISO 9927")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. قلاب، ترمزها، لیمیت‌سوئیچ‌ها و کنترل جرثقیل",
                    equipTypeFilter = "overhead,mobile",
                    items = listOf(
                        ChecklistItemDef("lf3", "قلاب دارای ضامن ایمنی (Safety Latch) فنردار سالم، بلبرینگ روان و بدون ترک سطحی است", "ASME B30.10"),
                        ChecklistItemDef("lf4", "کلید توقف اضطراری (E-Stop)، قطع‌کن حد بالا/پایین و سیستم Anti-Two-Block فعال است", "ASME B30.2 / B30.5"),
                        ChecklistItemDef("lf4a", "محدودکننده اضافه‌بار (Overload Limiter) و لیمیت‌سوئیچ انتهای مسیر پل و کالسکه سالم و تنظیم‌اند", "ASME B30.2"),
                        ChecklistItemDef("lf4b", "ریموت کنترل / پندنت دارای برچسب جهت حرکت واضح، استرین‌ریلیف کابل و آژیر اخطار حرکت است", "ASME B30.16"),
                        ChecklistItemDef("lf4c", "ضربه‌گیرهای انتهای ریل (End Stops / Buffers) و خط برق‌رسان/فستون عایق‌بندی سالم دارند", "آیین‌نامه وسایل باربری"),
                        ChecklistItemDef("lf4d", "ترمزهای الکترومغناطیسی/هیدرولیکی بالابر و ترولی بدون سایش لنت و نشتی روغن عمل می‌کنند", "ASME B30.2")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. الزامات اختصاصی جرثقیل موبایل و تاورکرین",
                    equipTypeFilter = "mobile",
                    items = listOf(
                        ChecklistItemDef("lf4e", "جک‌های تعادل (Outriggers)، قفل جک‌ها و صفحات زیرجک روی بستر مستحکم مستقر و بدون نشتی‌اند", "ASME B30.5"),
                        ChecklistItemDef("lf4f", "نشانگر زاویه/طول بوم، تراز و سیستم نمایشگر گشتاور (LMI) دارای کالیبراسیون معتبر است", "ASME B30.5"),
                        ChecklistItemDef("lf4g", "بوق، آینه، دوربین دید نقطه کور، کپسول اطفای داخل کابین و گارد خطوط برق هوایی موجود است", "OSHA 1926.1400"),
                        ChecklistItemDef("lf4h", "در تاورکرین، بادسنج (آنمومتر)، چراغ هشدار هوانوردی و پیچ‌های پایه و سکشن‌ها کنترل شدند", "EN 14439")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. الزامات اختصاصی لیفتراک و ریچتراک",
                    equipTypeFilter = "forklift",
                    items = listOf(
                        ChecklistItemDef("lf5", "کمربند ایمنی، سنسور صندلی، حفاظ بالاسری (FOPS) و توری تکیه‌گاه بار (Load Backrest) سالم‌اند", "ASME B56.1"),
                        ChecklistItemDef("lf6", "شاخک‌ها بدون ترک جوش، انحراف ارتفاع نوک و دارای پین قفل سالم روی کریج هستند", "ISO 5057"),
                        ChecklistItemDef("lf7", "ترمز دستی و پایی، فرمان‌پذیری، شیلنگ‌های دکل و زنجیرهای دکل بدون نشتی و پارگی‌اند", "ASME B56.1"),
                        ChecklistItemDef("lf7b", "چراغ جلو/عقب، چراغ گردان، چراغ خط آبی اخطار (Blue Spot)، بوق دنده‌عقب و آینه سالم‌اند", "OSHA 1910.178"),
                        ChecklistItemDef("lf7c", "تایرها بدون بریدگی عمیق/فشار نامتوازن بوده و در لیفتراک برقی باتری/پلاگ بدون سولفات و نشتی است", "ASME B56.1")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. ایمنی محیط کار و عملیات باربرداری (Rigging)",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("lf8", "مسیر حرکت لیفتراک خط‌کشی‌شده و از معبر عابرین پیاده و نقاط کور تفکیک شده است", "OSHA 1910.178"),
                        ChecklistItemDef("lf9", "عملیات جرثقیل تحت هدایت علامت‌دهنده مجاز (Rigger) و بدون عبور بار از بالای سر افراد انجام می‌شود", "ASME B30")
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
                TestTemplateDef("تست عملکرد پاراشوت (تدریجی/آنی) و گاورنر در سرعت تریپ", "", "manual", "قفل مطمئن کابین بدون ضربه مخرب", "traction,hydraulic"),
                TestTemplateDef("تست نجات اضطراری (Blackout / UPS / چرخ دستی)", "", "manual", "تراز شدن و باز شدن درب", "traction,hydraulic"),
                TestTemplateDef("فاصله لبه آستانه درب طبقه تا آستانه کابین", "mm", "<=", "35", "traction,hydraulic"),
                TestTemplateDef("هم‌ترازی کف کابین با کف طبقه در توقف (Leveling)", "mm", "<=", "10", "traction,hydraulic"),
                TestTemplateDef("نیروی قفل مکانیکی و کنتاکت ایمنی درب طبقات", "", "manual", "قطع فوری مدار ایمنی", "traction,hydraulic"),
                TestTemplateDef("تست اضافه بار (Overload 110% ظرفیت)", "", "manual", "بوق هشدار و جلوگیری از حرکت", "traction,hydraulic"),
                TestTemplateDef("تست شیر ترکیدگی لوله (Rupture Valve) و یک‌طرفه هیدرولیک", "", "manual", "توقف ایمن بدون سقوط", "hydraulic"),
                TestTemplateDef("روشنایی داخل کابین در حالت عادی", "lux", ">=", "100", "traction,hydraulic"),
                TestTemplateDef("روشنایی موتورخانه و کف چاهک", "lux", ">=", "200", ""),
                TestTemplateDef("تراز صدای داخل کابین در حین حرکت", "dB", "<=", "65", "traction,hydraulic"),
                TestTemplateDef("مقاومت عایقی مدارهای قدرت و فرمان تابلو", "MΩ", ">=", "0.5", ""),
                TestTemplateDef("مقاومت ارت بدنه تابلو، موتور و ریل‌های راهنما", "Ω", "<=", "0.1", ""),
                TestTemplateDef("فاصله دندانه شانه تا پله پله‌برقی (Comb Plate)", "mm", "<=", "4", "escalator"),
                TestTemplateDef("تست مسافت ترمز اضطراری پله‌برقی در حالت بی‌باری", "", "manual", "در بازه استاندارد EN 115", "escalator")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. موتورخانه، تابلو فرمان و سیستم نجات",
                    equipTypeFilter = "traction,hydraulic",
                    items = listOf(
                        ChecklistItemDef("el1", "درب موتورخانه فلزی با قفل مناسب، تهویه، روشنایی ۲۰۰ لوکس و نبود لوله‌کشی غیرمرتبط برقرار است", "EN 81-20 — ISIRI 6303"),
                        ChecklistItemDef("el1b", "کلید قطع اصلی قدرت، کلید روشنایی چاه و تابلو دارای برچسب فاز/ارت و کپسول CO2 در ورودی است", "ISIRI 6303-1"),
                        ChecklistItemDef("el2", "مخزن روغن، شیلنگ فشار قوی، فشارسنج و شیر پایین‌آورنده دستی هیدرولیک سالم و بدون نشتی است", "EN 81-20"),
                        ChecklistItemDef("el2b", "حفاظ فلکه کششی/هرزگرد، گاورنر، پلمب گاورنر و دستورالعمل نجات اضطراری روی تابلو نصب است", "ISIRI 6303"),
                        ChecklistItemDef("el2c", "لنت‌های ترمز موتور و سطح روغن گیربکس سالم بوده و کنترل فاز و حفاظت حرارتی موتور فعال‌اند", "EN 81-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. چاه، ریل‌ها، سیم‌بکسل‌ها و چاهک",
                    equipTypeFilter = "traction,hydraulic",
                    items = listOf(
                        ChecklistItemDef("el3b", "سیم‌بکسل‌های کششی و گاورنر فاقد زنگ‌زدگی و مفتول بریده بوده و کشش بین رشته‌ها یکنواخت است", "EN 81-20 — ISO 4344"),
                        ChecklistItemDef("el3c", "ریل‌های راهنمای کابین و وزنه تعادل تراز و روغن‌کاری‌شده و حفاظ وزنه تعادل در چاهک نصب است", "ISIRI 6303-1"),
                        ChecklistItemDef("el4", "ضربه‌گیرهای چاهک (Buffers)، کلید توقف اضطراری چاهک و نردبان دسترسی سالم و در دسترس‌اند", "ISIRI 6303"),
                        ChecklistItemDef("el4c", "تراول‌کابل، میکروسوئیچ‌های حد بالا/پایین (Overtravel) و روشنایی داخل چاه در کل مسیر سالم‌اند", "EN 81-20"),
                        ChecklistItemDef("el4d", "سقف کابین دارای نرده محافظ، کلید حرکت رویزیون (Inspection) و کلید توقف اضطراری سالم است", "EN 81-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. کابین، درب‌های طبقات و ایمنی مسافر",
                    equipTypeFilter = "traction,hydraulic",
                    items = listOf(
                        ChecklistItemDef("el3", "تلفن/اینترکام اضطراری به نگهبانی، زنگ اخبار و روشنایی اضطراری کابین در قطع برق فعال می‌شود", "EN 81-20"),
                        ChecklistItemDef("el4b", "چشمی / پرده نوری درب کابین سالم بوده و فشار بسته شدن درب‌ها خطر گیرکردن ندارد", "EN 81-20"),
                        ChecklistItemDef("el4e", "قفل مکانیکی و کنتاکت تمام درب‌های طبقات و کلید مثلثی بازگشایی اضطراری سالم و بدون پل کردن است", "ISIRI 6303-1"),
                        ChecklistItemDef("el4f", "پلاک ظرفیت (نفر/کیلوگرم)، پلاک استاندارد و برچسب عدم استفاده هنگام حریق داخل کابین نصب است", "مبحث ۱۵"),
                        ChecklistItemDef("el4g", "دیواره و کف کابین، تهویه کابین و شیشه‌های سکوریت درب‌ها بدون ترک و لقی هستند", "EN 81-20")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. ایمنی پله‌برقی و پیاده‌رو متحرک",
                    equipTypeFilter = "escalator",
                    items = listOf(
                        ChecklistItemDef("el5", "شاسی توقف اضطراری بالا و پایین، براش دامنه‌ها و کنتاکت دستگیره متحرک (Handrail) فعال است", "EN 115-1"),
                        ChecklistItemDef("el6", "هم‌زمانی سرعت دستگیره و پله و سلامت صفحه‌شانه ورودی و خروجی (Comb Plate) بدون شکستگی کنترل شد", "EN 115-1"),
                        ChecklistItemDef("el7", "سنسور تشخیص افتادگی پله (Missing Step) و حفاظ تقاطع سقف (Deflector) نصب و سالم است", "EN 115-1"),
                        ChecklistItemDef("el8", "خط‌کشی زرد ایمنی حاشیه پله‌ها، روشنایی زیر پله و تابلوهای راهنمای ایمنی مسافر نصب هستند", "EN 115-1")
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
                TestTemplateDef("حداقل ضخامت اندازه‌گیری شده بدنه (UT Grid)", "mm", ">=", "4", ""),
                TestTemplateDef("حداقل ضخامت کله‌گی / عدسی‌ها (UT)", "mm", ">=", "4", "air_vessel,steam_boiler"),
                TestTemplateDef("اختلاف ضخامت با حداقل ضخامت محاسباتی مجاز (t_min)", "mm", ">=", "0.5", ""),
                TestTemplateDef("نرخ خوردگی سالانه برآوردی (Corrosion Rate)", "mm/yr", "<=", "0.25", ""),
                TestTemplateDef("فشار تنظیم شیر اطمینان (PSV Set Pressure)", "bar", "<=", "12", "air_vessel,steam_boiler"),
                TestTemplateDef("تست بازشدگی مجدد (Pop Test) و نشست شیر اطمینان", "", "manual", "بازشدن در فشار ست بدون نشتی", "air_vessel,steam_boiler"),
                TestTemplateDef("فشار قطع پرشرسوئیچ بالا و پایین", "bar", "<=", "10", "air_vessel,steam_boiler"),
                TestTemplateDef("خطای فشارسنج نصب‌شده نسبت به مانومتر مرجع", "%", "<=", "2", ""),
                TestTemplateDef("فشار تست هیدرواستاتیک (ضریب ۱.۳ تا ۱.۵ فشار طراحی)", "bar", ">=", "0", ""),
                TestTemplateDef("مدت زمان نگهداشت فشار تست هیدرواستاتیک بدون افت", "min", ">=", "30", ""),
                TestTemplateDef("آزمون غیرمخرب جوش‌ها و نازل‌ها (PT / MT / UT)", "", "manual", "فاقد ترک و ناپیوستگی", ""),
                TestTemplateDef("تست نشتی اتصالات و فلنج‌ها با کف صابون در فشار کاری", "", "manual", "بدون نشتی", ""),
                TestTemplateDef("مقاومت ارت هم‌بندی مخزن و سکو", "Ω", "<=", "1", "")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. شناسنامه فنی، پلاک مشخصات و بازرسی بدنه و جوش",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("pr1", "پلاک مشخصات سازنده (فشار و دمای طراحی، ضخامت اسمی، سال ساخت) خوانا و شناسنامه موجود است", "API 510 — ASME VIII"),
                        ChecklistItemDef("pr1b", "نقشه نقاط ضخامت‌سنجی (TML) و سوابق تعمیرات و بازرسی‌های دوره‌ای ثبت و به‌روز است", "API 510"),
                        ChecklistItemDef("pr2", "بدنه و عدسی‌ها فاقد خوردگی حفره‌ای (Pitting)، فرورفتگی، تاول و نشتی است", "API 510"),
                        ChecklistItemDef("pr2b", "خطوط جوش طولی، محیطی، نازل‌ها، پیچ و مهره فلنج‌ها بدون ترک، آندرکات یا خوردگی‌اند", "ASME Sec VIII Div.1"),
                        ChecklistItemDef("pr2c", "پایه‌ها، سدل‌ها، بولت‌های مهاری فونداسیون و رنگ/عایق ضدزنگ مخزن سالم است", "API 510")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. شیرهای اطمینان (PSV)، مانومتر و کنترل فشار",
                    equipTypeFilter = "air_vessel,steam_boiler",
                    items = listOf(
                        ChecklistItemDef("pr3", "شیر اطمینان دارای گواهی کالیبراسیون، پلمب معتبر، ظرفیت کافی و مسیر تخلیه ایمن به بیرون است", "API 520 / 576"),
                        ChecklistItemDef("pr3b", "هیچ شیر قطع‌کن (Isolation Valve) در مسیر بین مخزن و شیر اطمینان نصب نشده است", "ASME VIII — API 576"),
                        ChecklistItemDef("pr4", "شیر تخلیه کندانس و رطوبت (Drain) در پایین‌ترین نقطه کف مخزن بدون گرفتگی و فعال است", "ISIRI 18132"),
                        ChecklistItemDef("pr4b", "پرشرسوئیچ قطع کمپرسور در زیر فشار تنظیم PSV عمل کرده و مانومتر دارای خط قرمز حد مجاز است", "API 576 — ISIRI 18132"),
                        ChecklistItemDef("pr4c", "شیر سه‌راهه تست زیر مانومتر و سپراتور رطوبت/روغن در مسیر هوای فشرده موجود است", "ISIRI 18132")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. الزامات ویژه دیگ‌های بخار و ظروف پخت / اتوکلاو",
                    equipTypeFilter = "steam_boiler",
                    items = listOf(
                        ChecklistItemDef("pr4d", "اینترلاک مکانیکی و فشار درب اتوکلاو/ظروف پخت مانع باز شدن درب هنگام وجود فشار باقیمانده می‌شود", "ASME PVHO — OSHA"),
                        ChecklistItemDef("pr4e", "سیستم دبل کنترل سطح آب (LWCO)، عایق حرارتی لوله‌های بخار و تله‌های بخار (Steam Trap) سالم‌اند", "ASME Sec I"),
                        ChecklistItemDef("pr4f", "سختی‌سنجی آب ورودی، بلودان و شیشه آب‌نمای محافظ‌دار مطابق دستورالعمل انجام می‌شود", "ISIRI 7911")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. مخازن ذخیره اتمسفریک و حوضچه مهار نشت (دایک)",
                    equipTypeFilter = "storage_tank",
                    items = listOf(
                        ChecklistItemDef("pr5", "شیر تنفسی (PV Vent)، شعله‌گیر (Flame Arrester) و دریچه اضطراری بام مخزن سالم است", "API 653 — API 2000"),
                        ChecklistItemDef("pr5b", "دایک (Bund Wall) پیرامونی سالم بوده، ظرفیت ۱۱۰٪ بزرگ‌ترین مخزن را دارد و شیر تخلیه آن بسته است", "NFPA 30 — API 653"),
                        ChecklistItemDef("pr6", "نردبان دسترسی، سکو، هندریل سقف و اتصال ارت بدنه و سقف شناور/ثابت سالم است", "API 653"),
                        ChecklistItemDef("pr6b", "لول‌سنج (Level Gauge) خوانا و آلارم سرریز (High-High Level Alarm) روی مخزن فعال است", "API 2350")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. هم‌بندی الکتریکی و علائم ایمنی محیطی",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("pr7", "بدنه مخزن و جامپر فلنج‌های سیالات قابل اشتعال به شبکه ارت هم‌بندی متصل است", "NFPA 77"),
                        ChecklistItemDef("pr8", "تابلوی هشدار مشخصات سیال، حریم ایمنی و کپسول اطفای متناسب در مجاورت مخزن نصب است", "آیین‌نامه ظروف تحت فشار")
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
                TestTemplateDef("غلظت گاز مونوکسید کربن (CO) در دودکش", "ppm", "<=", "200", ""),
                TestTemplateDef("غلظت NOx در گاز دودکش", "ppm", "<=", "120", ""),
                TestTemplateDef("راندمان احتراق مشعل (آنالیز احتراق)", "%", ">=", "82", ""),
                TestTemplateDef("دمای گاز دودکش خروجی در بار کامل", "°C", "<=", "250", ""),
                TestTemplateDef("مکش و فشار منفی دودکش (Draft Test)", "", "manual", "مکش مثبت بدون پس‌زدن دود", ""),
                TestTemplateDef("فشار منظم گاز ورودی پس از رگولاتور", "mbar", "<=", "25", "gas_train"),
                TestTemplateDef("زمان تریپ و قطع مشعل با افت یا افزایش فشار گاز", "s", "<=", "3", "gas_train"),
                TestTemplateDef("تست تریپ دتکتور گاز در ۲۰٪ LEL و قطع شیر برقی", "", "manual", "قطع فوری جریان گاز", "gas_train"),
                TestTemplateDef("تست نشتی رگولاتور و شیرهای برقی دوگانه قطار گاز", "", "manual", "بدون نشتی و افت فشار", "gas_train"),
                TestTemplateDef("زمان واکنش قطع شعله مشعل (فتوسل / میله یون)", "s", "<=", "3", ""),
                TestTemplateDef("عملکرد قطع‌کن کم‌آبی (LWCO) و آلارم سطح پایین", "", "manual", "قطع ایمن مشعل", "steam"),
                TestTemplateDef("کنترل حد بالای دمای آب (High Limit Aquastat)", "°C", "<=", "95", "hot_water"),
                TestTemplateDef("دمای سطح خارجی جداره عایق‌شده دیگ", "°C", "<=", "55", "steam,hot_water"),
                TestTemplateDef("تست بازشدن دستی/عملکرد شیر اطمینان دیگ و منبع", "", "manual", "بدون گرفتگی و نشتی", "steam,hot_water"),
                TestTemplateDef("مقاومت ارت بدنه دیگ‌ها، مشعل‌ها، پمپ‌ها و تابلو", "Ω", "<=", "0.1", "")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. تهویه هوا، دودکش و ایمنی عمومی موتورخانه",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("br1", "دریچه تامین هوای تازه احتراق با مساحت استاندارد باز و بدون مسدودشدگی موجود است", "مبحث ۱۴ و ۱۷"),
                        ChecklistItemDef("br1b", "قطر، شیب، آب‌بندی و عایق دودکش و کلاهک H با ارتفاع استاندارد بالای بام اجرا شده است", "مبحث ۱۷ — NFPA 54"),
                        ChecklistItemDef("br1c", "شیر قطع دستی اضطراری گاز و کلید قطع برق اضطراری موتورخانه در بیرون درب ورودی نصب است", "مبحث ۱۴ و ۱۷"),
                        ChecklistItemDef("br1d", "درب موتورخانه مقاوم در برابر حریق و خودبسته‌شو بوده و موتورخانه فاقد انبارش مواد قابل اشتعال است", "مبحث ۳ — مبحث ۱۴"),
                        ChecklistItemDef("br1e", "کف موتورخانه تمیز، بدون آب‌گرفتگی/نشت روغن و مجهز به کف‌شوی یا پمپ کف‌کش است", "مبحث ۱۴")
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
                        ChecklistItemDef("br2e", "لوله‌کشی گاز با رنگ استاندارد زرد، دارای بست محکم و عاری از هرگونه نشتی در اتصالات است", "مبحث ۱۷")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. دیگ بخار، دیگ آبگرم، منبع انبساط و لوله‌کشی",
                    equipTypeFilter = "steam,hot_water",
                    items = listOf(
                        ChecklistItemDef("br3", "شیر اطمینان دیگ و منبع کوئل‌دار دارای پلمب معتبر، بدون شیر قطع زیرین و با لوله تخلیه ایمن به کف‌شوی است", "ASME I / IV"),
                        ChecklistItemDef("br3b", "ترموستات کار، ترموستات حدی (High Limit) و دماسنج/فشارسنج‌های دیگ سالم و کالیبره‌اند", "مبحث ۱۴ — ISIRI 7911"),
                        ChecklistItemDef("br5", "شیشه آب‌نما (Sight Glass) با حفاظ شیشه‌ای و شیر بلودان در دیگ بخار سالم و رسوب‌زدایی شده است", "ISIRI 7911"),
                        ChecklistItemDef("br5b", "منبع انبساط باز/بسته، لوله سرریز، خط تعادل فشار و شیر هواگیری اتوماتیک سالم است", "مبحث ۱۴"),
                        ChecklistItemDef("br5c", "کوپلینگ پمپ‌ها دارای گارد حفاظتی، لوله‌های بخار/داغ عایق‌کاری‌شده و سختی‌گیر در مدار است", "آیین‌نامه حفاظت فنی")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. تابلو برق موتورخانه، روشنایی اضطراری و اطفاء حریق",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("br2b", "تجهیزات الکتریکی و تابلو برق موتورخانه دارای IP مناسب، کلید محافظ جان (RCD) و ارت بدنه هستند", "مبحث ۱۳ و ۱۴"),
                        ChecklistItemDef("br4", "روشنایی اضطراری و مدار دتکتور گاز مستقل از کلید قطع اضطراری پمپ‌ها/مشعل عمل می‌کنند", "مبحث ۳ و ۱۳"),
                        ChecklistItemDef("br6", "کپسول آتش‌نشانی پودر و CO2 استاندارد در ورودی موتورخانه نصب و دستورالعمل بهره‌برداری نصب است", "مبحث ۳ — NFPA 10")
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
                TestTemplateDef("حداکثر دمای نقاط اتصال شین‌ها و کلیدها در ترموگرافی", "°C", "<=", "70", ""),
                TestTemplateDef("حداکثر دمای کابل‌های قدرت و سرکابل‌ها در ترموگرافی", "°C", "<=", "65", ""),
                TestTemplateDef("اختلاف دمای بین فازها در نقاط مشابه (ΔT)", "°C", "<=", "15", ""),
                TestTemplateDef("عدم تعادل ولتاژ بین سه فاز", "%", "<=", "2", "lv,gen"),
                TestTemplateDef("عدم تعادل جریان بین سه فاز در بار کاری", "%", "<=", "10", "lv"),
                TestTemplateDef("اعوجاج هارمونیک کل ولتاژ (THD-V)", "%", "<=", "5", "lv,mv"),
                TestTemplateDef("ضریب توان (Power Factor) در خروجی تابلوی خازنی", "", ">=", "0.9", "lv"),
                TestTemplateDef("مقاومت عایقی شین‌باس و فیدرها (1000V DC)", "MΩ", ">=", "10", "lv"),
                TestTemplateDef("مقاومت عایقی سیم‌پیچ و سلول فشار متوسط (2500V DC)", "MΩ", ">=", "100", "mv"),
                TestTemplateDef("زمان قطع کلید حفاظت نشتی جریان (RCD 30mA)", "ms", "<=", "40", "lv"),
                TestTemplateDef("مقاومت ارت بدنه تابلو، سینی و درب لولادار", "Ω", "<=", "0.1", ""),
                TestTemplateDef("مقاومت اتصال ارت نول ترانسفورماتور و بدنه پست MV", "Ω", "<=", "2", "mv"),
                TestTemplateDef("تست عملکرد رله اضافه‌جریان و ارت‌فالت (50/51/50N) سلول MV", "", "manual", "تریپ صحیح با تزریق ثانویه", "mv"),
                TestTemplateDef("زمان سوئیچ چنج‌اور اتوماتیک ژنراتور / ATS / UPS", "s", "<=", "10", "gen")
            ),
            sections = listOf(
                ChecklistSectionDef(
                    title = "۱. مستندات، تابلوهای هشدار و حریم کار اتاق برق",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("elc1", "کف‌پوش عایق لاستیکی استاندارد (IEC 61111) جلوی تابلو، نقشه تک‌خطی و لیبل قوس الکتریکی نصب است", "NFPA 70E — مبحث ۱۳"),
                        ChecklistItemDef("elc1b", "لیبل‌گذاری کامل کلیدها، فیدرها، تابلوی هشدار ولتاژ بالا و علائم کمک‌های اولیه برق‌گرفتگی موجود است", "OSHA 1910.303"),
                        ChecklistItemDef("el3", "حداقل فاصله کارکرد ایمن (۱۰۰ تا ۱۵۰cm) جلوی تابلوها آزاد بوده و مسیر خروج دوم و نور اضطراری برقرار است", "مبحث ۱۳ — NFPA 70E"),
                        ChecklistItemDef("el3b", "دمای اتاق برق، تهویه مناسب و عدم وجود نشتی رطوبت/لوله آب بالای تابلوها کنترل شد", "مبحث ۱۳")
                    )
                ),
                ChecklistSectionDef(
                    title = "۲. ساختار داخلی تابلوهای فشار ضعیف (LV) و بانک خازنی",
                    equipTypeFilter = "lv",
                    items = listOf(
                        ChecklistItemDef("elc2", "سپر پلکسی حفاظت شین‌های برق‌دار (IP2X)، ترمینال‌پوش و ارت درب لولادار تابلو کامل است", "IEC 61439"),
                        ChecklistItemDef("elc2b", "کابل‌ها دارای وایرشو و سرسیم پرس‌شده، رنگ‌بندی استاندارد و گلند ورودی آب‌بند در کف/سقف تابلو هستند", "IEC 61439 — مبحث ۱۳"),
                        ChecklistItemDef("elc2c", "کنتاکتورها، فیوزها و خازن‌های بانک خازنی فاقد آثار داغ‌شدگی، تغییر رنگ، دودزدگی یا بادکردگی هستند", "NFPA 70B"),
                        ChecklistItemDef("elc2d", "درب کابینت تابلو دارای قفل و درزگیر کامل بوده و روزنه باز جهت ورود گردوغبار یا جوندگان وجود ندارد", "IEC 60529 (IP)")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. پست فشار متوسط (MV) و ترانسفورماتور قدرت",
                    equipTypeFilter = "mv",
                    items = listOf(
                        ChecklistItemDef("elc4", "تجهیزات ایمنی ولتاژ بالا (دستکش عایق معتبر، چکمه، عصای نجات، ارت موقت و فازمتر MV کالیبره) موجود است", "OSHA 1910.269"),
                        ChecklistItemDef("elc5", "اینترلاک مکانیکی/کلیدی سلول‌های MV (سکسیونر، دژنکتور و ارت‌سوئیچ) برای جلوگیری از خطای مانور سالم است", "IEC 62271"),
                        ChecklistItemDef("elc5b", "سطح روغن ترانسفورماتور، رنگ رطوبت‌گیر سیلیکاژل، رله بوخهلتس و ترمومتر/بوشینگ‌ها در وضعیت سالم‌اند", "IEC 60076"),
                        ChecklistItemDef("elc5c", "گارد محافظ اطراف ترانس، حوضچه جمع‌آوری روغن و کپسول CO2 / سیستم اطفاء اتوماتیک در پست موجود است", "مبحث ۱۳ — NFPA 850")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. دیزل‌ژنراتور، تابلو چنج‌اور (ATS) و اتاق باتری UPS",
                    equipTypeFilter = "gen",
                    items = listOf(
                        ChecklistItemDef("elc6", "قطعات دوار، تسمه‌ها و لوله اگزوز داغ دیزل‌ژنراتور دارای حفاظ و عایق حرارتی ایمن‌اند", "NFPA 110"),
                        ChecklistItemDef("elc7", "مخزن سوخت روزانه دیزل دارای سینی نشت‌گیر (Spill Tray)، شیر قطع اضطراری و شیلنگ بدون نشتی است", "NFPA 37"),
                        ChecklistItemDef("elc8", "تهویه اتاق باتری UPS برای تخلیه هیدروژن فعال و سرقطب‌ها تمیز و بدون سولفاتگی هستند", "IEEE 484"),
                        ChecklistItemDef("elc9", "شاسی توقف اضطراری ژنراتور در بیرون اتاق و تست عملکرد صحیح تابلو ATS بررسی شد", "NFPA 110")
                    )
                ),
                ChecklistSectionDef(
                    title = "۵. سیستم LOTO، ابزار عایق و کابل‌کشی محوطه",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("elc10", "سیستم قفل و برچسب‌گذاری (LOTO) شامل قفل، هسپ و تگ هشدار برای تعمیرات ایمن اجرا می‌شود", "OSHA 1910.147"),
                        ChecklistItemDef("elc11", "کابل‌کشی موقت غیرایمن، سیم‌های لخت، دوشاخه‌های شکسته و انشعابات غیراصولی در محوطه وجود ندارد", "OSHA 1926.405"),
                        ChecklistItemDef("elc12", "پرسنل برق دارای مدرک صلاحیت، ابزار عایق ۱۰۰۰V و تجهیزات حفاظت فردی ضدقوس (Arc Flash PPE) هستند", "NFPA 70E")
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
                TestTemplateDef("بار کششی نقطه اتصال (Anchor Point EN 795)", "kN", ">=", "22", "lifeline"),
                TestTemplateDef("پیش‌تنیدگی (Pre-tension) سیم‌بکسل لایف‌لاین افقی", "kN", ">=", "0.8", "lifeline"),
                TestTemplateDef("حداکثر افتادگی سیم‌بکسل لایف‌لاین زیر بار آزمون", "cm", "<=", "30", "lifeline"),
                TestTemplateDef("حداکثر فاصله سقوط آزاد محاسبه‌شده (Free Fall)", "m", "<=", "1.8", "lifeline"),
                TestTemplateDef("تست عملکرد قفل‌کن خودکار سقوط (Fall Arrester / SRL)", "", "manual", "قفل فوری بدون لغزش", "lifeline"),
                TestTemplateDef("ضخامت دیواره لوله استاندارد داربست فلزی", "mm", ">=", "3.2", "scaffold"),
                TestTemplateDef("شاغولی پایه‌های داربست (انحراف مجاز در کل ارتفاع)", "mm", "<=", "25", "scaffold"),
                TestTemplateDef("ارتفاع نرده محافظ بالایی سکوی کار داربست", "cm", ">=", "100", "scaffold"),
                TestTemplateDef("ارتفاع قرنیز پاخور (Toe Board) سکوی داربست", "cm", ">=", "15", "scaffold"),
                TestTemplateDef("فاصله لبه سکوی کار داربست تا دیواره کار", "cm", "<=", "20", "scaffold"),
                TestTemplateDef("سرعت باد مجاز در زمان انجام کار در ارتفاع", "km/h", "<=", "40", ""),
                TestTemplateDef("آزمون ترمز اضطراری ثانویه (Overspeed Lock) و بالابر کلایمر", "", "manual", "قفل فوری با انحراف مجاز", "cradle")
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
                        ChecklistItemDef("wh2d", "برچسب وضعیت داربست (Scafftag سبز/قرمز) با تاریخ و امضای بازرس و فاصله ایمن از خطوط برق رعایت شده است", "آیین‌نامه کار در ارتفاع")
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
                        ChecklistItemDef("wh4b", "استفاده از کلاه ایمنی چانه‌بنددار مخصوص کار در ارتفاع و مهار ابزارهای دستی (Tool Lanyard) رعایت می‌شود", "آیین‌نامه کار در ارتفاع")
                    )
                ),
                ChecklistSectionDef(
                    title = "۳. کلایمر، سبد نفر معلق و بالابر نفربر",
                    equipTypeFilter = "cradle",
                    items = listOf(
                        ChecklistItemDef("wh5", "سیم‌بکسل بار و سیم‌بکسل ثانویه ایمنی (Safety Wire) مستقل با وزنه تعادل بام ایمن و قفل‌شده است", "EN 1808"),
                        ChecklistItemDef("wh5b", "ترمز ضدسقوط، کلید حد بالایی، شاسی توقف اضطراری و شیر پایین‌آورنده دستی در قطع برق تست شدند", "EN 1808"),
                        ChecklistItemDef("wh5c", "نرده‌های سبد، کف ضدلغزش، تابلو ظرفیت مجاز (نفر/کیلوگرم) و اتصال لایف‌لاین مستقل نفرات برقرار است", "OSHA 1926.452")
                    )
                ),
                ChecklistSectionDef(
                    title = "۴. نردبان‌ها، بازشوها، مجوز کار (PTW) و طرح نجات",
                    equipTypeFilter = "",
                    items = listOf(
                        ChecklistItemDef("wh6", "نردبان‌های پرتابل دارای پایه ضدلغزش، زاویه ۷۵ درجه (نسبت ۴:۱) و مهارشده در بالا بدون تکیه‌گاه سست هستند", "OSHA 1926.1053"),
                        ChecklistItemDef("wh7", "کلیه بازشوهای کف، سقف و داکت‌ها دارای پوشش مقاوم برچسب‌دار یا نرده حفاظتی استاندارد هستند", "OSHA 1926.501"),
                        ChecklistItemDef("wh8", "طرح نجات اضطراری افراد آویزان (Rescue Plan) برای پیشگیری از شوک تعلیق و کیت نجات آماده است", "ANSI Z359.2"),
                        ChecklistItemDef("wh9", "مجوز کار در ارتفاع (PTW)، گواهینامه آموزش و معاینه پزشکی عدم سرگیجه/ترس از ارتفاع نفرات کنترل شد", "آیین‌نامه کار در ارتفاع")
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
