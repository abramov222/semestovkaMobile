package com.example.itjobs.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VacancyDao {

    @Query(
        """
        SELECT v.*, (f.vacancyId IS NOT NULL) AS isFavorite
        FROM search_results r
        JOIN vacancies v ON v.id = r.vacancyId
        LEFT JOIN favorites f ON f.vacancyId = v.id
        WHERE r.searchKey = :searchKey
        ORDER BY r.position
        """
    )
    fun observeSearchResults(searchKey: String): Flow<List<VacancyWithFavorite>>

    @Query("SELECT * FROM search_meta WHERE searchKey = :searchKey")
    fun observeSearchMeta(searchKey: String): Flow<SearchMetaEntity?>

    @Query("SELECT * FROM search_meta WHERE searchKey = :searchKey")
    suspend fun getSearchMeta(searchKey: String): SearchMetaEntity?

    @Query("SELECT COUNT(*) FROM search_results WHERE searchKey = :searchKey")
    suspend fun countSearchResults(searchKey: String): Int

    @Upsert
    suspend fun upsertVacancies(vacancies: List<VacancyEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSearchResults(results: List<SearchResultEntity>)

    @Upsert
    suspend fun upsertSearchMeta(meta: SearchMetaEntity)

    @Query("DELETE FROM search_results WHERE searchKey = :searchKey")
    suspend fun clearSearchResults(searchKey: String)

    @Transaction
    suspend fun replaceSearch(
        searchKey: String,
        vacancies: List<VacancyEntity>,
        meta: SearchMetaEntity
    ) {
        clearSearchResults(searchKey)
        appendSearchPage(searchKey, vacancies, startPosition = 0, meta = meta)
    }

    @Transaction
    suspend fun appendSearchPage(
        searchKey: String,
        vacancies: List<VacancyEntity>,
        startPosition: Int,
        meta: SearchMetaEntity
    ) {
        upsertVacancies(vacancies)
        insertSearchResults(
            vacancies.mapIndexed { index, vacancy ->
                SearchResultEntity(searchKey, vacancy.id, startPosition + index)
            }
        )
        upsertSearchMeta(meta)
    }

    @Query(
        """
        SELECT v.*, (f.vacancyId IS NOT NULL) AS isFavorite
        FROM vacancies v
        LEFT JOIN favorites f ON f.vacancyId = v.id
        WHERE v.id = :id
        """
    )
    fun observeVacancy(id: Long): Flow<VacancyWithFavorite?>

    @Query(
        """
        SELECT v.*, 1 AS isFavorite
        FROM favorites f
        JOIN vacancies v ON v.id = f.vacancyId
        ORDER BY f.addedAt DESC
        """
    )
    fun observeFavorites(): Flow<List<VacancyWithFavorite>>

    @Upsert
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE vacancyId = :id")
    suspend fun removeFavorite(id: Long)

    @Query("SELECT * FROM vacancy_details WHERE vacancyId = :id")
    fun observeDetails(id: Long): Flow<VacancyDetailsEntity?>

    @Upsert
    suspend fun upsertDetails(details: VacancyDetailsEntity)

    // Старые выдачи удаляем, но вакансии из избранного не трогаем.
    @Query("DELETE FROM search_meta WHERE updatedAt < :olderThan AND searchKey != :keepKey")
    suspend fun deleteOldSearchMeta(olderThan: Long, keepKey: String)

    @Query("DELETE FROM search_results WHERE searchKey NOT IN (SELECT searchKey FROM search_meta)")
    suspend fun deleteOrphanSearchResults()

    @Query(
        """
        DELETE FROM vacancies
        WHERE id NOT IN (SELECT vacancyId FROM search_results)
        AND id NOT IN (SELECT vacancyId FROM favorites)
        """
    )
    suspend fun deleteUnusedVacancies()

    @Query("DELETE FROM vacancy_details WHERE vacancyId NOT IN (SELECT id FROM vacancies)")
    suspend fun deleteUnusedDetails()

    @Transaction
    suspend fun cleanUp(olderThan: Long, keepKey: String) {
        deleteOldSearchMeta(olderThan, keepKey)
        deleteOrphanSearchResults()
        deleteUnusedVacancies()
        deleteUnusedDetails()
    }
}
