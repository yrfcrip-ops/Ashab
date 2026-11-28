package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AyahItem
import com.example.model.QuranReciters
import com.example.model.SurahInfo

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val ayahCount: Int,
    val revelationType: String
) {
    fun toDomain(): SurahInfo = SurahInfo(
        number = number,
        arabicName = arabicName,
        englishName = englishName,
        englishTranslation = englishTranslation,
        ayahCount = ayahCount,
        revelationType = revelationType
    )
}

@Entity(
    tableName = "ayahs",
    indices = [Index(value = ["surahNumber"])]
)
data class AyahEntity(
    @PrimaryKey val globalNumber: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val arabicText: String,
    val arabicCleanText: String,
    val hindiText: String,
    val englishText: String,
    val juz: Int,
    val page: Int,
    val sajda: Boolean
) {
    fun toDomain(reciterId: String): AyahItem = AyahItem(
        globalNumber = globalNumber,
        surahNumber = surahNumber,
        numberInSurah = numberInSurah,
        arabicText = arabicText,
        hindiText = hindiText,
        englishText = englishText,
        audioUrl = QuranReciters.buildAudioUrl(reciterId, globalNumber),
        juz = juz,
        page = page,
        sajda = sajda
    )
}

@Entity(tableName = "cached_paras")
data class CachedParaEntity(
    @PrimaryKey val paraNumber: Int,
    val ayahCount: Int,
    val cachedAt: Long = System.currentTimeMillis()
)

object ArabicTextNormalizer {
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06DC\\u06DF-\\u06E8\\u06EA-\\u06ED]")

    fun stripDiacritics(input: String): String {
        return diacriticsRegex.replace(input, "")
            .replace('ٱ', 'ا')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
    }
}
