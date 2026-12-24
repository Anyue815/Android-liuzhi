package com.liuzhi.android.data.dto

data class LoginRequest(
    val account: String,
    val password: String
)

data class LoginResultDto(
    val user: LoginUserDto? = null,
    val token: String? = null
)

data class LoginUserDto(
    val id: Long = 0,
    val nickname: String? = null,
    val role: String? = null,
    val region: String? = null
)
