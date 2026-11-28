package com.example.data.remote

import com.squareup.moshi.FromJson
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.ToJson

data class SajdaFlag(val isSajda: Boolean = false)

class SajdaFlagAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): SajdaFlag {
        return when (reader.peek()) {
            JsonReader.Token.BOOLEAN -> SajdaFlag(reader.nextBoolean())
            JsonReader.Token.BEGIN_OBJECT -> {
                reader.skipValue()
                SajdaFlag(true)
            }
            else -> {
                reader.skipValue()
                SajdaFlag(false)
            }
        }
    }

    @ToJson
    fun toJson(writer: JsonWriter, value: SajdaFlag?) {
        writer.value(value?.isSajda ?: false)
    }
}

@JsonClass(generateAdapter = true)
data class SurahListResponse(
    val code: Int = 0,
    val status: String = "",
    val data: List<SurahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SurahDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val numberOfAyahs: Int = 0,
    val revelationType: String = ""
)

@JsonClass(generateAdapter = true)
data class SurahEditionsResponse(
    val code: Int = 0,
    val status: String = "",
    val data: List<SurahEditionDataDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SurahEditionDataDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val revelationType: String = "",
    val numberOfAyahs: Int = 0,
    val ayahs: List<AyahDto> = emptyList(),
    val edition: EditionDto? = null
)

@JsonClass(generateAdapter = true)
data class AyahDto(
    val number: Int = 0,
    val audio: String? = null,
    val text: String = "",
    val numberInSurah: Int = 0,
    val juz: Int = 1,
    val page: Int = 1,
    val sajda: SajdaFlag = SajdaFlag(false)
)

@JsonClass(generateAdapter = true)
data class EditionDto(
    val identifier: String = "",
    val language: String = "",
    val name: String = "",
    val englishName: String = ""
)

@JsonClass(generateAdapter = true)
data class QuranSearchResponse(
    val code: Int = 0,
    val status: String = "",
    val data: QuranSearchDataDto? = null
)

@JsonClass(generateAdapter = true)
data class QuranSearchDataDto(
    val count: Int = 0,
    val matches: List<SearchMatchDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SearchMatchDto(
    val number: Int = 0,
    val text: String = "",
    val edition: EditionDto? = null,
    val surah: SurahRefDto? = null,
    val numberInSurah: Int = 0
)

@JsonClass(generateAdapter = true)
data class SurahRefDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val revelationType: String = ""
)

@JsonClass(generateAdapter = true)
data class AyahEditionsResponse(
    val code: Int = 0,
    val status: String = "",
    val data: List<AyahEditionItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AyahEditionItemDto(
    val number: Int = 0,
    val audio: String? = null,
    val text: String = "",
    val edition: EditionDto? = null,
    val surah: SurahRefDto? = null,
    val numberInSurah: Int = 0,
    val juz: Int = 1,
    val page: Int = 1,
    val sajda: SajdaFlag = SajdaFlag(false)
)

@JsonClass(generateAdapter = true)
data class JuzResponse(
    val code: Int = 0,
    val status: String = "",
    val data: JuzDataDto? = null
)

@JsonClass(generateAdapter = true)
data class JuzDataDto(
    val number: Int = 0,
    val ayahs: List<AyahEditionItemDto> = emptyList(),
    val edition: EditionDto? = null
)
