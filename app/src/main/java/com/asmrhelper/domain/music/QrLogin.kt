package com.asmrhelper.domain.music

import kotlinx.coroutines.flow.Flow

interface QrLogin {
    fun loginByQr(): Flow<QrStep>
}

sealed interface QrStep {
    class Ready(val url: String) : QrStep
    data object Confirm : QrStep
    data object Expired : QrStep
    data object Success : QrStep
    data object Failed : QrStep
}
