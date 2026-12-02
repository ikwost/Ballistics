package com.eli.ballisticspec.core.network

import com.eli.ballisticspec.core.model.DataError
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

internal actual fun classifyPlatformTransportError(throwable: Throwable): DataError.Network? = when (throwable) {
    is SocketTimeoutException -> DataError.Network.TIMEOUT
    is UnknownHostException,
    is ConnectException,
    is NoRouteToHostException -> DataError.Network.NO_INTERNET
    else -> null
}
