package com.roadguide.app.data.repository

import com.roadguide.app.data.local.dao.StayDao
import com.roadguide.app.data.local.entity.Stay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn

interface StayRepository {
    suspend fun insert(stay: Stay): Long

    suspend fun update(stay: Stay)

    fun observeByRoute(routeId: Long): Flow<List<Stay>>

    fun observeInTimeRange(startTime: Long, endTime: Long): Flow<List<Stay>>

    fun observeAll(): Flow<List<Stay>>
}

class StayRepositoryImpl(private val dao: StayDao) : StayRepository {

    override suspend fun insert(stay: Stay): Long = dao.insert(stay)

    override suspend fun update(stay: Stay) = dao.update(stay)

    override fun observeByRoute(routeId: Long): Flow<List<Stay>> =
        dao.observeByRoute(routeId).flowOn(Dispatchers.IO)

    override fun observeInTimeRange(startTime: Long, endTime: Long): Flow<List<Stay>> =
        dao.observeInTimeRange(startTime, endTime).flowOn(Dispatchers.IO)

    override fun observeAll(): Flow<List<Stay>> = dao.observeAll().flowOn(Dispatchers.IO)
}
