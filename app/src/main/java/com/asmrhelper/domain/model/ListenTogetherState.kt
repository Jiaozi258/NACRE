package com.asmrhelper.domain.model

data class ListenTogetherState(
    val roomId: String? = null,
    val uid: String = "",
    val members: String = "",
    val track: String = "",
    val upcoming: String = "",
    val following: Boolean = false,
    val busy: Boolean = false,
    val error: String = ""
) {
    val inRoom get() = roomId != null
}
