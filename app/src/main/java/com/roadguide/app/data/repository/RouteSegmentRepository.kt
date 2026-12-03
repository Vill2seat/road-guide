package com.roadguide.app.data.repository

import com.roadguide.app.data.local.dao.RouteSegmentDao
import com.roadguide.app.data.local.entity.RouteSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn

interface RouteSegmentRepository {
    suspend fun insert(segment: RouteSegment): Long

    suspend fun update(segment: RouteSegment)

    fun getById(id: Long): Flow<RouteSegment?>

    fun observeByRoute(routeId: Long): Flow<List<RouteSegment>>

    fun observeInTimeRange(startTime: Long, endTime: Long): Flow<List<RouteSegment>>

    fun observeAll(): Flow<List<RouteSegment>>
}

class RouteSegmentRepositoryImpl(private val dao: RouteSegmentDao) : RouteSegmentRepository {

    override suspend fun insert(segment: RouteSegment): Long = dao.insert(segment)

    override suspend fun update(segment: RouteSegment) = dao.update(segment)

    override fun getById(id: Long): Flow<RouteSegment?> = dao.getById(id).flowOn(Dispatchers.IO)

    override fun observeByRoute(routeId: Long): Flow<List<RouteSegment>> =
        dao.observeByRoute(routeId).flowOn(Dispatchers.IO)

    override fun observeInTimeRange(startTime: Long, endTime: Long): Flow<List<RouteSegment>> =
        dao.observeInTimeRange(startTime, endTime).flowOn(Dispatchers.IO)

    override fun observeAll(): Flow<List<RouteSegment>> = dao.observeAll().flowOn(Dispatchers.IO)
}
