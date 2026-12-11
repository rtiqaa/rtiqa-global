package com.rtiqa.mobile.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class MemoryCard(
    val id: Int,
    val symbol: String,
    var isFlipped: Boolean = false,
    var isMatched: Boolean = false
)

@Composable
fun MemoryGameScreen(
    difficulty: GameDifficulty,
    isArabic: Boolean,
    onBack: () -> Unit,
    onGameCompleted: (score: Int, xpEarned: Int) -> Unit
) {
    val symbols = listOf("⭐", "🚀", "💡", "🧠", "📚", "🎯", "⚡", "🔬")
    val pairCount = when (difficulty) {
        GameDifficulty.EASY -> 4
        GameDifficulty.MEDIUM -> 6
        GameDifficulty.HARD, GameDifficulty.EXPERT -> 8
    }

    var cards by remember {
        mutableStateOf(
            (symbols.take(pairCount) + symbols.take(pairCount))
                .shuffled()
                .mapIndexed { index, symbol -> MemoryCard(id = index, symbol = symbol) }
        )
    }

    val scope = rememberCoroutineScope()
    var firstSelectedCardIndex by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableStateOf(0) }
    var matchedPairs by remember { mutableStateOf(0) }
    var isChecking by remember { mutableStateOf(false) }
    var isWon by remember { mutableStateOf(false) }

    LaunchedEffect(matchedPairs) {
        if (matchedPairs == pairCount) {
            isWon = true
        }
    }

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
                text = if (isArabic) "ذاكرة البطاقات والتركيز 🧠" else "Memory & Focus Matrix 🧠",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Psychology, contentDescription = "الحركات", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "$moves", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (isWon) {
            val xpEarned = ((maxOf(10, 50 - moves * 2)) * difficulty.xpMultiplier).toInt()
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
                        text = if (isArabic) "أحسنت! أكملت اللعبة بنجاح 🎉" else "Fantastic! Game Won 🎉",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isArabic) "عدد الحركات: $moves" else "Total Moves: $moves",
                        fontSize = 16.sp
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
                            onGameCompleted(pairCount * 10 - moves, xpEarned)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isArabic) "حفظ والعودة" else "Save & Return", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Text(
                text = if (isArabic) "ابحث عن الأزواج المتطابقة من الرموز التعليمية" else "Find matching pairs of educational symbols",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            val columns = if (pairCount <= 4) 2 else 3
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(cards) { index, card ->
                    Card(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !card.isFlipped && !card.isMatched && !isChecking) {
                                cards = cards.toMutableList().also { it[index] = card.copy(isFlipped = true) }
                                if (firstSelectedCardIndex == null) {
                                    firstSelectedCardIndex = index
                                } else {
                                    moves += 1
                                    isChecking = true
                                    val firstIdx = firstSelectedCardIndex!!
                                    val firstCard = cards[firstIdx]
                                    if (firstCard.symbol == card.symbol) {
                                        cards = cards.toMutableList().also {
                                            it[firstIdx] = firstCard.copy(isMatched = true)
                                            it[index] = card.copy(isMatched = true)
                                        }
                                        matchedPairs += 1
                                        firstSelectedCardIndex = null
                                        isChecking = false
                                    } else {
                                        scope.launch {
                                            delay(700L)
                                            cards = cards.toMutableList().also {
                                                it[firstIdx] = firstCard.copy(isFlipped = false)
                                                it[index] = card.copy(isFlipped = false)
                                            }
                                            firstSelectedCardIndex = null
                                            isChecking = false
                                        }
                                    }
                                }
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (card.isFlipped || card.isMatched) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (card.isFlipped || card.isMatched) card.symbol else "❓",
                                fontSize = 32.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
