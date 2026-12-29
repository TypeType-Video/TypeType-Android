package dev.typetype.android.feature.setup.addserver

import dev.typetype.android.domain.setup.ServerAddress

/**
 * Whether what is typed is worth asking the network about: a whole address, not the beginning of one. Asking on every
 * letter would send requests to hosts the person never meant.
 */
internal fun addressLooksComplete(typed: String): Boolean {
    val host = ServerAddress.host(typed) ?: return false
    if (host == "localhost" || ServerAddress.isAddressLiteral(host)) return true
    val ending = host.substringAfterLast('.', missingDelimiterValue = "")
    return ending.length >= 2 && ending.any(Char::isLetter) && !host.startsWith('.')
}
