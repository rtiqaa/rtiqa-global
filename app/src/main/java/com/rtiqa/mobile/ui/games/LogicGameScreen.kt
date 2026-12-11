package com.rtiqa.mobile.ui.games

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LogicPuzzle(
    val titleAr: String,
    val titleEn: String,
    val promptAr: String,
    val promptEn: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanationAr: String,
    val explanationEn: String
)

@Composable
fun LogicGameScreen(
    difficulty: GameDifficulty,
    isArabic: Boolean,
    onBack: () -> Unit,
    onGameCompleted: (score: Int, xpEarned: Int) -> Unit
) {
    val puzzles = remember(difficulty) {
        listOf(
            LogicPuzzle(
                titleAr = "التسلسل العددي",
                titleEn = "Number Sequence",
                promptAr = "ما هو العدد التالي في المتسلسلة: 2, 4, 8, 16, ?",
                promptEn = "What is the next number in the sequence: 2, 4, 8, 16, ?",
                options = listOf("24", "32", "30", "64"),
                correctOptionIndex = 1,
                explanationAr = "كل عدد في المتسلسلة هو ضعف العدد السابق له (× 2). إذن 16 × 2 = 32.",
                explanationEn = "Each number is double the previous one (x 2). Therefore, 16 x 2 = 32."
            ),
            LogicPuzzle(
                titleAr = "الاستدلال المنطقي",
                titleEn = "Logical Deduction",
                promptAr = "إذا كانت جميع الكواكب تدور حول النجوم، والأرض كوكب، فماذا نستنتج؟",
                promptEn = "If all planets orbit stars, and Earth is a planet, what can we deduce?",
                options = listOf(
                    "الأرض تدور حول نجم",
                    "النجوم تدور حول الأرض",
                    "الأرض نجم ثابت",
                    "لا توجد إجابة صحيحة"
                ),
                correctOptionIndex = 0,
                explanationAr = "قياس منطقي مباشر: بما أن كل الكواكب تدور حول النجوم والأرض كوكب، إذن الأرض تدور حول نجم.",
                explanationEn = "Direct logical syllogism: Since all planets orbit stars and Earth is a planet, Earth orbits a star."
            ),
            LogicPuzzle(
                titleAr = "لغز الأنماط",
                titleEn = "Pattern Puzzle",
                promptAr = "أوجد الرمز المفقود: 🔺, 🟦, 🔺, 🟦, 🔺, ?",
                promptEn = "Find the missing symbol: 🔺, 🟦, 🔺, 🟦, 🔺, ?",
                options = listOf("🟢", "🟦", "⭐", "🔺"),
                correctOptionIndex = 1,
                explanationAr = "النمط يتناوب بانتظام بين مثلث ومربع. الرمز بعد المثلث هو مربع (🟦).",
                explanationEn = "The pattern alternates regularly between triangle and square. After triangle is square (🟦)."
            )
        )
    }

    var currentIndex by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var showExplanation by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }

    val currentPuzzle = puzzles.getOrNull(currentIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
            Text(
                text = if (isArabic) "التسلسل المنطقي والألغاز 💡" else "Logic & Puzzles 💡",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.width(36.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isFinished || currentPuzzle == null) {
            val xpEarned = ((score * 40 * difficulty.xpMultiplier)).toInt()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabic) "أتممت ألغاز المنطق بنجاح! 🏆" else "Puzzles Completed! 🏆",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isArabic) "النتيجة: $score / ${puzzles.size}" else "Score: $score / ${puzzles.size}",
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isArabic) "المكافأة: +$xpEarned XP" else "Reward: +$xpEarned XP",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            onGameCompleted(score, xpEarned)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isArabic) "حفظ النتيجة والعودة" else "Save & Return", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / puzzles.size },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (isArabic) currentPuzzle.titleAr else currentPuzzle.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isArabic) currentPuzzle.promptAr else currentPuzzle.promptEn,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                currentPuzzle.options.forEachIndexed { index, option ->
                    val isSelected = selectedOption == index
                    val isCorrect = index == currentPuzzle.correctOptionIndex
                    val btnColor = when {
                        selectedOption == null -> MaterialTheme.colorScheme.surfaceVariant
                        isCorrect -> Color(0xFF10B981)
                        isSelected -> Color(0xFFEF4444)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }

                    Button(
                        onClick = {
                            if (selectedOption == null) {
                                selectedOption = index
                                if (isCorrect) score += 1
                                showExplanation = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = btnColor)
                    ) {
                        Text(
                            text = option,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedOption != null && (isCorrect || isSelected)) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (showExplanation) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lightbulb, contentDescription = "توضيح", tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = if (isArabic) "التفسير المنطقي:" else "Logical Explanation:", fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B), fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) currentPuzzle.explanationAr else currentPuzzle.explanationEn,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                selectedOption = null
                                showExplanation = false
                                if (currentIndex < puzzles.size - 1) {
                                    currentIndex += 1
                                } else {
                                    isFinished = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isArabic) "السؤال التالي ➔" else "Next Puzzle ➔")
                        }
                    }
                }
            }
        }
    }
}
