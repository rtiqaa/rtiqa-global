package com.rtiqa.mobile.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rtiqa.mobile.domain.model.UserProfile

@Composable
fun IdentitySecurityScreen(
    userProfile: UserProfile,
    isArabic: Boolean,
    onBack: () -> Unit,
    onUpdateChildMode: (Boolean) -> Unit,
    onExportData: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var isChildModeEnabled by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var exportSuccess by remember { mutableStateOf(false) }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(if (isArabic) "تصدير بيانات الحساب 📦" else "Export Account Data 📦", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (isArabic) "سيتم إنشاء ملف JSON آمن يحتوي على كافة إنجازاتك، نقاطك، وسجل تقدمك التعليمي وفق معايير الخصوصية."
                    else "A secure JSON export file containing your progress, XP, and achievements will be generated."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showExportDialog = false
                    exportSuccess = true
                    onExportData()
                }) {
                    Text(if (isArabic) "تأكيد التصدير" else "Confirm Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(if (isArabic) "حذف الحساب نهائياً ⚠️" else "Delete Account Permanently ⚠️", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444)) },
            text = {
                Text(
                    text = if (isArabic) "تحذير: سيؤدي حذف الحساب إلى إزالة جميع بياناتك الشخصية ونقاطك وسجل التعلم نهائياً وفق حقك في الإزالة (GDPR & COPPA)."
                    else "Warning: Deleting your account will permanently remove all personal data and learning records."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text(if (isArabic) "حذف نهائي" else "Delete Permanently", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isArabic) "الهوية الرقمية والأمان 🛡️" else "Digital Identity & Security 🛡️",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Identity Verification Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.VerifiedUser, contentDescription = "معرف موثق", tint = Color(0xFF10B981), modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(text = userProfile.email.ifBlank { "guest@rtiqa.global" }, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isArabic) "حساب موثق ومحمي بتشفير الجلسات الآمن" else "Authenticated & Secure Session Encrypted",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Child Safety & Parental Controls Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(imageVector = Icons.Default.ChildCare, contentDescription = "حماية الأطفال", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = if (isArabic) "وضع حماية الأطفال وخصوصية القاصرين" else "Child Safety & Minor Privacy", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isArabic) "تقييد المحتوى، منع تتبع البيانات، وحماية COPPA" else "Restrict content and protect data under COPPA",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isChildModeEnabled,
                    onCheckedChange = {
                        isChildModeEnabled = it
                        onUpdateChildMode(it)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Data Export Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showExportDialog = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.Download, contentDescription = "تصدير البيانات", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = if (isArabic) "طلب تصدير البيانات الشخصية (GDPR)" else "Export Personal Data (GDPR)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isArabic) "الحصول على نسخة رقمية لجميع إنجازاتك وبياناتك" else "Get a digital copy of all records",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (exportSuccess) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isArabic) "✓ تم إنشاء وتصدير ملف البيانات بنجاح في التخزين المحلي." else "✓ Data file successfully exported locally.",
                color = Color(0xFF10B981),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Account Deletion Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDeleteDialog = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.DeleteForever, contentDescription = "حذف الحساب", tint = Color(0xFFEF4444), modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = if (isArabic) "حذف الحساب وجميع البيانات المرتبطة" else "Delete Account & Associated Data", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFB91C1C))
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isArabic) "إزالة نهائية وفق حقك القانوني في النسيان" else "Permanent removal under GDPR right to be forgotten",
                        fontSize = 11.sp,
                        color = Color(0xFF7F1D1D)
                    )
                }
            }
        }
    }
}
