package com.example.itjobs.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class Error(val reason: ErrorReason) : NetworkResult<Nothing>()
}

enum class ErrorReason {
    NoConnection,
    Server,
    BadResponse,
    Unknown
}

suspend fun <T> safeCall(block: suspend () -> T): NetworkResult<T> = try {
    NetworkResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    NetworkResult.Error(ErrorReason.NoConnection)
} catch (e: HttpException) {
    NetworkResult.Error(ErrorReason.Server)
} catch (e: SerializationException) {
    NetworkResult.Error(ErrorReason.BadResponse)
} catch (e: IllegalStateException) {
    NetworkResult.Error(ErrorReason.BadResponse)
}
