package com.asmrhelper.domain.repository

import com.asmrhelper.domain.model.ListenTogetherState
import kotlinx.coroutines.flow.StateFlow

interface ListenTogetherRepository {
    val state: StateFlow<ListenTogetherState>
    fun createRoom()
    fun joinRoom(invite: String)
    fun restore()
    fun leaveRoom()
    fun follow()
    fun inviteText(): String
}
