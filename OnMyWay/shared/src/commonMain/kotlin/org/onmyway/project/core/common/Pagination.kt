package org.onmyway.project.core.common

data class PagedList<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val hasMore: Boolean
)
