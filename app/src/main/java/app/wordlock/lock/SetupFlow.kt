package app.wordlock.lock

/**
 * Remembers that the user left for the system Settings to switch the accessibility service on, so
 * [AppLockService] can bring the app back to the front the moment it is enabled.
 */
object SetupFlow {
    @Volatile var awaitingService = false
}
