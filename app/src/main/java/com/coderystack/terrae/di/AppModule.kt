package com.coderystack.terrae.di

import com.coderystack.terrae.data.agent.CleanAgent
import com.coderystack.terrae.data.agent.ScanAgent
import com.coderystack.terrae.data.repository.TrashRepository
import com.coderystack.terrae.data.repository.UserRepository
import com.coderystack.terrae.domain.agent.ICleanAgent
import com.coderystack.terrae.domain.agent.IScanAgent
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindCleanAgent(impl: CleanAgent): ICleanAgent

    @Binds
    @Singleton
    abstract fun bindScanAgent(impl: ScanAgent): IScanAgent

    @Binds
    @Singleton
    abstract fun bindTrashRepository(impl: TrashRepository): ITrashRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepository): IUserRepository

    companion object {

        @Provides
        @Singleton
        fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

        @Provides
        @Singleton
        fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

        @Provides
        @Singleton
        fun provideFirebaseStorage(): FirebaseStorage = FirebaseStorage.getInstance()
    }
}
