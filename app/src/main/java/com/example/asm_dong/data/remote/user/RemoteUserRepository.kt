package com.example.asm_dong.data.remote.user

import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.ApiException
import com.example.asm_dong.data.remote.NetworkError
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.data.remote.unwrap
import com.example.asm_dong.data.remote.auth.toApi
import com.example.asm_dong.data.remote.auth.toDomain
import com.example.asm_dong.data.remote.auth.toExplanationStyleApi
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.UserRepository
import retrofit2.HttpException
import java.io.IOException

/** Backend-backed implementation of [UserRepository]. */
class RemoteUserRepository : UserRepository {

    private val api = ApiClient.create(UserApi::class.java)

    /** Fetches the current profile, clearing the session when it expired. */
    override suspend fun getUser(): User = try {
        api.getMe().unwrap().toDomain()
    } catch (error: HttpException) {
        if (error.code() == 401) TokenStore.clear()
        throw NetworkError.toApiException(error)
    } catch (error: IOException) {
        throw ApiException(0, "NETWORK_ERROR", NetworkError.userMessage(error))
    }

    /** Persists the editable profile fields and refreshes the cached identity. */
    override suspend fun updateUser(user: User): User = try {
        val dto = api.updateMe(
            UpdateUserRequest(
                name = user.name,
                educationLevel = user.educationLevel.toApi(),
                subjects = user.subjects,
                explanationStyle = user.toExplanationStyleApi()
            )
        ).unwrap()
        TokenStore.updateIdentity(dto.name, dto.email)
        dto.toDomain()
    } catch (error: HttpException) {
        if (error.code() == 401) TokenStore.clear()
        throw NetworkError.toApiException(error)
    } catch (error: IOException) {
        throw ApiException(0, "NETWORK_ERROR", NetworkError.userMessage(error))
    }
}
