package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Client
import com.example.model.ContractPnlSummary
import com.example.model.ContractProject
import com.example.model.EquipmentItem
import com.example.model.InspectionCase
import com.example.model.ProgressStatement
import com.example.model.PublicExam
import com.example.model.ServiceTemplate
import com.example.model.StaffMember
import com.example.model.SubcontractStatement
import com.example.model.Supplier
import com.example.model.TrainingCourse
import com.example.model.Workspace
import com.example.viewmodel.MainAppViewModel

private data class OpsSegmentOption(
    val id: Int,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun OperationsHubScreen(
    viewModel: MainAppViewModel,
    workspace: Workspace,
    selectedSegment: Int,
    onSelectSegment: (Int) -> Unit,
    cases: List<InspectionCase>,
    courses: List<TrainingCourse>,
    publicExams: List<PublicExam>,
    clients: List<Client>,
    services: List<ServiceTemplate>,
    staff: List<StaffMember>,
    equipment: List<EquipmentItem>,
    contracts: List<ContractProject>,
    statementsMap: Map<String, List<ProgressStatement>>,
    subcontractStatementsMap: Map<String, List<SubcontractStatement>>,
    contractPnlMap: Map<String, ContractPnlSummary>,
    suppliers: List<Supplier>
) {
    val segments = buildList {
        if (viewModel.canEditCaseFieldInspection) {
            add(OpsSegmentOption(0, "بازرسی", Icons.Default.Assignment, "ops_seg_cases"))
        }
        if (viewModel.canAccessContracting) {
            add(OpsSegmentOption(1, "پیمانکاری", Icons.Default.Engineering, "ops_seg_contracting"))
        }
        if (viewModel.canEditCourseAttendanceAndScores) {
            add(OpsSegmentOption(2, "آموزش", Icons.Default.School, "ops_seg_courses"))
        }
    }

    val activeSeg = segments.firstOrNull { it.id == selectedSegment }?.id
        ?: segments.firstOrNull()?.id
        ?: 0

    LaunchedEffect(segments, selectedSegment) {
        if (segments.isNotEmpty() && segments.none { it.id == selectedSegment }) {
            onSelectSegment(segments.first().id)
        }
    }

    var pendingOpenContractId by remember { mutableStateOf<String?>(null) }
    var pendingOpenCaseId by remember { mutableStateOf<String?>(null) }
    var pendingOpenCourseId by remember { mutableStateOf<String?>(null) }
    var pendingCreateCaseForContract by remember { mutableStateOf<ContractProject?>(null) }
    var pendingCreateCourseForContract by remember { mutableStateOf<ContractProject?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (segments.size > 1) {
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        segments.forEachIndexed { idx, seg ->
                            SegmentedButton(
                                selected = activeSeg == seg.id,
                                onClick = { onSelectSegment(seg.id) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = segments.size),
                                icon = {
                                    SegmentedButtonDefaults.Icon(active = activeSeg == seg.id) {
                                        Icon(
                                            imageVector = seg.icon,
                                            contentDescription = null
                                        )
                                    }
                                },
                                modifier = Modifier.testTag(seg.testTag)
                            ) {
                                Text(
                                    text = seg.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSeg) {
                0 -> CasesScreen(
                    viewModel = viewModel,
                    workspace = workspace,
                    cases = cases,
                    clients = clients,
                    services = services,
                    staff = staff,
                    equipment = equipment,
                    contracts = contracts,
                    pendingOpenCaseId = pendingOpenCaseId,
                    onPendingOpenCaseConsumed = { pendingOpenCaseId = null },
                    pendingCreateForContract = pendingCreateCaseForContract,
                    onPendingCreateConsumed = { pendingCreateCaseForContract = null },
                    onNavigateToContract = { contractId ->
                        if (viewModel.canAccessContracting && contractId.isNotBlank()) {
                            pendingOpenContractId = contractId
                            onSelectSegment(1)
                        }
                    }
                )
                1 -> ContractingScreen(
                    viewModel = viewModel,
                    workspace = workspace,
                    contracts = contracts,
                    statementsMap = statementsMap,
                    subcontractStatementsMap = subcontractStatementsMap,
                    contractPnlMap = contractPnlMap,
                    cases = cases,
                    courses = courses,
                    clients = clients,
                    staff = staff,
                    suppliers = suppliers,
                    equipment = equipment,
                    pendingOpenContractId = pendingOpenContractId,
                    onPendingOpenContractConsumed = { pendingOpenContractId = null },
                    onOpenLinkedCase = { caseId ->
                        pendingOpenCaseId = caseId
                        onSelectSegment(0)
                    },
                    onOpenLinkedCourse = { courseId ->
                        pendingOpenCourseId = courseId
                        onSelectSegment(2)
                    },
                    onCreateLinkedCase = { contract ->
                        pendingCreateCaseForContract = contract
                        onSelectSegment(0)
                    },
                    onCreateLinkedCourse = { contract ->
                        pendingCreateCourseForContract = contract
                        onSelectSegment(2)
                    }
                )
                2 -> CoursesScreen(
                    viewModel = viewModel,
                    workspace = workspace,
                    courses = courses,
                    publicExams = publicExams,
                    clients = clients,
                    staff = staff,
                    contracts = contracts,
                    pendingOpenCourseId = pendingOpenCourseId,
                    onPendingOpenCourseConsumed = { pendingOpenCourseId = null },
                    pendingCreateForContract = pendingCreateCourseForContract,
                    onPendingCreateConsumed = { pendingCreateCourseForContract = null },
                    onNavigateToContract = { contractId ->
                        if (viewModel.canAccessContracting && contractId.isNotBlank()) {
                            pendingOpenContractId = contractId
                            onSelectSegment(1)
                        }
                    }
                )
            }
        }
    }
}
