package com.solarscope.core.domain.paging

import androidx.paging.PagingSource
import com.solarscope.core.domain.model.SolarLocation

interface CitySearchPagingSourceFactory {
    fun create(query: String): PagingSource<Int, SolarLocation>
}