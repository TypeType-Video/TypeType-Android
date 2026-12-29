package dev.typetype.android.data.auth

/**
 * Whether an answer to the session check means the session is over. The server only ever says so with a 401: a 403 comes
 * from what stands in front of it, such as a firewall that dislikes a VPN address.
 */
internal fun endsSession(status: Int): Boolean = status == 401
