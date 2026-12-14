package com.example.itjobs.data.remote

import com.example.itjobs.data.remote.dto.VacancyListResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface HabrCareerApi {

    @GET("api/frontend/vacancies")
    suspend fun getVacancies(
        @Query("q") query: String?,
        @Query("page") page: Int,
        @Query("qid") gradeId: Int?,
        @Query("remote") remote: Boolean?,
        @Query("with_salary") withSalary: Boolean?,
        @Query("sort") sort: String?
    ): VacancyListResponse

    // Отдельного JSON для одной вакансии у сайта нет, поэтому берем HTML страницы.
    @GET("vacancies/{id}")
    suspend fun getVacancyPage(@Path("id") id: Long): String

    companion object {
        const val BASE_URL = "https://career.habr.com/"
    }
}
