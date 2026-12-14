package com.example.itjobs.domain.model

data class Vacancy(
    val id: Long,
    val title: String,
    val companyName: String,
    val companyLogoUrl: String?,
    val companyRating: String?,
    val grade: String?,
    val isRemote: Boolean,
    val salary: String?,
    val predictedSalary: String?,
    val locations: List<String>,
    val skills: List<String>,
    val division: String?,
    val publishedTitle: String?,
    val isFavorite: Boolean = false
) {
    val url: String get() = "https://career.habr.com/vacancies/$id"
}

data class VacancyDetails(
    val vacancyId: Long,
    val descriptionHtml: String,
    val employmentType: String?,
    val validThrough: String?,
    val companySite: String?,
    val fetchedAt: Long
)

data class SearchPage(
    val vacancies: List<Vacancy>,
    val totalResults: Int,
    val loadedPages: Int,
    val totalPages: Int,
    val updatedAt: Long
) {
    val canLoadMore: Boolean get() = loadedPages in 1 until totalPages
}
