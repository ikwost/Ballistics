package com.eli.testai.di

import com.eli.testai.data.scanner.AndroidDocumentScannerEngine
import com.eli.testai.domain.scanner.DocumentScannerEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ScannerModule {

    @Binds
    @Singleton
    abstract fun bindDocumentScannerEngine(
        impl: AndroidDocumentScannerEngine
    ): DocumentScannerEngine
}
