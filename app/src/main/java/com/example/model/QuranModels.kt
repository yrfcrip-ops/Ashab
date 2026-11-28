package com.example.model

data class SurahInfo(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val ayahCount: Int,
    val revelationType: String
)

data class AyahItem(
    val globalNumber: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val arabicText: String,
    val hindiText: String,
    val englishText: String,
    val audioUrl: String,
    val juz: Int,
    val page: Int,
    val sajda: Boolean
)

data class ParaInfo(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val hindiName: String,
    val startRef: String,
    val endRef: String
)

data class ParaAyahItem(
    val ayah: AyahItem,
    val surahEnglishName: String,
    val surahArabicName: String
)

object QuranParas {
    val all = listOf(
        ParaInfo(1, "الم", "Alif-Laam-Meem", "अलिफ़-लाम-मीम", "Al-Faatiha 1:1", "Al-Baqara 2:141"),
        ParaInfo(2, "سَيَقُولُ", "Sayaqool", "सयक़ूल", "Al-Baqara 2:142", "Al-Baqara 2:252"),
        ParaInfo(3, "تِلْكَ ٱلرُّسُلُ", "Tilkal Rusull", "तिलकर-रुसुल", "Al-Baqara 2:253", "Aal-i-Imraan 3:92"),
        ParaInfo(4, "لَنْ تَنَالُوا", "Lan Tana Loo", "लन तनालू", "Aal-i-Imraan 3:93", "An-Nisaa 4:23"),
        ParaInfo(5, "وَٱلْمُحْصَنَاتُ", "Wal Mohsanat", "वल-मुहसनात", "An-Nisaa 4:24", "An-Nisaa 4:147"),
        ParaInfo(6, "لَا يُحِبُّ ٱللَّهُ", "La Yuhibbullah", "ला युहिब्बुल्लाह", "An-Nisaa 4:148", "Al-Maaida 5:81"),
        ParaInfo(7, "وَإِذَا سَمِعُوا", "Wa Iza Samiu", "व इज़ा समिऊ", "Al-Maaida 5:82", "Al-An'aam 6:110"),
        ParaInfo(8, "وَلَوْ أَنَّنَا", "Wa Lau Annana", "व लौ अन्नना", "Al-An'aam 6:111", "Al-A'raaf 7:87"),
        ParaInfo(9, "قَالَ ٱلْمَلَأُ", "Qalal Malao", "क़ालल-मलउ", "Al-A'raaf 7:88", "Al-Anfaal 8:40"),
        ParaInfo(10, "وَٱعْلَمُوا", "Wa A'lamu", "वअलमू", "Al-Anfaal 8:41", "At-Tawba 9:92"),
        ParaInfo(11, "يَعْتَذِرُونَ", "Yatazeroon", "यअतज़िरून", "At-Tawba 9:93", "Hud 11:5"),
        ParaInfo(12, "وَمَا مِنْ دَابَّةٍ", "Wa Mamin Da'abat", "व मा मिन दाब्बतिन", "Hud 11:6", "Yusuf 12:52"),
        ParaInfo(13, "وَمَا أُبَرِّئُ", "Wa Ma Ubrioo", "व मा उबर्रिउ", "Yusuf 12:53", "Ibrahim 14:52"),
        ParaInfo(14, "رُبَمَا", "Rubama", "रुबमा", "Al-Hijr 15:1", "An-Nahl 16:128"),
        ParaInfo(15, "سُبْحَانَ ٱلَّذِي", "Subhanallazi", "सुब्हानल्लज़ी", "Al-Israa 17:1", "Al-Kahf 18:74"),
        ParaInfo(16, "قَالَ أَلَمْ", "Qal Alam", "क़ाल अलम", "Al-Kahf 18:75", "Taa-Haa 20:135"),
        ParaInfo(17, "ٱقْتَرَبَ", "Aqtarabo", "इक़्तरब", "Al-Anbiyaa 21:1", "Al-Hajj 22:78"),
        ParaInfo(18, "قَدْ أَفْلَحَ", "Qadd Aflaha", "क़द अफ़्लह", "Al-Muminoon 23:1", "Al-Furqaan 25:20"),
        ParaInfo(19, "وَقَالَ ٱلَّذِينَ", "Wa Qalallazina", "व क़ालल्लज़ीना", "Al-Furqaan 25:21", "An-Naml 27:55"),
        ParaInfo(20, "أَمَّنْ خَلَقَ", "A'man Khalaq", "अम्मन ख़लक़", "An-Naml 27:56", "Al-Ankaboot 29:45"),
        ParaInfo(21, "ٱتْلُ مَا أُوحِيَ", "Utlu Ma Oohi", "उत्लु मा ऊहिय", "Al-Ankaboot 29:46", "Al-Ahzaab 33:30"),
        ParaInfo(22, "وَمَنْ يَقْنُتْ", "Wa Manyaqnut", "व मंयक़्नुत", "Al-Ahzaab 33:31", "Yaseen 36:27"),
        ParaInfo(23, "وَمَا لِيَ", "Wa Mali", "व मालिय", "Yaseen 36:28", "Az-Zumar 39:31"),
        ParaInfo(24, "فَمَنْ أَظْلَمُ", "Faman Azlam", "फ़मन अज़्लमु", "Az-Zumar 39:32", "Fussilat 41:46"),
        ParaInfo(25, "إِلَيْهِ يُرَدُّ", "Elahe Yuruddo", "इलैहि युरद्दु", "Fussilat 41:47", "Al-Jaathiya 45:37"),
        ParaInfo(26, "حم", "Ha'a Meem", "हा-मीम", "Al-Ahqaaf 46:1", "Adh-Dhaariyat 51:30"),
        ParaInfo(27, "قَالَ فَمَا خَطْبُكُمْ", "Qala Fama Khatbukum", "क़ाल फ़मा ख़त्बुकुम", "Adh-Dhaariyat 51:31", "Al-Hadid 57:29"),
        ParaInfo(28, "قَدْ سَمِعَ ٱللَّهُ", "Qadd Sami Allah", "क़द समिअल्लाह", "Al-Mujaadila 58:1", "At-Tahrim 66:12"),
        ParaInfo(29, "تَبَارَكَ ٱلَّذِي", "Tabarakallazi", "तबारकल्लज़ी", "Al-Mulk 67:1", "Al-Mursalaat 77:50"),
        ParaInfo(30, "عَمَّ يَتَسَاءَلُونَ", "Amma Yatasa'aloon", "अम्म यतसाअलून", "An-Naba 78:1", "An-Naas 114:6")
    )

