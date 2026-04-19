package com.coderystack.terrae.di

import com.coderystack.terrae.data.agent.ScanAgent
import com.coderystack.terrae.domain.agent.IScanAgent
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindScanAgent(impl: ScanAgent): IScanAgent
}
