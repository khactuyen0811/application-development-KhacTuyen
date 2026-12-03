package com.example.asm_dong.di

import android.content.Context
import com.example.asm_dong.data.mock.MockAuthRepository
import com.example.asm_dong.data.mock.MockChatRepository
import com.example.asm_dong.data.mock.MockGamificationRepository
import com.example.asm_dong.data.mock.MockProgressRepository
import com.example.asm_dong.data.mock.MockQuizRepository
import com.example.asm_dong.data.mock.MockUserRepository
import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.auth.RemoteAuthRepository
import com.example.asm_dong.data.remote.chat.RemoteChatRepository
import com.example.asm_dong.data.remote.gamification.RemoteGamificationRepository
import com.example.asm_dong.data.remote.progress.RemoteProgressRepository
import com.example.asm_dong.data.remote.quiz.RemoteQuizRepository
import com.example.asm_dong.data.remote.user.RemoteUserRepository
import com.example.asm_dong.domain.repository.AuthRepository
import com.example.asm_dong.domain.repository.ChatRepository
import com.example.asm_dong.domain.repository.GamificationRepository
import com.example.asm_dong.domain.repository.ProgressRepository
import com.example.asm_dong.domain.repository.QuizRepository
import com.example.asm_dong.domain.repository.UserRepository

/**
 * Manual service locator (Hilt is not used in this project). Repositories talk to
 * the Express backend by default; set [useMocks] to true to fall back to the
 * offline mock data set.
 */
object ServiceLocator {

    @Volatile
    var useMocks: Boolean = true

    fun init(context: Context) {
        ApiClient.init(context)
        com.example.asm_dong.data.local.LocalChatStorage.init(context)
        com.example.asm_dong.data.local.LocalUserStorage.init(context)
    }

    val authRepository: AuthRepository by lazy {
        if (useMocks) MockAuthRepository() else RemoteAuthRepository()
    }
    val userRepository: UserRepository by lazy {
        if (useMocks) MockUserRepository() else RemoteUserRepository()
    }
    val chatRepository: ChatRepository by lazy {
        if (useMocks) MockChatRepository() else RemoteChatRepository()
    }
    val quizRepository: QuizRepository by lazy {
        if (useMocks) MockQuizRepository() else RemoteQuizRepository()
    }
    val progressRepository: ProgressRepository by lazy {
        if (useMocks) MockProgressRepository() else RemoteProgressRepository()
    }
    val gamificationRepository: GamificationRepository by lazy {
        if (useMocks) MockGamificationRepository() else RemoteGamificationRepository()
    }
}
