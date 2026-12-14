package com.example.itjobs.data.repository

import com.example.itjobs.data.NetworkResult
import com.example.itjobs.data.local.FavoriteEntity
import com.example.itjobs.data.local.SearchMetaEntity
import com.example.itjobs.data.local.VacancyDao
import com.example.itjobs.data.remote.HabrCareerApi
import com.example.itjobs.data.remote.VacancyPageParser
import com.example.itjobs.data.remote.dto.VacancyListResponse
import com.example.itjobs.data.safeCall
import com.example.itjobs.data.toDomain
import com.example.itjobs.data.toEntity
import com.example.itjobs.domain.model.SearchFilter
import com.example.itjobs.domain.model.SearchPage
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.domain.model.VacancyDetails
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OfflineFirstVacancyRepository(
    private val api: HabrCareerApi,
    private val dao: VacancyDao,
    private val parser: VacancyPageParser,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis
) : VacancyRepository {

    // Экран всегда читает данные из базы, сеть только обновляет базу.
    override fun observeSearch(filter: SearchFilter): Flow<SearchPage> {
        val key = filter.cacheKey
        return combine(
            dao.observeSearchResults(key),
            dao.observeSearchMeta(key)
        ) { rows, meta ->
            SearchPage(
                vacancies = rows.map { it.toDomain() },
                totalResults = meta?.totalResults ?: 0,
                loadedPages = meta?.loadedPages ?: 0,
                totalPages = meta?.totalPages ?: 0,
                updatedAt = meta?.updatedAt ?: 0L
            )
        }
    }

    override suspend fun refresh(filter: SearchFilter, force: Boolean): NetworkResult<Unit> =
        withContext(ioDispatcher) {
            val key = filter.cacheKey
            val meta = dao.getSearchMeta(key)
            if (!force && meta != null && isFresh(meta.updatedAt)) {
                return@withContext NetworkResult.Success(Unit)
            }
            when (val result = safeCall { requestPage(filter, page = 1) }) {
                is NetworkResult.Success -> {
                    val response = result.data
                    dao.replaceSearch(
                        searchKey = key,
                        vacancies = response.list.map { it.toEntity() },
                        meta = response.toMeta(key, loadedPages = 1)
                    )
                    dao.cleanUp(olderThan = clock() - OLD_SEARCH_MS, keepKey = key)
                    NetworkResult.Success(Unit)
                }
                is NetworkResult.Error -> result
            }
        }

    override suspend fun loadNextPage(filter: SearchFilter): NetworkResult<Unit> =
        withContext(ioDispatcher) {
            val key = filter.cacheKey
            val meta = dao.getSearchMeta(key)
            if (meta == null || meta.loadedPages >= meta.totalPages) {
                return@withContext NetworkResult.Success(Unit)
            }
            val nextPage = meta.loadedPages + 1
            when (val result = safeCall { requestPage(filter, nextPage) }) {
                is NetworkResult.Success -> {
                    val response = result.data
                    dao.appendSearchPage(
                        searchKey = key,
                        vacancies = response.list.map { it.toEntity() },
                        startPosition = dao.countSearchResults(key),
                        meta = response.toMeta(key, loadedPages = nextPage)
                    )
                    NetworkResult.Success(Unit)
                }
                is NetworkResult.Error -> result
            }
        }

    override fun observeVacancy(id: Long): Flow<Vacancy?> =
        dao.observeVacancy(id).map { it?.toDomain() }

    override fun observeDetails(id: Long): Flow<VacancyDetails?> =
        dao.observeDetails(id).map { it?.toDomain() }

    override suspend fun refreshDetails(id: Long): NetworkResult<Unit> =
        withContext(ioDispatcher) {
            val result = safeCall { parser.parse(api.getVacancyPage(id)) }
            when (result) {
                is NetworkResult.Success -> {
                    dao.upsertDetails(result.data.toEntity(id, clock()))
                    NetworkResult.Success(Unit)
                }
                is NetworkResult.Error -> result
            }
        }

    override fun observeFavorites(): Flow<List<Vacancy>> =
        dao.observeFavorites().map { rows -> rows.map { it.toDomain() } }

    override suspend fun setFavorite(id: Long, favorite: Boolean) = withContext(ioDispatcher) {
        if (favorite) {
            dao.addFavorite(FavoriteEntity(vacancyId = id, addedAt = clock()))
        } else {
            dao.removeFavorite(id)
        }
    }

    private fun isFresh(updatedAt: Long): Boolean = clock() - updatedAt < CACHE_TTL_MS

    private suspend fun requestPage(filter: SearchFilter, page: Int): VacancyListResponse =
        api.getVacancies(
            query = filter.query.trim().ifEmpty { null },
            page = page,
            gradeId = filter.grade?.apiId,
            remote = if (filter.remoteOnly) true else null,
            withSalary = if (filter.withSalary) true else null,
            sort = filter.sort.apiValue
        )

    private fun VacancyListResponse.toMeta(key: String, loadedPages: Int) = SearchMetaEntity(
        searchKey = key,
        totalResults = meta.totalResults,
        loadedPages = loadedPages,
        totalPages = meta.totalPages,
        updatedAt = clock()
    )

    companion object {
        const val CACHE_TTL_MS = 15 * 60 * 1000L
        const val OLD_SEARCH_MS = 24 * 60 * 60 * 1000L
    }
}
