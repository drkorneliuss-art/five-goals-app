package com.shamil.fivegoals

import com.shamil.fivegoals.content.EnglishContent
import com.shamil.fivegoals.content.FaithContent
import com.shamil.fivegoals.content.FitnessContent
import com.shamil.fivegoals.content.IncomeContent
import com.shamil.fivegoals.content.SpeechContent
import com.shamil.fivegoals.data.WordState
import com.shamil.fivegoals.logic.EnglishCourse
import com.shamil.fivegoals.ui.buildTest
import org.junit.Assert.*
import org.junit.Test
import java.io.File

object TestWords { val words by lazy { EnglishContent.parse(File("src/main/assets/english_1000.json").readText()) } }

class EnglishCourseTest {
    @Test fun lessonsLayout() {
        assertEquals(84, EnglishCourse.lessonCount(1000))
        assertEquals(1..12, EnglishCourse.wordsOf(1, 1000))
        assertEquals(997..1000, EnglishCourse.wordsOf(84, 1000))
        assertEquals(1, EnglishCourse.lessonOf(12)); assertEquals(2, EnglishCourse.lessonOf(13))
    }
    @Test fun oneLessonPerDay() {
        assertEquals(1, EnglishCourse.unlocked(null, 100, 84))
        assertEquals(1, EnglishCourse.unlocked(100, 100, 84))
        assertEquals(8, EnglishCourse.unlocked(100, 107, 84))
        assertEquals(84, EnglishCourse.unlocked(100, 400, 84))
    }
    @Test fun spacedRepetitionOneDayWeekMonth() {
        val t = 1000L
        val s1 = EnglishCourse.known(null, t); assertEquals(WordState(1, t + 1, 0), s1)
        val s2 = EnglishCourse.known(s1, t + 1); assertEquals(WordState(2, t + 8, 0), s2)
        val s3 = EnglishCourse.known(s2, t + 8); assertEquals(WordState(3, t + 38, 0), s3)
        val s4 = EnglishCourse.known(s3, t + 38); assertEquals(EnglishCourse.MASTERED, s4.stage)
        val back = EnglishCourse.unknown(s3, t + 38); assertEquals(WordState(1, t + 39, 1), back)
        val m = mapOf(1 to s1, 2 to s2, 3 to s4, 4 to back)
        assertEquals(listOf(1), EnglishCourse.dueWords(m, t + 1))
        assertEquals(listOf(1, 2), EnglishCourse.dueWords(m, t + 8))
        assertEquals(3, EnglishCourse.learnedCount(m))
        assertEquals(1, EnglishCourse.masteredCount(m))
    }
    @Test fun scoreAndBlank() {
        assertEquals(83, EnglishCourse.testScore(15, 18)); assertEquals(0, EnglishCourse.testScore(0, 0))
        assertEquals("I _____ here.", EnglishCourse.blank("I live here.", "live"))
        assertEquals("The _____ is someone's.", EnglishCourse.blank("The other is someone's.", "other"))
    }
    @Test fun wordListIsComplete() {
        val w = TestWords.words
        assertEquals(1000, w.size)
        assertEquals((1..1000).toList(), w.map { it.n })
        assertEquals(1000, w.map { it.word.lowercase() }.toSet().size)
        w.forEach {
            assertTrue(it.word, it.ru.isNotBlank() && it.ipa.isNotBlank() && it.example.isNotBlank() && it.exampleRu.isNotBlank())
            assertTrue(it.word + ": " + it.example, EnglishCourse.blank(it.example, it.form).contains("_____"))
            assertTrue(it.tatoebaId > 0)
        }
        assertEquals("the", w.first().word)
    }
    @Test fun miniTestIsValid() {
        val all = TestWords.words
        for (n in listOf(1, 40, 84)) {
            val lesson = all.filter { it.n in EnglishCourse.wordsOf(n, 1000) }
            val qs = buildTest(lesson, all, n)
            assertEquals(lesson.size + minOf(6, lesson.size), qs.size)
            qs.forEach { q -> assertTrue(q.answer in q.options.indices); assertEquals(q.options.size, q.options.toSet().size) }
        }
    }
}

class ContentTest {
    @Test fun everyDuaHasSourceAndGrade() {
        val ids = FaithContent.duas.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        FaithContent.duas.forEach { d ->
            assertTrue(d.id, d.sources.isNotEmpty() && d.sources.all { it.url.startsWith("https://") })
            assertTrue(d.id, d.grade.isNotBlank() && d.arabic.isNotBlank() && d.translit.isNotBlank() && d.translation.isNotBlank() && d.whenToRead.isNotBlank())
            if (d.uncertain) assertTrue(d.id, d.note.isNotBlank())
            assertFalse(d.id + " tatweel", d.arabic.contains('\u0640'))
        }
        assertTrue(FaithContent.duas.size >= 30)
        assertEquals(setOf("d.home", "d.arafah"), FaithContent.duas.filter { it.uncertain }.map { it.id }.toSet())
    }
    @Test fun hajjAndNamaz() {
        val ids = FaithContent.hajjItems.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(FaithContent.rites.size >= 6)
        assertTrue(FaithContent.namazSteps.all { it.sources.isNotEmpty() })
    }
    @Test fun otherContent() {
        assertTrue(SpeechContent.twisters.size >= 45)
        assertEquals(SpeechContent.twisters.size, SpeechContent.twisters.map { it.id }.toSet().size)
        assertTrue(SpeechContent.exercises.size >= 12)
        val all = FitnessContent.program.flatMap { it.exercises }
        assertEquals(4, FitnessContent.program.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { assertTrue(it.id, it.technique.isNotEmpty() && it.mistakes.isNotEmpty()) }
        assertTrue(IncomeContent.prompts.size >= 10)
        assertEquals(10, EnglishContent.grammar.size)
    }
}
