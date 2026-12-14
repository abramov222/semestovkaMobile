package com.example.itjobs.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vacancies")
data class VacancyEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val companyName: String,
    val companyLogoUrl: String?,
    val companyRating: String?,
    val grade: String?,
    val isRemote: Boolean,
    val salary: String?,
    val predictedSalary: String?,
    val locations: String,
    val skills: String,
    val division: String?,
    val publishedTitle: String?
)

@Entity(
    tableName = "search_results",
    primaryKeys = ["searchKey", "vacancyId"],
    indices = [Index("vacancyId")]
)
data class SearchResultEntity(
    val searchKey: String,
    val vacancyId: Long,
    val position: Int
)

@Entity(tableName = "search_meta")
data class SearchMetaEntity(
    @PrimaryKey val searchKey: String,
    val totalResults: Int,
    val loadedPages: Int,
    val totalPages: Int,
    val updatedAt: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val vacancyId: Long,
    val addedAt: Long
)

@Entity(tableName = "vacancy_details")
data class VacancyDetailsEntity(
    @PrimaryKey val vacancyId: Long,
    val descriptionHtml: String,
    val employmentType: String?,
    val validThrough: String?,
    val companySite: String?,
    val fetchedAt: Long
)

data class VacancyWithFavorite(
    @Embedded val vacancy: VacancyEntity,
    val isFavorite: Boolean
)
