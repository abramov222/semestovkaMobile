package com.example.itjobs.data.repository

import com.example.itjobs.data.NetworkResult
import com.example.itjobs.domain.model.SearchFilter
import com.example.itjobs.domain.model.SearchPage
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.domain.model.VacancyDetails
import kotlinx.coroutines.flow.Flow

interface VacancyRepository {

    fun observeSearch(filter: SearchFilter): Flow<SearchPage>

    suspend fun refresh(filter: SearchFilter, force: Boolean): NetworkResult<Unit>

    suspend fun loadNextPage(filter: SearchFilter): NetworkResult<Unit>

    fun observeVacancy(id: Long): Flow<Vacancy?>

    fun observeDetails(id: Long): Flow<VacancyDetails?>

    suspend fun refreshDetails(id: Long): NetworkResult<Unit>

    fun observeFavorites(): Flow<List<Vacancy>>

    suspend fun setFavorite(id: Long, favorite: Boolean)
}
