package com.example.util

import android.content.Context
import android.net.Uri
import com.example.model.ChequeItem
import com.example.model.Client
import com.example.model.ContractProject
import com.example.model.CostCenter
import com.example.model.EquipmentItem
import com.example.model.EquipmentKind
import com.example.model.InspectionCase
import com.example.model.JournalEntry
import com.example.model.LeaveMissionRequest
import com.example.model.MeetingMinutes
import com.example.model.NonConformity
import com.example.model.OfficeLetter
import com.example.model.OfficeTask
import com.example.model.PettyCashTx
import com.example.model.PurchaseInvoice
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

data class BackupRestorePayload(
    val clients: List<Client>,
    val equipment: List<EquipmentItem>
)

object BackupHelper {

    fun buildWorkspaceBackupJson(
        workspace: Workspace,
        clients: List<Client>,
        staff: List<StaffMember>,
        services: List<ServiceTemplate>,
        equipment: List<EquipmentItem>,
        cases: List<InspectionCase>,
        courses: List<TrainingCourse>,
        nonConformities: List<NonConformity>,
        pettyCash: List<PettyCashTx>,
        journals: List<JournalEntry>,
        cheques: List<ChequeItem>,
        suppliers: List<Supplier>,
        purchases: List<PurchaseInvoice>,
        contracts: List<ContractProject> = emptyList(),
        officeLetters: List<OfficeLetter> = emptyList(),
        meetingMinutes: List<MeetingMinutes> = emptyList(),
        officeTasks: List<OfficeTask> = emptyList(),
        leaveRequests: List<LeaveMissionRequest> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("backupVersion", 3)
        root.put("exportedAtShamsi", "${ShamsiCalendar.todayShamsi()} ${ShamsiCalendar.nowTimeStr()}")
        root.put("workspace", JSONObject().apply {
            put("name", workspace.name)
            put("nid", workspace.nid)
            put("eco", workspace.eco)
            put("reg", workspace.reg)
            put("phone", workspace.phone)
            put("addr", workspace.addr)
            put("lic", workspace.lic)
            put("bankInfo", workspace.bankInfo)
            put("terms", workspace.terms)
            put("vatPercent", workspace.vatPercent)
            put("defaultCommPercent", workspace.defaultCommPercent)
            put("certPrefix", workspace.certPrefix)
        })

        root.put("clients", JSONArray().apply {
            clients.forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name); put("nid", c.nid); put("eco", c.eco)
                    put("reg", c.reg); put("phone", c.phone); put("post", c.post)
                    put("addr", c.addr); put("contact", c.contact)
                })
            }
        })

        root.put("equipment", JSONArray().apply {
            equipment.forEach { e ->
                put(JSONObject().apply {
                    put("qrCode", e.qrCode); put("name", e.name); put("modelSerial", e.modelSerial)
                    put("equipmentKind", e.equipmentKind); put("serviceCode", e.serviceCode)
                    put("clientName", e.clientName); put("locationTag", e.locationTag)
                    put("calibrationExpiryShamsi", e.calibrationExpiryShamsi)
                })
            }
        })

        root.put("staff", JSONArray().apply {
            staff.forEach { s ->
                put(JSONObject().apply {
                    put("name", s.name); put("role", s.roleEnum().name)
                    put("roles", JSONArray(s.roleEnums().map { it.name }))
                    put("phone", s.phone)
                    put("commissionMode", s.commissionMode); put("commissionRate", s.commissionRate)
                })
            }
        })

        root.put("services", JSONArray().apply {
            services.forEach { sv ->
                put(JSONObject().apply {
                    put("code", sv.code); put("name", sv.name); put("category", sv.category)
                    put("reportTitle", sv.reportTitle)
                })
            }
        })

        root.put("cases", JSONArray().apply {
            cases.forEach { cs ->
                put(JSONObject().apply {
                    put("caseNo", cs.caseNo); put("clientName", cs.clientName); put("serviceName", cs.serviceName)
                    put("stage", cs.stage); put("dateShamsi", cs.dateShamsi); put("netAmount", cs.netAmount)
                    put("vatAmount", cs.vatAmount); put("paidAmount", cs.paidAmount); put("overallResult", cs.overallResult)
                    put("trackingCode", cs.trackingCode)
                })
            }
        })

        root.put("courses", JSONArray().apply {
            courses.forEach { cr ->
                put(JSONObject().apply {
                    put("courseCode", cr.courseCode); put("title", cr.title); put("durationHours", cr.durationHours)
                    put("instructorName", cr.instructorName); put("attendeesCount", cr.attendees.size)
                    put("templateStyle", cr.templateStyle); put("status", cr.status)
                })
            }
        })

        root.put("nonConformities", JSONArray().apply {
            nonConformities.forEach { nc ->
                put(JSONObject().apply {
                    put("caseNo", nc.caseNo); put("clientName", nc.clientName); put("source", nc.source)
                    put("status", nc.status); put("dueDateShamsi", nc.dueDateShamsi)
                })
            }
        })

        root.put("pettyCash", JSONArray().apply {
            pettyCash.forEach { pc ->
                put(JSONObject().apply {
                    put("staffName", pc.staffName); put("txType", pc.txType); put("amount", pc.amount)
                    put("description", pc.description); put("dateShamsi", pc.dateShamsi); put("approved", pc.approved)
                })
            }
        })

        root.put("journals", JSONArray().apply {
            journals.forEach { j ->
                put(JSONObject().apply {
                    put("entryNo", j.entryNo); put("dateShamsi", j.dateShamsi); put("memo", j.memo)
                    put("costCenter", j.costCenter); put("voided", j.voided)
                    put("lines", JSONArray().apply {
                        j.lines.forEach { l ->
                            put(JSONObject().apply {
                                put("accountCode", l.accountCode)
                                put("debit", l.debit)
                                put("credit", l.credit)
                            })
                        }
                    })
                })
            }
        })

        root.put("cheques", JSONArray().apply {
            cheques.forEach { ch ->
                put(JSONObject().apply {
                    put("direction", ch.direction); put("chequeNo", ch.chequeNo); put("partyName", ch.partyName)
                    put("amount", ch.amount); put("dueDateShamsi", ch.dueDateShamsi); put("status", ch.status)
                })
            }
        })

        root.put("suppliers", JSONArray().apply {
            suppliers.forEach { sp -> put(JSONObject().apply { put("name", sp.name); put("phone", sp.phone) }) }
        })

        root.put("purchases", JSONArray().apply {
            purchases.forEach { p ->
                put(JSONObject().apply {
                    put("dateShamsi", p.dateShamsi); put("supplierName", p.supplierName); put("invoiceNo", p.invoiceNo)
                    put("contractCode", p.contractCode)
                    put("amount", p.amount); put("vatAmount", p.vatAmount); put("paidAmount", p.paidAmount)
                })
            }
        })

        root.put("contracts", JSONArray().apply {
            contracts.forEach { ct ->
                put(JSONObject().apply {
                    put("contractCode", ct.contractCode); put("title", ct.title)
                    put("clientName", ct.clientName); put("status", ct.status)
                    put("initialAmount", ct.effectiveTotalAmount())
                })
            }
        })

        root.put("officeLetters", JSONArray().apply {
            officeLetters.forEach { l ->
                put(JSONObject().apply {
                    put("letterNo", l.letterNo); put("letterType", l.letterType)
                    put("dateShamsi", l.dateShamsi); put("subject", l.subject)
                    put("partyName", l.partyName); put("status", l.status)
                })
            }
        })

        root.put("meetingMinutes", JSONArray().apply {
            meetingMinutes.forEach { m ->
                put(JSONObject().apply {
                    put("minuteNo", m.minuteNo); put("title", m.title); put("dateShamsi", m.dateShamsi)
                })
            }
        })

        root.put("officeTasks", JSONArray().apply {
            officeTasks.forEach { t ->
                put(JSONObject().apply {
                    put("title", t.title); put("status", t.status); put("assigneeName", t.assigneeName); put("dueDateShamsi", t.dueDateShamsi)
                })
            }
        })

        root.put("leaveRequests", JSONArray().apply {
            leaveRequests.forEach { lv ->
                put(JSONObject().apply {
                    put("staffName", lv.staffName); put("requestType", lv.requestType); put("status", lv.status); put("startDateShamsi", lv.startDateShamsi)
                })
            }
        })

        return root.toString(2)
    }

    fun writeBackupToUri(context: Context, uri: Uri, jsonText: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonText.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun parseBackupFromUri(context: Context, uri: Uri): BackupRestorePayload? {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            } ?: return null
            val root = JSONObject(text)
            val clients = mutableListOf<Client>()
            val cArr = root.optJSONArray("clients")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    val o = cArr.getJSONObject(i)
                    val name = o.optString("name").trim()
                    if (name.isNotBlank()) {
                        clients += Client(
                            name = name,
                            nid = o.optString("nid"),
                            eco = o.optString("eco"),
                            reg = o.optString("reg"),
                            phone = o.optString("phone"),
                            post = o.optString("post"),
                            addr = o.optString("addr"),
                            contact = o.optString("contact")
                        )
                    }
                }
            }
            val equipment = mutableListOf<EquipmentItem>()
            val eArr = root.optJSONArray("equipment")
            if (eArr != null) {
                for (i in 0 until eArr.length()) {
                    val o = eArr.getJSONObject(i)
                    val name = o.optString("name").trim()
                    val qr = o.optString("qrCode").trim()
                    if (name.isNotBlank() && qr.isNotBlank()) {
                        equipment += EquipmentItem(
                            qrCode = qr,
                            name = name,
                            modelSerial = o.optString("modelSerial"),
                            equipmentKind = o.optString("equipmentKind", EquipmentKind.CLIENT_ASSET.name),
                            serviceCode = o.optString("serviceCode"),
                            clientName = o.optString("clientName"),
                            locationTag = o.optString("locationTag"),
                            calibrationExpiryShamsi = o.optString("calibrationExpiryShamsi")
                        )
                    }
                }
            }
            BackupRestorePayload(clients = clients, equipment = equipment)
        } catch (_: Exception) {
            null
        }
    }
}
