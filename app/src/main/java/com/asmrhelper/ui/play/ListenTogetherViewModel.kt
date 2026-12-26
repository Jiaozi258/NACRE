package com.asmrhelper.ui.play

import androidx.lifecycle.ViewModel
import com.asmrhelper.domain.model.ListenTogetherState
import com.asmrhelper.domain.repository.ListenTogetherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ListenTogetherViewModel @Inject constructor(
    private val repository: ListenTogetherRepository
) : ViewModel() {

    val state: StateFlow<ListenTogetherState> = repository.state

    fun inviteText() = repository.inviteText()
    fun createRoom() = repository.createRoom()
    fun joinRoom(invite: String) = repository.joinRoom(invite)
    fun leaveRoom() = repository.leaveRoom()
    fun restore() = repository.restore()
    fun follow() = repository.follow()
}
