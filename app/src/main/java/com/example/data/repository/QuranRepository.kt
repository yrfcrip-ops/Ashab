package com.example.data.repository

import com.example.data.local.ArabicTextNormalizer
import com.example.data.local.AyahEntity
import com.example.data.local.CachedParaEntity
import com.example.data.local.QuranDao
import com.example.data.local.SurahEntity
import com.example.data.remote.AlQuranApiService
import com.example.model.AyahItem
import com.example.model.ParaAyahItem
import com.example.model.ParaInfo
import com.example.model.QuranParas
import com.example.model.QuranReciters
import com.example.model.SearchLanguage
import com.example.model.SearchResultItem
import com.example.model.SurahInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class SearchResponseBundle(
    val matchingSurahs: List<SurahInfo>,
    val matchingParas: List<ParaInfo>,
    val verseResults: List<SearchResultItem>,
    val detectedLanguage: SearchLanguage
)

class QuranRepository(
    private val api: AlQuranApiService,
    private val dao: QuranDao
) {
    fun observeSurahs(): Flow<List<SurahInfo>> =
        dao.observeSurahs().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSurahsLoaded(): Result<List<SurahInfo>> = withContext(Dispatchers.IO) {
        try {
            val cached = dao.getSurahsOnce()
            if (cached.size >= 114) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }
            val response = api.getAllSurahs()
            if (response.code == 200 && response.data.isNotEmpty()) {
                val entities = response.data.map { dto ->
                    SurahEntity(
                        number = dto.number,
                        arabicName = dto.name,
                        englishName = dto.englishName,
                        englishTranslation = dto.englishNameTranslation,
                        ayahCount = dto.numberOfAyahs,
                        revelationType = dto.revelationType
                    )
                }
                dao.insertSurahs(entities)
                Result.success(entities.map { it.toDomain() })
            } else if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDomain() })
            } else {
                Result.failure(IllegalStateException("Failed to load Surah list"))
            }
        } catch (e: Exception) {
            val cached = dao.getSurahsOnce()
            if (cached.isNotEmpty()) {
                Result.success(cached.map { it.toDomain() })
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun getSurahInfo(surahNumber: Int): SurahInfo? = withContext(Dispatchers.IO) {
        dao.getSurahByNumber(surahNumber)?.toDomain()
            ?: run {
                ensureSurahsLoaded()
                dao.getSurahByNumber(surahNumber)?.toDomain()
            }
    }

    suspend fun getSurahVerses(surahNumber: Int, reciterId: String): Result<List<AyahItem>> =
        withContext(Dispatchers.IO) {
            try {
                val surahMeta = dao.getSurahByNumber(surahNumber)
                val cached = dao.getAyahsForSurahOnce(surahNumber)
                if (cached.isNotEmpty() && (surahMeta == null || cached.size >= surahMeta.ayahCount)) {
                    return@withContext Result.success(cached.map { it.toDomain(reciterId) })
                }

                val response = api.getSurahWithEditions(surahNumber, reciterId)
                val editions = response.data
                if (editions.size < 4) {
                    return@withContext if (cached.isNotEmpty()) {
                        Result.success(cached.map { it.toDomain(reciterId) })
                    } else {
                        Result.failure(IllegalStateException("Incomplete Surah data returned"))
                    }
                }

                val arabicEdition = editions.firstOrNull { it.edition?.identifier == "quran-uthmani" } ?: editions[0]
                val hindiEdition = editions.firstOrNull { it.edition?.identifier == "hi.hindi" } ?: editions[2]
                val englishEdition = editions.firstOrNull { it.edition?.identifier == "en.sahih" } ?: editions[3]

                val hindiByNum = hindiEdition.ayahs.associateBy { it.numberInSurah }
                val englishByNum = englishEdition.ayahs.associateBy { it.numberInSurah }

                val entities = arabicEdition.ayahs.map { ar ->
                    val hiText = hindiByNum[ar.numberInSurah]?.text.orEmpty()
                    val enText = englishByNum[ar.numberInSurah]?.text.orEmpty()
                    AyahEntity(
                        globalNumber = ar.number,
                        surahNumber = surahNumber,
                        numberInSurah = ar.numberInSurah,
                        arabicText = ar.text,
                        arabicCleanText = ArabicTextNormalizer.stripDiacritics(ar.text),
                        hindiText = hiText,
                        englishText = enText,
                        juz = ar.juz,
                        page = ar.page,
                        sajda = ar.sajda.isSajda
                    )
                }

                dao.insertAyahs(entities)
                Result.success(entities.map { it.toDomain(reciterId) })
            } catch (e: Exception) {
                val cached = dao.getAyahsForSurahOnce(surahNumber)
                val surahMeta = dao.getSurahByNumber(surahNumber)
                if (cached.isNotEmpty() && (surahMeta == null || cached.size >= surahMeta.ayahCount)) {
                    Result.success(cached.map { it.toDomain(reciterId) })
                } else {
                    Result.failure(e)
                }
            }
        }

    suspend fun getParaVerses(paraNumber: Int, reciterId: String): Result<List<ParaAyahItem>> =
        withContext(Dispatchers.IO) {
            try {
                val allSurahs = ensureSurahsLoaded().getOrDefault(emptyList())
                val surahMap = allSurahs.associateBy { it.number }

                val cachedPara = dao.getCachedPara(paraNumber)
                val cachedAyahs = dao.getAyahsForJuzOnce(paraNumber)
                if (cachedPara != null && cachedAyahs.size >= cachedPara.ayahCount && cachedAyahs.isNotEmpty()) {
                    return@withContext Result.success(
                        cachedAyahs.map { entity ->
                            val sMeta = surahMap[entity.surahNumber]
                            ParaAyahItem(
                                ayah = entity.toDomain(reciterId),
                                surahEnglishName = sMeta?.englishName ?: "Surah ${entity.surahNumber}",
                                surahArabicName = sMeta?.arabicName.orEmpty()
                            )
                        }
                    )
                }

                val (arResp, hiResp, enResp) = coroutineScope {
                    val arDeferred = async { api.getJuzByEdition(paraNumber, "quran-uthmani") }
                    val hiDeferred = async { api.getJuzByEdition(paraNumber, "hi.hindi") }
                    val enDeferred = async { api.getJuzByEdition(paraNumber, "en.sahih") }
                    Triple(arDeferred.await(), hiDeferred.await(), enDeferred.await())
                }

                val arAyahs = arResp.data?.ayahs.orEmpty()
                if (arAyahs.isEmpty()) {
                    return@withContext if (cachedAyahs.isNotEmpty()) {
                        Result.success(
                            cachedAyahs.map { entity ->
                                val sMeta = surahMap[entity.surahNumber]
                                ParaAyahItem(
                                    ayah = entity.toDomain(reciterId),
                                    surahEnglishName = sMeta?.englishName ?: "Surah ${entity.surahNumber}",
                                    surahArabicName = sMeta?.arabicName.orEmpty()
                                )
                            }
                        )
                    } else {
                        Result.failure(IllegalStateException("Incomplete Para data returned"))
                    }
                }

                val hiByGlobal = hiResp.data?.ayahs.orEmpty().associateBy { it.number }
                val enByGlobal = enResp.data?.ayahs.orEmpty().associateBy { it.number }

                val entities = arAyahs.map { ar ->
                    val sNum = ar.surah?.number ?: 1
                    AyahEntity(
                        globalNumber = ar.number,
                        surahNumber = sNum,
                        numberInSurah = ar.numberInSurah,
                        arabicText = ar.text,
                        arabicCleanText = ArabicTextNormalizer.stripDiacritics(ar.text),
                        hindiText = hiByGlobal[ar.number]?.text.orEmpty(),
                        englishText = enByGlobal[ar.number]?.text.orEmpty(),
                        juz = paraNumber,
                        page = ar.page,
                        sajda = ar.sajda.isSajda
                    )
                }

                dao.insertAyahs(entities)
                dao.insertCachedPara(CachedParaEntity(paraNumber = paraNumber, ayahCount = entities.size))

                val result = entities.mapIndexed { idx, entity ->
                    val arDto = arAyahs[idx]
                    val sMeta = surahMap[entity.surahNumber]
                    ParaAyahItem(
                        ayah = entity.toDomain(reciterId),
                        surahEnglishName = sMeta?.englishName ?: arDto.surah?.englishName ?: "Surah ${entity.surahNumber}",
                        surahArabicName = sMeta?.arabicName ?: arDto.surah?.name.orEmpty()
                    )
                }
                Result.success(result)
            } catch (e: Exception) {
                val cachedPara = dao.getCachedPara(paraNumber)
                val cachedAyahs = dao.getAyahsForJuzOnce(paraNumber)
                if (cachedPara != null && cachedAyahs.isNotEmpty()) {
                    val surahMap = dao.getSurahsOnce().associateBy { it.number }
                    Result.success(
                        cachedAyahs.map { entity ->
                            val sMeta = surahMap[entity.surahNumber]
                            ParaAyahItem(
                                ayah = entity.toDomain(reciterId),
                                surahEnglishName = sMeta?.englishName ?: "Surah ${entity.surahNumber}",
                                surahArabicName = sMeta?.arabicName.orEmpty()
                            )
                        }
                    )
                } else {
                    Result.failure(e)
                }
            }
        }

    suspend fun searchQuran(
        rawQuery: String,
        requestedLanguage: SearchLanguage,
        reciterId: String
    ): Result<SearchResponseBundle> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return@withContext Result.success(
                SearchResponseBundle(emptyList(), emptyList(), emptyList(), requestedLanguage)
            )
        }

        val allSurahs = ensureSurahsLoaded().getOrDefault(emptyList())
        val surahMap = allSurahs.associateBy { it.number }

        val effectiveLanguage = if (requestedLanguage == SearchLanguage.AUTO) {
            detectLanguage(query)
        } else {
            requestedLanguage
        }

        // 1. Match Surahs & Paras by number, Arabic name, English name, or meaning
        val cleanQueryArabic = ArabicTextNormalizer.stripDiacritics(query)
        val matchingSurahs = allSurahs.filter { surah ->
            surah.number.toString() == query ||
                surah.englishName.contains(query, ignoreCase = true) ||
                surah.englishTranslation.contains(query, ignoreCase = true) ||
                surah.arabicName.contains(query) ||
                ArabicTextNormalizer.stripDiacritics(surah.arabicName).contains(cleanQueryArabic)
        }

        val paraNumMatch = Regex("^(?:para|juz|पारा)\\s*(\\d{1,2})$", RegexOption.IGNORE_CASE).matchEntire(query)
        val matchingParas = QuranParas.all.filter { para ->
            (paraNumMatch != null && paraNumMatch.groupValues[1].toIntOrNull() == para.number) ||
                para.number.toString() == query ||
                para.englishName.contains(query, ignoreCase = true) ||
                para.hindiName.contains(query, ignoreCase = true) ||
                para.arabicName.contains(query) ||
                ArabicTextNormalizer.stripDiacritics(para.arabicName).contains(cleanQueryArabic)
        }

        // 2. Check direct Surah:Ayah reference like "2:255"
        val refMatch = Regex("^(\\d{1,3})[:/\\s](\\d{1,3})$").matchEntire(query)
        if (refMatch != null) {
            val sNum = refMatch.groupValues[1].toIntOrNull() ?: 0
            val aNum = refMatch.groupValues[2].toIntOrNull() ?: 0
            if (sNum in 1..114 && aNum >= 1) {
                val refItem = fetchSingleAyahReference(sNum, aNum, reciterId, surahMap)
                if (refItem != null) {
                    return@withContext Result.success(
                        SearchResponseBundle(
                            matchingSurahs = listOfNotNull(surahMap[sNum]),
                            matchingParas = matchingParas,
                            verseResults = listOf(refItem),
                            detectedLanguage = effectiveLanguage
                        )
                    )
                }
            }
        }

        // 3. Query AlQuran Cloud /search endpoint for global results across all 6,236 verses
        val onlineResults = mutableListOf<SearchResultItem>()
        var networkFailed = false
        try {
            val searchKeyword = if (effectiveLanguage == SearchLanguage.ARABIC) {
                cleanQueryArabic
            } else {
                query
            }
            val response = api.searchQuran(searchKeyword, effectiveLanguage.editionId)
            if (response.isSuccessful) {
                val matches = response.body()?.data?.matches.orEmpty().take(20)
                val semaphore = Semaphore(4)
                val enriched = coroutineScope {
                    matches.map { match ->
                        async {
                            semaphore.withPermit {
                                val cachedAyah = dao.getAyahByGlobalNumber(match.number)
                                val surahNum = match.surah?.number ?: cachedAyah?.surahNumber ?: 0
                                val sMeta = surahMap[surahNum]
                                if (cachedAyah != null && cachedAyah.hindiText.isNotBlank() && cachedAyah.englishText.isNotBlank()) {
                                    SearchResultItem(
                                        globalNumber = cachedAyah.globalNumber,
                                        surahNumber = cachedAyah.surahNumber,
                                        surahEnglishName = sMeta?.englishName ?: match.surah?.englishName.orEmpty(),
                                        surahArabicName = sMeta?.arabicName ?: match.surah?.name.orEmpty(),
                                        numberInSurah = cachedAyah.numberInSurah,
                                        arabicText = cachedAyah.arabicText,
                                        hindiText = cachedAyah.hindiText,
                                        englishText = cachedAyah.englishText,
                                        matchedSnippet = match.text,
                                        matchedLanguage = effectiveLanguage,
                                        audioUrl = QuranReciters.buildAudioUrl(reciterId, cachedAyah.globalNumber),
                                        isEnriched = true
                                    )
                                } else {
                                    enrichSearchHit(
                                        globalNumber = match.number,
                                        surahNumber = surahNum,
                                        numberInSurah = match.numberInSurah,
                                        surahEnglish = sMeta?.englishName ?: match.surah?.englishName.orEmpty(),
                                        surahArabic = sMeta?.arabicName ?: match.surah?.name.orEmpty(),
                                        matchedText = match.text,
                                        language = effectiveLanguage,
                                        reciterId = reciterId
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
                onlineResults.addAll(enriched)
            } else if (response.code() != 404) {
                networkFailed = true
            }
        } catch (_: Exception) {
            networkFailed = true
        }

        // 4. Also search locally cached Ayahs in Room & merge unique results
        val localHits = dao.searchCachedAyahs(query, cleanQueryArabic).map { entity ->
            val sMeta = surahMap[entity.surahNumber]
            SearchResultItem(
                globalNumber = entity.globalNumber,
                surahNumber = entity.surahNumber,
                surahEnglishName = sMeta?.englishName ?: "Surah ${entity.surahNumber}",
                surahArabicName = sMeta?.arabicName.orEmpty(),
                numberInSurah = entity.numberInSurah,
                arabicText = entity.arabicText,
                hindiText = entity.hindiText,
                englishText = entity.englishText,
                matchedSnippet = when (effectiveLanguage) {
                    SearchLanguage.ARABIC -> entity.arabicText
                    SearchLanguage.HINDI -> entity.hindiText
                    else -> entity.englishText
                },
                matchedLanguage = effectiveLanguage,
                audioUrl = QuranReciters.buildAudioUrl(reciterId, entity.globalNumber),
                isEnriched = true
            )
        }

        val combinedByGlobal = LinkedHashMap<Int, SearchResultItem>()
        onlineResults.forEach { combinedByGlobal[it.globalNumber] = it }
        localHits.forEach { combinedByGlobal.putIfAbsent(it.globalNumber, it) }

        if (combinedByGlobal.isEmpty() && matchingSurahs.isEmpty() && matchingParas.isEmpty() && networkFailed) {
            return@withContext Result.failure(
                IllegalStateException("Network unavailable. Connect to search all 114 Surahs or read cached Surahs.")
            )
        }

        Result.success(
            SearchResponseBundle(
                matchingSurahs = matchingSurahs,
                matchingParas = matchingParas,
                verseResults = combinedByGlobal.values.toList(),
                detectedLanguage = effectiveLanguage
            )
        )
    }

    private suspend fun fetchSingleAyahReference(
        surahNumber: Int,
        ayahInSurah: Int,
        reciterId: String,
        surahMap: Map<Int, SurahInfo>
    ): SearchResultItem? {
        return try {
            val response = api.getAyahWithEditions("$surahNumber:$ayahInSurah", reciterId)
            val items = response.data
            if (items.isEmpty()) return null
            val ar = items.firstOrNull { it.edition?.identifier == "quran-uthmani" } ?: items[0]
            val hi = items.firstOrNull { it.edition?.identifier == "hi.hindi" }
            val en = items.firstOrNull { it.edition?.identifier == "en.sahih" }
            val sMeta = surahMap[surahNumber]
            SearchResultItem(
                globalNumber = ar.number,
                surahNumber = surahNumber,
                surahEnglishName = sMeta?.englishName ?: ar.surah?.englishName ?: "Surah $surahNumber",
                surahArabicName = sMeta?.arabicName ?: ar.surah?.name.orEmpty(),
                numberInSurah = ayahInSurah,
                arabicText = ar.text,
                hindiText = hi?.text.orEmpty(),
                englishText = en?.text.orEmpty(),
                matchedSnippet = en?.text ?: ar.text,
                matchedLanguage = SearchLanguage.ENGLISH,
                audioUrl = QuranReciters.buildAudioUrl(reciterId, ar.number),
                isEnriched = true
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun enrichSearchHit(
        globalNumber: Int,
        surahNumber: Int,
        numberInSurah: Int,
        surahEnglish: String,
        surahArabic: String,
        matchedText: String,
        language: SearchLanguage,
        reciterId: String
    ): SearchResultItem {
        return try {
            val response = api.getAyahWithEditions(globalNumber.toString(), reciterId)
            val items = response.data
            val ar = items.firstOrNull { it.edition?.identifier == "quran-uthmani" }
            val hi = items.firstOrNull { it.edition?.identifier == "hi.hindi" }
            val en = items.firstOrNull { it.edition?.identifier == "en.sahih" }

            SearchResultItem(
                globalNumber = globalNumber,
                surahNumber = surahNumber,
                surahEnglishName = surahEnglish,
                surahArabicName = surahArabic,
                numberInSurah = numberInSurah,
                arabicText = ar?.text.orEmpty(),
                hindiText = hi?.text.orEmpty(),
                englishText = en?.text.orEmpty(),
                matchedSnippet = matchedText,
                matchedLanguage = language,
                audioUrl = QuranReciters.buildAudioUrl(reciterId, globalNumber),
                isEnriched = ar != null
            )
        } catch (_: Exception) {
            SearchResultItem(
                globalNumber = globalNumber,
                surahNumber = surahNumber,
                surahEnglishName = surahEnglish,
                surahArabicName = surahArabic,
                numberInSurah = numberInSurah,
                arabicText = if (language == SearchLanguage.ARABIC) matchedText else "",
                hindiText = if (language == SearchLanguage.HINDI) matchedText else "",
                englishText = if (language == SearchLanguage.ENGLISH) matchedText else "",
                matchedSnippet = matchedText,
                matchedLanguage = language,
                audioUrl = QuranReciters.buildAudioUrl(reciterId, globalNumber),
                isEnriched = false
            )
        }
    }

    fun detectLanguage(query: String): SearchLanguage {
        for (ch in query) {
            if (ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F') {
                return SearchLanguage.ARABIC
            }
            if (ch in '\u0900'..'\u097F') {
                return SearchLanguage.HINDI
            }
        }
        return SearchLanguage.ENGLISH
    }
}
