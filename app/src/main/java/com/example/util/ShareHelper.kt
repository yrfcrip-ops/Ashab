package com.example.util

import android.content.Context
import android.content.Intent
import com.example.model.ParaInfo
import com.example.model.PrayerTimesData
import com.example.model.SurahInfo
import kotlin.math.roundToInt

data class ShareVersePayload(
    val surahName: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val arabicText: String,
    val hindiText: String,
    val englishText: String,
    val audioUrl: String
)

object ShareHelper {

    fun shareText(context: Context, chooserTitle: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun formatVerseFull(payload: ShareVersePayload): String = buildString {
        appendLine("📖 ${payload.surahName} (${payload.surahNumber}:${payload.ayahNumber})")
        appendLine()
        if (payload.arabicText.isNotBlank()) {
            appendLine(payload.arabicText)
            appendLine()
        }
        if (payload.hindiText.isNotBlank()) {
            appendLine("हिन्दी: ${payload.hindiText}")
            appendLine()
        }
        if (payload.englishText.isNotBlank()) {
            appendLine("English: ${payload.englishText}")
            appendLine()
        }
        if (payload.audioUrl.isNotBlank()) {
            appendLine("🔊 Audio Recitation: ${payload.audioUrl}")
            appendLine()
        }
        append("— Shared via Noor Quran")
    }

    fun formatVerseTranslationsOnly(payload: ShareVersePayload): String = buildString {
        appendLine("📖 ${payload.surahName} (${payload.surahNumber}:${payload.ayahNumber})")
        appendLine()
        if (payload.hindiText.isNotBlank()) {
            appendLine("हिन्दी: ${payload.hindiText}")
            appendLine()
        }
        if (payload.englishText.isNotBlank()) {
            appendLine("English: ${payload.englishText}")
            appendLine()
        }
        append("— Shared via Noor Quran")
    }

    fun formatVerseArabicOnly(payload: ShareVersePayload): String = buildString {
        appendLine("📖 ${payload.surahName} (${payload.surahNumber}:${payload.ayahNumber})")
        appendLine()
        appendLine(payload.arabicText)
        appendLine()
        append("— Shared via Noor Quran")
    }

    fun formatAudioLink(payload: ShareVersePayload): String = buildString {
        appendLine("🔊 Listen to ${payload.surahName} (${payload.surahNumber}:${payload.ayahNumber})")
        appendLine(payload.audioUrl)
        append("— Shared via Noor Quran")
    }

    fun formatSurahSummary(surah: SurahInfo): String = buildString {
        appendLine("📖 Surah ${surah.number}: ${surah.englishName} (${surah.arabicName})")
        appendLine("Meaning: ${surah.englishTranslation}")
        appendLine("Revelation: ${surah.revelationType} • ${surah.ayahCount} Verses")
        appendLine()
        append("Read in Arabic, Hindi & English with audio recitation on Noor Quran.")
    }

    fun formatParaSummary(para: ParaInfo): String = buildString {
        appendLine("📖 Para ${para.number}: ${para.englishName} (${para.arabicName})")
        appendLine("पारा ${para.number}: ${para.hindiName}")
        appendLine("Range: ${para.startRef} → ${para.endRef}")
        appendLine()
        append("Read all 30 Paras in Arabic, Hindi & English with audio recitation on Noor Quran.")
    }

    fun formatPrayerTimes(data: PrayerTimesData): String = buildString {
        appendLine("🕌 Namaz Prayer Times — ${data.locationLabel}")
        if (data.hijriDate.isNotBlank()) {
            appendLine("📅 ${data.hijriDate} (${data.gregorianDate})")
        } else if (data.gregorianDate.isNotBlank()) {
            appendLine("📅 ${data.gregorianDate}")
        }
        appendLine()
        data.prayers.forEach { prayer ->
            appendLine("• ${prayer.name} (${prayer.hindiName}): ${prayer.timeFormatted}")
        }
        appendLine()
        appendLine("🧭 Qibla Direction: ${data.qiblaDegrees.roundToInt()}° ${data.qiblaCardinal} from True North")
        append("— Shared via Noor Quran")
    }

    fun formatAppShareMessage(): String = buildString {
        appendLine("🌙 Noor Quran — Read & Listen to the Holy Quran")
        appendLine()
        appendLine("• Complete 114 Surahs & all 30 Paras")
        appendLine("• Arabic Uthmani, Hindi (हिन्दी) & English translations")
        appendLine("• Verse-by-verse audio recitation")
        appendLine("• Multilingual keyword search across English, Hindi & Arabic")
        appendLine("• Location-based Namaz prayer times & Qibla direction")
    }

    fun formatInviteMessage(customNote: String = ""): String = buildString {
        appendLine("Assalamu Alaikum! 🌙")
        appendLine()
        val trimmedNote = customNote.trim()
        if (trimmedNote.isNotEmpty()) {
            appendLine(trimmedNote)
            appendLine()
        }
        appendLine("I'm inviting you to read and listen to the Holy Quran with me on Noor Quran:")
        appendLine("• All 114 Surahs & 30 Paras (Juz)")
        appendLine("• Arabic Uthmani script with हिन्दी & English translations")
        appendLine("• Verse-by-verse audio recitation & multilingual keyword search")
        appendLine("• Accurate local Namaz prayer times & Qibla compass")
    }.trimEnd()
}
