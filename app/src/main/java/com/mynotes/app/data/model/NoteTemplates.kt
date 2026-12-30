package com.mynotes.app.data.model

import com.mynotes.app.data.db.Note
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class NoteTemplate(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val type: String, // "text" | "list"
    val colorKey: String,
    val backgroundId: String,
    val bodyAr: String = "",
    val bodyEn: String = "",
    val itemsAr: List<String> = emptyList(),
    val itemsEn: List<String> = emptyList()
) {
    fun toNote(isArabic: Boolean, labelId: String = ""): Note {
        val now = System.currentTimeMillis()
        val dateStr = SimpleDateFormat("d MMM yyyy", if (isArabic) Locale("ar", "EG") else Locale.US).format(Date(now))
        val noteTitle = "${if (isArabic) titleAr else titleEn} — $dateStr"
        val body = if (isArabic) bodyAr else bodyEn
        val rawItems = if (isArabic) itemsAr else itemsEn
        return Note(
            id = UUID.randomUUID().toString().take(12),
            type = type,
            title = noteTitle,
            body = if (type == "text") body else "",
            parts = if (type == "text") listOf(NotePart(type = "text", value = body)) else emptyList(),
            items = if (type == "list") rawItems.map { ChecklistItem(text = it, done = false) } else emptyList(),
            labelId = labelId,
            colorKey = colorKey,
            backgroundId = backgroundId,
            createdAt = now,
            updatedAt = now
        )
    }
}

object NoteTemplates {
    val ALL: List<NoteTemplate> = listOf(
        NoteTemplate(
            id = "journal",
            titleAr = "يومياتي",
            titleEn = "Daily Journal",
            subtitleAr = "أفكار اليوم والامتنان والأهداف",
            subtitleEn = "Highlights, gratitude & goals",
            type = "text",
            colorKey = "3",
            backgroundId = "paper",
            bodyAr = "أهم ما حدث اليوم:\n• \n\nأشياء أمتن لها:\n• \n\nهدف الغد:\n• ",
            bodyEn = "Today's highlights:\n• \n\nGrateful for:\n• \n\nTomorrow's goal:\n• "
        ),
        NoteTemplate(
            id = "meeting",
            titleAr = "محضر اجتماع",
            titleEn = "Meeting Notes",
            subtitleAr = "الحضور والنقاط والقرارات",
            subtitleEn = "Attendees, agenda & action items",
            type = "text",
            colorKey = "6",
            backgroundId = "grid",
            bodyAr = "الموضوع: \nالحضور: \n\nالنقاط الرئيسية:\n• \n• \n\nالقرارات والمهام القادمة:\n• ",
            bodyEn = "Topic: \nAttendees: \n\nKey points:\n• \n• \n\nAction items:\n• "
        ),
        NoteTemplate(
            id = "weekly",
            titleAr = "خطة أسبوعية",
            titleEn = "Weekly Plan",
            subtitleAr = "ترتيب مهام الأسبوع حسب الأولوية",
            subtitleEn = "Organize tasks by priority",
            type = "list",
            colorKey = "5",
            backgroundId = "",
            itemsAr = listOf(
                "أهم هدف هذا الأسبوع",
                "مهمة عمل / دراسة #1",
                "مهمة عمل / دراسة #2",
                "متابعة شخصية أو عائلية",
                "مراجعة الإنجازات نهاية الأسبوع"
            ),
            itemsEn = listOf(
                "Main goal this week",
                "Work / study task #1",
                "Work / study task #2",
                "Personal or family follow-up",
                "Weekend review"
            )
        ),
        NoteTemplate(
            id = "travel",
            titleAr = "قائمة سفر",
            titleEn = "Travel Checklist",
            subtitleAr = "الأوراق والملابس والضروريات",
            subtitleEn = "Documents, clothes & essentials",
            type = "list",
            colorKey = "4",
            backgroundId = "",
            itemsAr = listOf(
                "البطاقة الشخصية / جواز السفر",
                "شاحن الهاتف والباور بانك",
                "ملابس مناسبة للطقس",
                "الأدوية ومستلزمات العناية",
                "تأكيد الحجز والتذاكر"
            ),
            itemsEn = listOf(
                "ID / Passport",
                "Phone charger & power bank",
                "Weather-appropriate clothes",
                "Medicines & toiletries",
                "Confirm tickets & bookings"
            )
        ),
        NoteTemplate(
            id = "shopping",
            titleAr = "قائمة تسوق",
            titleEn = "Shopping List",
            subtitleAr = "احتياجات البيت والمشتريات",
            subtitleEn = "Groceries & household items",
            type = "list",
            colorKey = "2",
            backgroundId = "",
            itemsAr = listOf(
                "خبز",
                "حليب ومنتجات ألبان",
                "خضروات وفواكه",
                "مستلزمات منزلية"
            ),
            itemsEn = listOf(
                "Bread",
                "Milk & dairy",
                "Vegetables & fruits",
                "Household essentials"
            )
        ),
        NoteTemplate(
            id = "idea",
            titleAr = "فكرة سريعة",
            titleEn = "Quick Idea",
            subtitleAr = "تدوين فكرة وخطوتها الأولى",
            subtitleEn = "Capture an idea & next step",
            type = "text",
            colorKey = "7",
            backgroundId = "",
            bodyAr = "الفكرة:\n\nلماذا هي مهمة؟\n\nالخطوة الأولى لتنفيذها:\n• ",
            bodyEn = "Idea:\n\nWhy it matters:\n\nFirst step:\n• "
        )
    )
}
