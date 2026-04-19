package com.coderystack.terrae.domain.usecase

import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.repository.ITrashRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFeedUseCase @Inject constructor(
    private val trashRepo: ITrashRepository
) {
    fun execute(): Flow<List<TrashReport>> = trashRepo.getFeed()
}
