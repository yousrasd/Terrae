package com.coderystack.terrae.ui.viewmodel

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coderystack.terrae.R
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.data.model.UserProfile
import com.coderystack.terrae.domain.repository.IUserRepository
import com.coderystack.terrae.domain.usecase.GetFeedUseCase
import com.coderystack.terrae.domain.usecase.MarkCleanedUseCase
import com.coderystack.terrae.domain.usecase.SubmitReportUseCase
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ScanUiState {
    object Idle : ScanUiState()
    object Scanning : ScanUiState()
    data class Success(val report: TrashReport) : ScanUiState()
    data class Error(@StringRes val messageRes: Int) : ScanUiState()
}

@HiltViewModel
class TerraViewModel @Inject constructor(
    private val getFeedUseCase: GetFeedUseCase,
    private val submitReportUseCase: SubmitReportUseCase,
    private val markCleanedUseCase: MarkCleanedUseCase,
    private val userRepo: IUserRepository
) : ViewModel() {

    private val userId: String = userRepo.getCurrentUserId()

    val feedState: StateFlow<List<TrashReport>> = getFeedUseCase.execute()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState

    val userState: StateFlow<UserProfile> = userRepo.getProfile(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    private val _deviceLocation = MutableStateFlow<LatLng?>(null)
    val deviceLocation: StateFlow<LatLng?> = _deviceLocation

    private val _errorMessage = MutableStateFlow<Int?>(null)
    @get:StringRes
    val errorMessage: StateFlow<Int?> = _errorMessage

    fun clearError() {
        _errorMessage.value = null
    }

    fun updateLocation(lat: Double, lng: Double) {
        _deviceLocation.value = LatLng(lat, lng)
    }

    suspend fun submitReport(bitmap: Bitmap, lat: Double, lng: Double) {
        _scanState.value = ScanUiState.Scanning
        try {
            val report = submitReportUseCase.execute(bitmap, lat, lng)
            _scanState.value = ScanUiState.Success(report)
        } catch (e: Exception) {
            _scanState.value = ScanUiState.Error(R.string.error_unknown)
        }
    }

    fun markCleaned(reportId: String, severity: Severity) {
        viewModelScope.launch {
            try {
                markCleanedUseCase.execute(reportId, severity, userId)
            } catch (e: Exception) {
                _errorMessage.value = R.string.error_mark_cleaned_failed
            }
        }
    }

    fun resetScan() {
        _scanState.value = ScanUiState.Idle
    }
}
