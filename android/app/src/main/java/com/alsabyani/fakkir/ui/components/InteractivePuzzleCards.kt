package com.alsabyani.fakkir.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.model.CrosswordClue
import com.alsabyani.fakkir.data.model.MatchPair
import com.alsabyani.fakkir.ui.theme.CrimsonError
import com.alsabyani.fakkir.ui.theme.ElectricBlue
import com.alsabyani.fakkir.ui.theme.EmeraldSuccess
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.HairlineBorder
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyCard
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary

/**
 * Interactive tap-to-match pairs view for WORD_MATCH puzzles.
 * Calls [onCompleted] with the question's canonical answer once every pair is matched.
 */
@Composable
fun WordMatchPuzzleBoard(
    questionKey: String,
    pairs: List<MatchPair>,
    correctAnswerToken: String,
    locked: Boolean,
    onCompleted: (String) -> Unit
) {
    val shuffledRight = remember(questionKey) { pairs.map { it.right }.shuffled() }
    var selectedLeft by remember(questionKey) { mutableStateOf<String?>(null) }
    val matchedLeft = remember(questionKey) { mutableStateMapOf<String, String>() }
    var wrongPair by remember(questionKey) { mutableStateOf<Pair<String, String>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "اختر عنصراً من اليمين ثم اضغط على ما يطابقه من اليسار",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        pairs.indices.forEach { idx ->
            val leftItem = pairs[idx].left
            val rightItem = shuffledRight[idx]
            val isLeftMatched = leftItem in matchedLeft.keys
            val isRightMatched = rightItem in matchedLeft.values
            val isLeftSelected = selectedLeft == leftItem
            val isLeftWrong = wrongPair?.first == leftItem
            val isRightWrong = wrongPair?.second == rightItem

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Right side (source term in RTL layout)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !locked && !isLeftMatched) {
                            wrongPair = null
                            selectedLeft = if (isLeftSelected) null else leftItem
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isLeftMatched -> EmeraldSuccess.copy(alpha = 0.2f)
                        isLeftWrong -> CrimsonError.copy(alpha = 0.2f)
                        isLeftSelected -> LuxuryGold.copy(alpha = 0.22f)
                        else -> NavyCard
                    },
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            isLeftMatched -> EmeraldSuccess
                            isLeftWrong -> CrimsonError
                            isLeftSelected -> LuxuryGold
                            else -> HairlineBorder
                        }
                    )
                ) {
                    Text(
                        text = leftItem,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLeftMatched) EmeraldSuccess else TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp)
                    )
                }

                // Left side (shuffled matching partner)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !locked && !isRightMatched && selectedLeft != null) {
                            val activeLeft = selectedLeft ?: return@clickable
                            val expectedRight = pairs.firstOrNull { it.left == activeLeft }?.right
                            if (expectedRight == rightItem) {
                                matchedLeft[activeLeft] = rightItem
                                selectedLeft = null
                                wrongPair = null
                                if (matchedLeft.size == pairs.size) {
                                    onCompleted(correctAnswerToken)
                                }
                            } else {
                                wrongPair = activeLeft to rightItem
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isRightMatched -> EmeraldSuccess.copy(alpha = 0.2f)
                        isRightWrong -> CrimsonError.copy(alpha = 0.2f)
                        else -> NavyDeep.copy(alpha = 0.85f)
                    },
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            isRightMatched -> EmeraldSuccess
                            isRightWrong -> CrimsonError
                            else -> HairlineBorder
                        }
                    )
                ) {
                    Text(
                        text = rightItem,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isRightMatched) EmeraldSuccess else TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp)
                    )
                }
            }
        }
        Text(
            text = "التقدم: ${matchedLeft.size} / ${pairs.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = GoldLight,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Compact mobile-friendly RTL Mini Crossword board.
 * Players solve clues by tapping one of the curated Arabic options (no awkward phone typing)
 * and see intersecting letters fill into the live grid immediately.
 */
@Composable
fun MiniCrosswordBoard(
    questionKey: String,
    gridSize: Int,
    gridRows: List<String>,
    clues: List<CrosswordClue>,
    fallbackOptions: List<String>,
    correctAnswerToken: String,
    locked: Boolean,
    onCompleted: (String) -> Unit
) {
    val filledCells = remember(questionKey) { mutableStateMapOf<Pair<Int, Int>, Char>() }
    var solvedClues by remember(questionKey) { mutableStateOf<Set<Int>>(emptySet()) }
    var wrongClueChoice by remember(questionKey) { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // RTL grid preview
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (r in 0 until gridSize) {
                val rowStr = gridRows.getOrNull(r).orEmpty()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until gridSize) {
                        val expected = rowStr.getOrNull(c) ?: '#'
                        val isBlocked = expected == '#'
                        val revealedChar = if (locked && !isBlocked) expected else filledCells[r to c]
                        val clueBadge = clues.firstOrNull { it.row == r && it.col == c }?.number

                        Box(
                            modifier = Modifier
                                .size(if (gridSize <= 4) 56.dp else 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isBlocked -> NavyDeep.copy(alpha = 0.5f)
                                        revealedChar != null -> EmeraldSuccess.copy(alpha = 0.22f)
                                        else -> NavyCard
                                    }
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = when {
                                        isBlocked -> HairlineBorder.copy(alpha = 0.2f)
                                        revealedChar != null -> EmeraldSuccess
                                        else -> LuxuryGold.copy(alpha = 0.65f)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isBlocked) {
                                if (clueBadge != null && revealedChar == null) {
                                    Text(
                                        text = "$clueBadge",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldLight,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                    )
                                }
                                Text(
                                    text = revealedChar?.toString().orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (revealedChar != null) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clues & safe tap-to-choose solution buttons
        clues.forEachIndexed { idx, clue ->
            val dirAr = if (clue.direction.equals("ACROSS", ignoreCase = true)) "أفقي" else "عمودي"
            val isSolved = idx in solvedClues || locked
            LuxuryCard(
                borderColor = if (isSolved) EmeraldSuccess else HairlineBorder,
                backgroundColor = NavyCard
            ) {
                Text(
                    text = "${clue.number} ($dirAr): ${clue.clue}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isSolved) EmeraldSuccess else TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (isSolved) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "الحل: ${clue.answer}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldSuccess
                    )
                }
            }
        }

        if (!locked && fallbackOptions.isNotEmpty()) {
            Text(
                text = "اختر مجموعة الكلمات الصحيحة لملء الشبكة:",
                style = MaterialTheme.typography.bodyMedium,
                color = GoldLight,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            fallbackOptions.forEach { opt ->
                val isWrong = wrongClueChoice == opt
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (opt == correctAnswerToken) {
                                wrongClueChoice = null
                                clues.forEach { clue ->
                                    clue.answer.forEachIndexed { i, ch ->
                                        val r = if (clue.direction.equals("ACROSS", ignoreCase = true)) clue.row else clue.row + i
                                        val c = if (clue.direction.equals("ACROSS", ignoreCase = true)) clue.col + i else clue.col
                                        filledCells[r to c] = ch
                                    }
                                }
                                solvedClues = clues.indices.toSet()
                                onCompleted(opt)
                            } else {
                                wrongClueChoice = opt
                                onCompleted(opt)
                            }
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isWrong) CrimsonError.copy(alpha = 0.2f) else NavyCard,
                    border = BorderStroke(1.5.dp, if (isWrong) CrimsonError else ElectricBlue.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Crash-inspired scrambled Arabic letter tiles displayed above the choice buttons
 * for SCRAMBLED_WORD challenges so players visually assemble the word effortlessly.
 */
@Composable
fun ScrambledLettersStrip(
    letters: List<String>,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty()) return
    val rows = remember(letters) { letters.chunked(6) }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "رتّب الحروف ذهنياً لتكوين الكلمة الصحيحة",
            style = MaterialTheme.typography.bodyMedium,
            color = ElectricBlue,
            textAlign = TextAlign.Center
        )
        rows.forEach { rowLetters ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowLetters.forEach { ch ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NavyDeep)
                            .border(1.5.dp, LuxuryGold.copy(alpha = 0.85f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldLight,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

