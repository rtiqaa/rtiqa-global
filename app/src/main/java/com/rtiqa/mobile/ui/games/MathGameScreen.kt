package com.rtiqa.mobile.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

data class MathQuestion(
    val questionStr: String,
    val options: List<Int>,
    val correctAnswer: Int,
    val explanationAr: String,
    val explanationEn: String
)

@Composable
fun MathGameScreen(
    difficulty: GameDifficulty,
    isArabic: Boolean,
    onBack: () -> Unit,
    onGameCompleted: (score: Int, xpEarned: Int) -> Unit
) {
    var currentQuestionIndex by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var timeLeft by remember { mutableStateOf(45) }
    var isGameOver by remember { mutableStateOf(false) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var showExplanation by remember { mutableStateOf(false) }

    val questions = remember(difficulty) {
        generateMathQuestions(difficulty)
    }

    // Timer countdown
    LaunchedEffect(isGameOver, timeLeft) {
        if (!isGameOver && timeLeft > 0) {
            delay(1000L)
            timeLeft -= 1
        } else if (timeLeft == 0 && !isGameOver) {
            isGameOver = true
        }
    }

    val currentQ = questions.getOrNull(currentQuestionIndex)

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
                text = if (isArabic) "سرعة الرياضيات والعمليات الحسابية 🧮" else "Math Speed & Arithmetic 🧮",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = "وقت", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "${timeLeft}s", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isGameOver || currentQ == null) {
            // Game Over Card
            val xpEarned = (score * 20 * difficulty.xpMultiplier).toInt()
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
                        text = if (isArabic) "انتهت الجولة! 🏆" else "Game Completed! 🏆",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isArabic) "النتيجة النهائية: $score / ${questions.size}" else "Final Score: $score / ${questions.size}",
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isArabic) "المكافأة المكتسبة: +$xpEarned XP" else "Reward Earned: +$xpEarned XP",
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
            // Progress
            LinearProgressIndicator(
                progress = { (currentQuestionIndex + 1).toFloat() / questions.size },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Question Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabic) "السؤال ${currentQuestionIndex + 1} من ${questions.size}" else "Question ${currentQuestionIndex + 1} of ${questions.size}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = currentQ.questionStr,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Options Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                currentQ.options.forEach { option ->
                    val isSelected = selectedOption == option
                    val isCorrect = option == currentQ.correctAnswer
                    val buttonColor = when {
                        selectedOption == null -> MaterialTheme.colorScheme.surfaceVariant
                        isCorrect -> Color(0xFF10B981)
                        isSelected -> Color(0xFFEF4444)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }

                    Button(
                        onClick = {
                            if (selectedOption == null) {
                                selectedOption = option
                                if (isCorrect) score += 1
                                showExplanation = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
                    ) {
                        Text(
                            text = "$option",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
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
                        Text(
                            text = if (isArabic) "💡 التوضيح التعليمي:" else "💡 Educational Explanation:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isArabic) currentQ.explanationAr else currentQ.explanationEn,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                selectedOption = null
                                showExplanation = false
                                if (currentQuestionIndex < questions.size - 1) {
                                    currentQuestionIndex += 1
                                } else {
                                    isGameOver = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isArabic) "السؤال التالي ➔" else "Next Question ➔")
                        }
                    }
                }
            }
        }
    }
}

private fun generateMathQuestions(difficulty: GameDifficulty): List<MathQuestion> {
    val list = mutableListOf<MathQuestion>()
    val count = 5
    for (i in 1..count) {
        val op = when (i % 3) {
            0 -> '+'
            1 -> '-'
            else -> '*'
        }
        val maxNum = when (difficulty) {
            GameDifficulty.EASY -> 15
            GameDifficulty.MEDIUM -> 50
            GameDifficulty.HARD -> 120
            GameDifficulty.EXPERT -> 300
        }
        val a = Random.nextInt(5, maxNum)
        val b = Random.nextInt(2, maxNum.coerceAtMost(50))
        val ans = when (op) {
            '+' -> a + b
            '-' -> a - b
            else -> a * b
        }
        val wrong1 = ans + Random.nextInt(1, 6)
        val wrong2 = (ans - Random.nextInt(1, 6)).coerceAtLeast(0)
        val options = listOf(ans, wrong1, wrong2).shuffled()

        list.add(
            MathQuestion(
                questionStr = "$a $op $b = ?",
                options = options,
                correctAnswer = ans,
                explanationAr = "نتيجة العملية الحسابية الصحيحة هي $ans. راجع جدول الضرب وقواعد الجمع والطرح الأساسية.",
                explanationEn = "The correct mathematical result is $ans. Review fundamental arithmetic rules."
            )
        )
    }
    return list
}
