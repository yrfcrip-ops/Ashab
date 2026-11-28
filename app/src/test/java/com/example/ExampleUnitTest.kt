package com.example

import com.example.data.local.ArabicTextNormalizer
import com.example.data.remote.AyahDto
import com.example.data.remote.SajdaFlag
import com.example.data.remote.SajdaFlagAdapter
import com.example.model.PrayerTimeEntry
import com.example.model.PrayerTimesData
import com.example.model.QuranParas
import com.example.model.QuranReciters
import com.example.util.ShareHelper
import com.example.util.ShareVersePayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun arabicNormalizer_stripsTashkeelAndNormalizesAlef() {
        val uthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val clean = ArabicTextNormalizer.stripDiacritics(uthmani)
        assertTrue(clean.contains("بسم"))
        assertTrue(clean.contains("الله"))
        assertTrue(clean.contains("الرحمن"))
    }

    @Test
    fun reciterAudioUrlBuilder_createsValidMp3Url() {
        val url = QuranReciters.buildAudioUrl("ar.alafasy", 262)
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3", url)
    }

    @Test
    fun sajdaAdapter_handlesBooleanAndObjectPayloadsInAyahDto() {
        val moshi = Moshi.Builder()
            .add(SajdaFlagAdapter())
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(AyahDto::class.java)
        val nonSajda = adapter.fromJson("""{"number":1,"text":"test","numberInSurah":1,"juz":1,"page":1,"sajda":false}""")!!
        val withSajda = adapter.fromJson("""{"number":1160,"text":"test","numberInSurah":206,"juz":9,"page":176,"sajda":{"id":1,"recommended":true,"obligatory":false}}""")!!
        assertFalse(nonSajda.sajda.isSajda)
        assertTrue(withSajda.sajda.isSajda)
    }

    @Test
    fun quranParas_containsAll30ParasInOrder() {
        assertEquals(30, QuranParas.all.size)
        assertEquals((1..30).toList(), QuranParas.all.map { it.number })
        assertEquals("Alif-Laam-Meem", QuranParas.findByNumber(1)?.englishName)
        assertEquals("Amma Yatasa'aloon", QuranParas.findByNumber(30)?.englishName)
    }

    @Test
    fun shareHelper_formatsVersePrayerAndInviteMessages() {
        val verseText = ShareHelper.formatVerseFull(
            ShareVersePayload(
                surahName = "Al-Faatiha",
                surahNumber = 1,
                ayahNumber = 1,
                arabicText = "بِسْمِ ٱللَّهِ",
                hindiText = "अल्लाह के नाम से",
                englishText = "In the name of Allah",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3"
            )
        )
        assertTrue(verseText.contains("Al-Faatiha (1:1)"))
        assertTrue(verseText.contains("हिन्दी: अल्लाह के नाम से"))
        assertTrue(verseText.contains("English: In the name of Allah"))
        assertTrue(verseText.contains("1.mp3"))

        val prayerText = ShareHelper.formatPrayerTimes(
            PrayerTimesData(
                locationLabel = "New Delhi, India",
                latitude = 28.6139,
                longitude = 77.2090,
                hijriDate = "15 Ramadan 1447",
                gregorianDate = "05 Mar 2026",
                timezone = "Asia/Kolkata",
                methodName = "Karachi",
                qiblaDegrees = 266.4,
                qiblaCardinal = "W",
                prayers = listOf(
                    PrayerTimeEntry(
                        name = "Fajr",
                        arabicName = "الفجر",
                        hindiName = "फ़ज्र",
                        time24 = "05:12",
                        timeFormatted = "05:12 AM",
                        isNext = false,
                        isPassed = false
                    )
                ),
                nextPrayerName = "Fajr",
                nextPrayerTimeFormatted = "05:12 AM",
                nextPrayerTargetEpochMs = 0L
            )
        )
        assertTrue(prayerText.contains("New Delhi, India"))
        assertTrue(prayerText.contains("Fajr (फ़ज्र): 05:12 AM"))
        assertTrue(prayerText.contains("266° W"))

        val inviteDefault = ShareHelper.formatInviteMessage()
        assertTrue(inviteDefault.contains("Noor Quran"))
        assertTrue(inviteDefault.contains("114 Surahs & 30 Paras"))

        val inviteCustom = ShareHelper.formatInviteMessage("Join me for Friday Surah Al-Kahf!")
        assertTrue(inviteCustom.contains("Join me for Friday Surah Al-Kahf!"))
    }
}
