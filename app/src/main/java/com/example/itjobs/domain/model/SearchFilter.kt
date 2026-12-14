package com.example.itjobs.domain.model

enum class Grade(val apiId: Int, val title: String) {
    Intern(1, "Стажер"),
    Junior(3, "Junior"),
    Middle(4, "Middle"),
    Senior(5, "Senior"),
    Lead(6, "Lead")
}

enum class SortOrder(val apiValue: String?, val title: String) {
    Relevance(null, "По соответствию"),
    Date("date", "Сначала новые"),
    SalaryDesc("salary_desc", "Зарплата по убыванию"),
    SalaryAsc("salary_asc", "Зарплата по возрастанию")
}

data class SearchFilter(
    val query: String = "",
    val grade: Grade? = null,
    val remoteOnly: Boolean = false,
    val withSalary: Boolean = false,
    val sort: SortOrder = SortOrder.Relevance
) {
    // По этому ключу выдача хранится в кэше: одинаковые фильтры дают одинаковый ключ.
    val cacheKey: String
        get() = listOf(
            query.trim().lowercase(),
            grade?.apiId ?: 0,
            remoteOnly,
            withSalary,
            sort.name
        ).joinToString("|")
}
