package com.alsabyani.fakkir

import com.alsabyani.fakkir.data.model.Question
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuestionImageCoverageTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun everySeedImageKeyHasABundledDrawableFile() {
        val seedFile = File("src/main/assets/questions_seed.json")
        assertTrue("questions_seed.json must exist", seedFile.exists())

        val questions = json.decodeFromString<List<Question>>(seedFile.readText(Charsets.UTF_8))
        val visualQuestions = questions.filter { !it.imageKey.isNullOrBlank() }
        assertTrue("Expected bundled visual questions with imageKey", visualQuestions.isNotEmpty())

        val drawableDir = File("src/main/res/drawable")
        val drawableNodpiDir = File("src/main/res/drawable-nodpi")
        val availableNames = buildSet {
            drawableDir.listFiles()?.forEach { add(it.nameWithoutExtension) }
            drawableNodpiDir.listFiles()?.forEach { add(it.nameWithoutExtension) }
        }

        visualQuestions.forEach { q ->
            val key = q.imageKey!!.trim().lowercase()
            val expected = if (key.startsWith("img_")) key else "img_$key"
            assertTrue(
                "Missing drawable '$expected' for question ${q.id} (imageKey=$key)",
                expected in availableNames || key in availableNames
            )
        }
    }
}
