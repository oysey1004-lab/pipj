package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.util.ShamsiCalendar
import java.util.Locale

private val jalaliMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

@Composable
fun ShamsiDateField(
    value: String,
    label: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = ShamsiCalendar.toPersianDigits(value),
            onValueChange = { },
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "انتخاب تاریخ شمسی")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPicker = true }
        )
        // Transparent click overlay so tapping anywhere on field opens picker smoothly
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showPicker = true }
        )
    }

    if (showPicker) {
        ShamsiDatePickerDialog(
            initialDate = value.ifBlank { ShamsiCalendar.todayShamsi() },
            title = label,
            onDismiss = { showPicker = false },
            onConfirm = { picked ->
                onDateSelected(picked)
                showPicker = false
            }
        )
    }
}

@Composable
fun ShamsiDatePickerDialog(
    initialDate: String,
    title: String = "انتخاب تاریخ شمسی",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = remember(initialDate) {
        ShamsiCalendar.toLatinDigits(initialDate).split("/").mapNotNull { it.toIntOrNull() }
    }
    val todayParts = remember {
        ShamsiCalendar.toLatinDigits(ShamsiCalendar.todayShamsi()).split("/").mapNotNull { it.toIntOrNull() }
    }
    val defY = parts.getOrNull(0) ?: todayParts.getOrNull(0) ?: 1405
    val defM = (parts.getOrNull(1) ?: todayParts.getOrNull(1) ?: 1).coerceIn(1, 12)
    val defD = (parts.getOrNull(2) ?: todayParts.getOrNull(2) ?: 1).coerceIn(1, 31)

    var year by remember { mutableIntStateOf(defY) }
    var month by remember { mutableIntStateOf(defM) }
    var day by remember { mutableIntStateOf(defD) }

    val maxDays = ShamsiCalendar.daysInJalaliMonth(year, month)
    if (day > maxDays) day = maxDays

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Year selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { year -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "سال قبل")
                    }
                    Text(
                        ShamsiCalendar.toPersianDigits("سال $year"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { year += 1 }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "سال بعد")
                    }
                }

                // Month selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (month == 1) {
                            month = 12; year -= 1
                        } else {
                            month -= 1
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "${jalaliMonths[month - 1]} (${ShamsiCalendar.toPersianDigits(month.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = {
                        if (month == 12) {
                            month = 1; year += 1
                        } else {
                            month += 1
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                    }
                }

                // 7-column day grid
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..maxDays).chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { d ->
                                val selected = d == day
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                        .clickable { day = d },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        ShamsiCalendar.toPersianDigits(d.toString()),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            repeat(7 - week.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        ShamsiCalendar.toPersianDigits(
                            String.format(Locale.US, "انتخاب: %04d/%02d/%02d", year, month, day)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = {
                        year = todayParts.getOrNull(0) ?: year
                        month = todayParts.getOrNull(1) ?: month
                        day = todayParts.getOrNull(2) ?: day
                    }) {
                        Text("امروز")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(String.format(Locale.US, "%04d/%02d/%02d", year, month, day))
            }) {
                Text("تأیید تاریخ")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
