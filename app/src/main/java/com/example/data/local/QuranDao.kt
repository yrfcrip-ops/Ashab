package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    suspend fun getSurahsOnce(): List<SurahEntity>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurahByNumber(surahNumber: Int): SurahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    fun observeAyahsForSurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    suspend fun getAyahsForSurahOnce(surahNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE globalNumber = :globalNumber LIMIT 1")
    suspend fun getAyahByGlobalNumber(globalNumber: Int): AyahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("SELECT * FROM ayahs WHERE juz = :juzNumber ORDER BY globalNumber ASC")
    suspend fun getAyahsForJuzOnce(juzNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM cached_paras WHERE paraNumber = :paraNumber LIMIT 1")
    suspend fun getCachedPara(paraNumber: Int): CachedParaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedPara(cachedPara: CachedParaEntity)

    @Query(
        """
        SELECT * FROM ayahs
        WHERE englishText LIKE '%' || :query || '%'
           OR hindiText LIKE '%' || :query || '%'
           OR arabicText LIKE '%' || :query || '%'
           OR arabicCleanText LIKE '%' || :cleanArabicQuery || '%'
        ORDER BY globalNumber ASC
        LIMIT 60
        """
    )
    suspend fun searchCachedAyahs(query: String, cleanArabicQuery: String): List<AyahEntity>
}
