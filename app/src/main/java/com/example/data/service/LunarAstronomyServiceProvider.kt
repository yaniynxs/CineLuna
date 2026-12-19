package com.example.data.service

/**
 * Service provider providing access to [LunarAstronomyService] across the application.
 * Enables dependency injection, mocking in test environments, or default singleton resolution.
 */
object LunarAstronomyServiceProvider {

    @Volatile
    private var customService: LunarAstronomyService? = null

    /**
     * Resolves the active [LunarAstronomyService] instance.
     */
    fun getService(): LunarAstronomyService {
        return customService ?: DefaultLunarAstronomyService.getInstance()
    }

    /**
     * Overrides the service instance (e.g. for unit testing or custom mock configurations).
     */
    fun setService(service: LunarAstronomyService?) {
        customService = service
    }
}