    fun findByNumber(number: Int): ParaInfo? = all.firstOrNull { it.number == number }
}

data class Reciter(
    val id: String,
    val name: String,
    val arabicName: String,
    val style: String
)

object QuranReciters {
    val all = listOf(
        Reciter("ar.alafasy", "Mishary Rashid Alafasy", "مشاري راشد العفاسي", "Murattal • Kuwait"),
        Reciter("ar.abdulbasitmurattal", "Abdul Basit Abdus Samad", "عبد الباسط عبد الصمد", "Murattal • Egypt"),
        Reciter("ar.husary", "Mahmoud Khalil Al-Husary", "محمود خليل الحصري", "Mujawwad / Clear • Egypt"),
        Reciter("ar.minshawi", "Mohamed Siddiq El-Minshawi", "محمد صديق المنشاوي", "Murattal • Egypt")
    )

    fun findById(id: String): Reciter = all.firstOrNull { it.id == id } ?: all.first()

    fun buildAudioUrl(reciterId: String, globalAyahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/128/$reciterId/$globalAyahNumber.mp3"
}

enum class SearchLanguage(val label: String, val editionId: String) {
    AUTO("Auto", ""),
    ENGLISH("English", "en.sahih"),
    HINDI("हिन्दी", "hi.hindi"),
    ARABIC("العربية", "quran-simple-clean")
}

data class SearchResultItem(
    val globalNumber: Int,
    val surahNumber: Int,
    val surahEnglishName: String,
    val surahArabicName: String,
    val numberInSurah: Int,
    val arabicText: String,
    val hindiText: String,
    val englishText: String,
    val matchedSnippet: String,
    val matchedLanguage: SearchLanguage,
    val audioUrl: String,
    val isEnriched: Boolean
)

data class PrayerTimeEntry(
    val name: String,
    val arabicName: String,
    val hindiName: String,
    val time24: String,
    val timeFormatted: String,
    val isNext: Boolean,
    val isPassed: Boolean
)

data class PrayerTimesData(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val hijriDate: String,
    val gregorianDate: String,
    val timezone: String,
    val methodName: String,
    val qiblaDegrees: Double,
    val qiblaCardinal: String,
    val prayers: List<PrayerTimeEntry>,
    val nextPrayerName: String,
    val nextPrayerTimeFormatted: String,
    val nextPrayerTargetEpochMs: Long
)

data class CalculationMethodOption(
    val id: Int,
    val name: String,
    val regionNote: String
)

data class JuristicSchoolOption(
    val id: Int,
    val name: String,
    val note: String
)

object PrayerOptions {
    val methods = listOf(
        CalculationMethodOption(1, "University of Islamic Sciences, Karachi", "India, Pakistan, Bangladesh"),
        CalculationMethodOption(3, "Muslim World League (MWL)", "Global Standard"),
        CalculationMethodOption(2, "Islamic Society of North America (ISNA)", "North America"),
        CalculationMethodOption(4, "Umm Al-Qura University, Makkah", "Saudi Arabia"),
        CalculationMethodOption(5, "Egyptian General Authority of Survey", "Africa & Middle East")
    )

    val schools = listOf(
        JuristicSchoolOption(0, "Standard (Shafi, Maliki, Hanbali)", "Earlier Asr time"),
        JuristicSchoolOption(1, "Hanafi", "Later Asr time (common in South Asia)")
    )

    fun findMethod(id: Int): CalculationMethodOption =
        methods.firstOrNull { it.id == id } ?: methods.first()

    fun findSchool(id: Int): JuristicSchoolOption =
        schools.firstOrNull { it.id == id } ?: schools.first()
}
