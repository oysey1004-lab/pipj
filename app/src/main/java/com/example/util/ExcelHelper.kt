package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.core.content.FileProvider
import com.example.data.DefaultTemplates
import com.example.model.CourseAttendee
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.TrainingCourse
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SheetData(
    val name: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

object ExcelHelper {

    fun exportFinancialAndCasesWorkbook(
        context: Context,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        journals: List<JournalEntry>
    ) {
        val caseSheet = SheetData(
            name = "پرونده‌ها",
            headers = listOf("شماره پرونده", "کارفرما", "خدمت", "مرکز هزینه", "تاریخ", "مبلغ خالص", "مالیات", "جمع کل", "دریافتی", "مانده", "نتیجه"),
            rows = cases.map { c ->
                listOf(
                    c.caseNo, c.clientName, c.serviceName, c.costCenterEnum().labelFa, c.dateShamsi,
                    c.netAmount.toLong().toString(), c.vatAmount.toLong().toString(),
                    c.totalAmount().toLong().toString(), c.paidAmount.toLong().toString(),
                    c.balanceDue().toLong().toString(), c.overallResult
                )
            }
        )

        val courseRows = mutableListOf<List<String>>()
        for (crs in courses) {
            for (att in crs.attendees) {
                courseRows += listOf(
                    crs.courseCode, crs.title, att.name, att.nationalId, att.clientName,
                    att.tuitionFee.toLong().toString(), if (att.feePaid) "تسویه" else "بدهکار",
                    att.theoryScore.toString(), att.practicalScore.toString(), att.certNo
                )
            }
        }
        val courseSheet = SheetData(
            name = "فراگیران_آموزش",
            headers = listOf("کد دوره", "عنوان دوره", "نام فراگیر", "کد ملی", "شرکت", "شهریه", "وضعیت مالی", "نظری", "عملی", "شماره گواهینامه"),
            rows = courseRows
        )

        val jrRows = mutableListOf<List<String>>()
        for (j in journals.filter { !it.voided }) {
            for (l in j.lines) {
                jrRows += listOf(
                    j.entryNo.toString(), j.dateShamsi, j.costCenterEnum().labelFa,
                    l.accountCode, DefaultTemplates.accountName(l.accountCode),
                    l.debit.toLong().toString(), l.credit.toLong().toString(), j.memo
                )
            }
        }
        val journalSheet = SheetData(
            name = "دفتر_روزنامه",
            headers = listOf("شماره سند", "تاریخ", "مرکز هزینه", "کد حساب", "نام حساب", "بدهکار", "بستانکار", "شرح"),
            rows = jrRows
        )

        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "parham_report_${ShamsiCalendar.todayShamsi().replace("/", "-")}.xlsx")
        writeXlsxFile(file, listOf(caseSheet, courseSheet, journalSheet))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "خروجی اکسل پرهام ایمن پرداز جنوب"))
    }

    fun importAttendeesFromUri(context: Context, uri: Uri, defaultTuition: Double): List<CourseAttendee> {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val path = uri.toString().lowercase()
        val rawRows: List<List<String>> = if (mime.contains("spreadsheet") || path.endsWith(".xlsx")) {
            readXlsxFirstSheet(context, uri)
        } else {
            readCsvRows(context, uri)
        }
        if (rawRows.isEmpty()) return emptyList()

        // Skip header row if first cell looks like a title
        val startIndex = if (rawRows.first().firstOrNull()?.contains("نام") == true ||
            rawRows.first().firstOrNull()?.equals("name", ignoreCase = true) == true
        ) 1 else 0

        return rawRows.drop(startIndex).mapNotNull { cols ->
            val name = cols.getOrNull(0)?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val nid = cols.getOrNull(1)?.trim().orEmpty()
            val company = cols.getOrNull(2)?.trim().orEmpty()
            val phone = cols.getOrNull(3)?.trim().orEmpty()
            val tuition = ShamsiCalendar.parseAmount(cols.getOrNull(4).orEmpty()).takeIf { it > 0 } ?: defaultTuition
            CourseAttendee(
                attendeeId = UUID.randomUUID().toString().take(8),
                name = name,
                nationalId = nid,
                clientName = company,
                phone = phone,
                tuitionFee = tuition
            )
        }
    }

    private fun readCsvRows(context: Context, uri: Uri): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).forEachLine { line ->
                val clean = line.trimStart('\uFEFF').trim()
                if (clean.isNotBlank()) {
                    val delim = if (clean.contains('\t')) '\t' else if (clean.contains(';')) ';' else ','
                    rows += clean.split(delim).map { it.trim().trim('"') }
                }
            }
        }
        return rows
    }

    private fun readXlsxFirstSheet(context: Context, uri: Uri): List<List<String>> {
        val sharedStrings = mutableListOf<String>()
        var sheetBytes: ByteArray? = null
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "xl/sharedStrings.xml" -> parseSharedStrings(zis.readBytes(), sharedStrings)
                        "xl/worksheets/sheet1.xml" -> sheetBytes = zis.readBytes()
                    }
                    entry = zis.nextEntry
                }
            }
        }
        val bytes = sheetBytes ?: return emptyList()
        val result = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var currentRow = mutableListOf<String>()
        var currentType = ""
        var currentVal = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        currentType = parser.getAttributeValue(null, "t").orEmpty()
                        currentVal = ""
                    }
                    "v", "t" -> currentVal = parser.nextText()
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "c" -> {
                        val resolved = if (currentType == "s") {
                            sharedStrings.getOrNull(currentVal.toIntOrNull() ?: -1).orEmpty()
                        } else {
                            currentVal
                        }
                        currentRow.add(resolved)
                    }
                    "row" -> if (currentRow.any { it.isNotBlank() }) result.add(currentRow)
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSharedStrings(bytes: ByteArray, out: MutableList<String>) {
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var sb = StringBuilder()
        var inSi = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        sb = StringBuilder()
                    } else if (inSi && parser.name == "t") {
                        sb.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        inSi = false
                        out.add(sb.toString())
                    }
                }
            }
            event = parser.next()
        }
    }

    private fun escXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun colRef(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            n--
            sb.append(('A'.code + (n % 26)).toChar())
            n /= 26
        }
        return sb.reverse().toString()
    }

    private fun writeXlsxFile(outFile: File, sheets: List<SheetData>) {
        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun put(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("") { i ->
                "<Override PartName=\"/xl/worksheets/sheet${i + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            }
            put(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>$sheetOverrides</Types>"""
            )
            put(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""
            )
            val sheetEntries = sheets.mapIndexed { i, s ->
                "<sheet name=\"${escXml(s.name)}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>"
            }.joinToString("")
            put(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>$sheetEntries</sheets></workbook>"""
            )
            val relEntries = sheets.indices.joinToString("") { i ->
                "<Relationship Id=\"rId${i + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet${i + 1}.xml\"/>"
            }
            put(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$relEntries</Relationships>"""
            )

            sheets.forEachIndexed { idx, sheet ->
                val allRows = listOf(sheet.headers) + sheet.rows
                val rowsXml = StringBuilder()
                allRows.forEachIndexed { rIdx, cols ->
                    rowsXml.append("<row r=\"${rIdx + 1}\">")
                    cols.forEachIndexed { cIdx, cellVal ->
                        val ref = "${colRef(cIdx)}${rIdx + 1}"
                        val num = cellVal.toDoubleOrNull()
                        if (num != null && rIdx > 0 && !cellVal.startsWith("0")) {
                            rowsXml.append("<c r=\"$ref\"><v>$cellVal</v></c>")
                        } else {
                            rowsXml.append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${escXml(cellVal)}</t></is></c>")
                        }
                    }
                    rowsXml.append("</row>")
                }
                put(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews><sheetData>$rowsXml</sheetData></worksheet>"""
                )
            }
        }
    }
}
