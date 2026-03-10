package com.deezerwake.app.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Repositories are provided via @Inject constructor injection
 * (annotated with @Singleton in their respective classes).
 * No explicit bindings are needed here.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule
