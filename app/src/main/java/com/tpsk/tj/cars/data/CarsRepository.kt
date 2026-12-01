package com.tpsk.tj.cars.data

import com.tpsk.tj.cars.model.CarListing
import com.tpsk.tj.cars.model.PartListing
import com.tpsk.tj.common.util.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

interface CarsRepository {
    fun getCars(): Flow<Resource<List<CarListing>>>
    fun getParts(): Flow<Resource<List<PartListing>>>
    fun toggleSaveCar(carId: String): Flow<Resource<Boolean>>
    fun toggleSavePart(partId: String): Flow<Resource<Boolean>>
    fun createCarListing(car: CarListing): Flow<Resource<Boolean>>
    fun createPartListing(part: PartListing): Flow<Resource<Boolean>>
}

@Singleton
class CarsRepositoryImpl @Inject constructor() : CarsRepository {

    private val carsState = MutableStateFlow(CarsDummyData.sampleCars)
    private val partsState = MutableStateFlow(CarsDummyData.sampleParts)

    override fun getCars(): Flow<Resource<List<CarListing>>> = flow {
        emit(Resource.Loading())
        delay(300) // Simulate fast responsive local data load
        emit(Resource.Success(carsState.value))
    }

    override fun getParts(): Flow<Resource<List<PartListing>>> = flow {
        emit(Resource.Loading())
        delay(300)
        emit(Resource.Success(partsState.value))
    }

    override fun toggleSaveCar(carId: String): Flow<Resource<Boolean>> = flow {
        val updated = carsState.value.map { car ->
            if (car.id == carId) car.copy(isSaved = !car.isSaved) else car
        }
        carsState.value = updated
        emit(Resource.Success(true))
    }

    override fun toggleSavePart(partId: String): Flow<Resource<Boolean>> = flow {
        val updated = partsState.value.map { part ->
            if (part.id == partId) part.copy(isSaved = !part.isSaved) else part
        }
        partsState.value = updated
        emit(Resource.Success(true))
    }

    override fun createCarListing(car: CarListing): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading())
        delay(500)
        carsState.value = listOf(car) + carsState.value
        emit(Resource.Success(true))
    }

    override fun createPartListing(part: PartListing): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading())
        delay(500)
        partsState.value = listOf(part) + partsState.value
        emit(Resource.Success(true))
    }
}
