package com.example.aktivfit.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Modul Hilt utama tingkat aplikasi untuk AktivFit.
 * Penyedia dependensi (Database, Repository, Network, Firebase) akan didaftarkan pada fase berikutnya.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule
