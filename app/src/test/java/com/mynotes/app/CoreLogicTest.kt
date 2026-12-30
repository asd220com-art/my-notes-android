package com.mynotes.app

import com.mynotes.app.data.backup.BackupManager
import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.model.ChecklistItem
import com.mynotes.app.data.model.NotePart
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.VoiceRecording
import com.mynotes.app.data.prefs.PinHasher
import com.mynotes.app.updater.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    @Test
    fun noteUtils_normalizeMergesAdjacentTextAndWrapsImages() {
        val raw = listOf(
            NotePart(type = "img", src = "/a.jpg", widthPercent = 60),
            NotePart(type = "img", src = "/b.jpg", widthPercent = 100)
        )
        val norm = NoteUtils.normalizeParts(raw)
        assertEquals("text", norm.first().type)
        assertEquals("text", norm.last().type)
        assertEquals(5, norm.size)
    }

    @Test
    fun noteUtils_countsAndDurationFormatCorrectly() {
        assertEquals(3, NoteUtils.wordCount("مرحبا بك هنا"))
        assertEquals(10, NoteUtils.charCount("مرحبا بك هنا"))
        assertEquals("01:05", NoteUtils.formatDuration(65_000L))
        assertEquals("1:01:05", NoteUtils.formatDuration(3_665_000L))
    }

    @Test
    fun noteUtils_formatShareTextForChecklist() {
        val out = NoteUtils.formatShareText(
            title = "مشتريات",
            type = "list",
            body = "",
            items = listOf(
                ChecklistItem(text = "حليب", done = false),
                ChecklistItem(text = "خبز", done = true)
            )
        )
        assertTrue(out.contains("مشتريات"))
        assertTrue(out.contains("☐ حليب"))
        assertTrue(out.contains("☑ خبز"))
    }

    @Test
    fun backupManager_parsesOriginalHtmlV1Backup() {
        val v1Json = """
            {
              "app": "notes",
              "v": 1,
              "labels": [{"id": "lab1", "name": "عمل"}],
              "notes": [{
                "id": "n1",
                "type": "text",
                "title": "ملاحظة قديمة",
                "body": "محتوى تجريبي",
                "pin": true,
                "arch": false,
                "del": 0,
                "t": 1700000000000,
                "c": 1699999000000,
                "lab": "lab1",
                "col": "5",
                "bg": "night"
              }]
            }
        """.trimIndent()

        val result = BackupManager.parseBackupJson(v1Json).getOrThrow()
        assertEquals(1, result.labels.size)
        assertEquals("عمل", result.labels[0].name)
        assertEquals(1, result.notes.size)
        assertEquals("ملاحظة قديمة", result.notes[0].title)
        assertTrue(result.notes[0].isPinned)
        assertEquals("5", result.notes[0].colorKey)
    }

    @Test
    fun backupManager_roundTripsV2WithRecordingsAndReminders() {
        val note = Note(
            id = "abc123",
            type = "text",
            title = "اجتماع",
            body = "ملخص الاجتماع",
            parts = listOf(NotePart(type = "text", value = "ملخص الاجتماع")),
            recordings = listOf(
                VoiceRecording(
                    id = "r1",
                    name = "تسجيل 1",
                    filePath = "/files/audio/r1.m4a",
                    durationMs = 12_500L,
                    waveform = listOf(0.2f, 0.8f, 0.5f)
                )
            ),
            reminderAt = 1800000000000L
        )
        val exported = BackupManager.exportToJson(listOf(note), listOf(LabelEntity("l1", "شخصي")))
        val parsed = BackupManager.parseBackupJson(exported).getOrThrow()
        assertEquals(1, parsed.notes.size)
        assertEquals(1, parsed.notes[0].recordings.size)
        assertEquals("تسجيل 1", parsed.notes[0].recordings[0].name)
        assertEquals(1800000000000L, parsed.notes[0].reminderAt)
    }

    @Test
    fun versionComparator_comparesSemverAndCodesCorrectly() {
        assertTrue(VersionComparator.isNewer("1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewer("v2.0.0", "1.9.9"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.2"))
        assertTrue(VersionComparator.isNewer("1.0.0", "1.0.0", remoteCode = 2, currentCode = 1))
    }

    @Test
    fun pinHasher_verifiesCorrectPinOnly() {
        val hash = PinHasher.hash("1234")
        assertTrue(PinHasher.verify("1234", hash))
        assertFalse(PinHasher.verify("4321", hash))
        assertFalse(PinHasher.verify("1234", ""))
    }
}
