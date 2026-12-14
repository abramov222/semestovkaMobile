package com.example.itjobs.data

import com.example.itjobs.data.local.VacancyDetailsEntity
import com.example.itjobs.data.local.VacancyEntity
import com.example.itjobs.data.local.VacancyWithFavorite
import com.example.itjobs.data.remote.ParsedVacancyPage
import com.example.itjobs.data.remote.dto.VacancyDto
import com.example.itjobs.domain.model.Vacancy
import com.example.itjobs.domain.model.VacancyDetails

private const val LIST_SEPARATOR = "\n"

fun VacancyDto.toEntity(): VacancyEntity = VacancyEntity(
    id = id,
    title = title,
    companyName = company?.title.orEmpty(),
    companyLogoUrl = company?.logo?.src,
    companyRating = company?.rating?.value,
    grade = qualification,
    isRemote = remoteWork,
    salary = salary?.formatted?.takeIf { it.isNotBlank() },
    predictedSalary = predictedSalary?.formatted?.takeIf { it.isNotBlank() },
    locations = locations.map { it.title }.filter { it.isNotBlank() }.joinToString(LIST_SEPARATOR),
    skills = skills.map { it.title }.filter { it.isNotBlank() }.joinToString(LIST_SEPARATOR),
    division = divisions.firstOrNull()?.title,
    publishedTitle = publishedDate?.title
)

fun VacancyWithFavorite.toDomain(): Vacancy = Vacancy(
    id = vacancy.id,
    title = vacancy.title,
    companyName = vacancy.companyName,
    companyLogoUrl = vacancy.companyLogoUrl,
    companyRating = vacancy.companyRating,
    grade = vacancy.grade,
    isRemote = vacancy.isRemote,
    salary = vacancy.salary,
    predictedSalary = vacancy.predictedSalary,
    locations = vacancy.locations.splitList(),
    skills = vacancy.skills.splitList(),
    division = vacancy.division,
    publishedTitle = vacancy.publishedTitle,
    isFavorite = isFavorite
)

fun ParsedVacancyPage.toEntity(vacancyId: Long, fetchedAt: Long) = VacancyDetailsEntity(
    vacancyId = vacancyId,
    descriptionHtml = descriptionHtml,
    employmentType = employmentType,
    validThrough = validThrough,
    companySite = companySite,
    fetchedAt = fetchedAt
)

fun VacancyDetailsEntity.toDomain() = VacancyDetails(
    vacancyId = vacancyId,
    descriptionHtml = descriptionHtml,
    employmentType = employmentType,
    validThrough = validThrough,
    companySite = companySite,
    fetchedAt = fetchedAt
)

private fun String.splitList(): List<String> =
    if (isBlank()) emptyList() else split(LIST_SEPARATOR)
