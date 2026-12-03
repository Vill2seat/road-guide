package com.roadguide.app.core.util

import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState

class NoNetworkException(message: String = "No network available") : Exception(message)

class NoLocationException(message: String = "No location available") : Exception(message)

class NoDataException(message: String = "No data available") : Exception(message)

class StaleDataException(message: String = "Data is stale") : Exception(message)

object ErrorHandler {
    fun handleErrorResourceId(e: Exception): Int {
        return when (e) {
            is NoNetworkException -> R.string.error_no_network
            is NoLocationException -> R.string.error_no_location
            is NoDataException -> R.string.error_no_data
            is StaleDataException -> R.string.error_stale_data
            else -> R.string.error_unknown
        }
    }

    fun handleErrorMessage(e: Exception): String {
        return when (e) {
            is NoNetworkException -> "No network available"
            is NoLocationException -> "No location available"
            is NoDataException -> "No data available"
            is StaleDataException -> "Data is stale"
            else -> "Unknown error"
        }
    }

    fun handleErrorAsState(e: Exception): ScreenState.Error {
        return ScreenState.Error(handleErrorMessage(e))
    }
}
