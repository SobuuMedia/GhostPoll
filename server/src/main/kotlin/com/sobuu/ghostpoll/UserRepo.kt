package com.sobuu.ghostpoll

import com.sobuu.ghostpoll.db.AppUsers
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.mindrot.jbcrypt.BCrypt

@Serializable
data class UserInfo(val username: String, val role: String, val createdAt: Long)

@Serializable
data class CreateUserRequest(val username: String, val password: String, val role: String)

object UserRepo {

    fun getAll(): List<UserInfo> = transaction {
        AppUsers.selectAll().map {
            UserInfo(
                username = it[AppUsers.username],
                role = it[AppUsers.role],
                createdAt = it[AppUsers.createdAt]
            )
        }
    }

    fun findByUsername(username: String): UserInfo? = transaction {
        AppUsers.selectAll()
            .where { AppUsers.username eq username }
            .map {
                UserInfo(
                    username = it[AppUsers.username],
                    role = it[AppUsers.role],
                    createdAt = it[AppUsers.createdAt]
                )
            }
            .firstOrNull()
    }

    fun verifyPassword(username: String, password: String): Boolean = transaction {
        val hash = AppUsers.selectAll()
            .where { AppUsers.username eq username }
            .map { it[AppUsers.passwordHash] }
            .firstOrNull()
        hash != null && BCrypt.checkpw(password, hash)
    }

    fun create(request: CreateUserRequest): UserInfo = transaction {
        AppUsers.insert {
            it[AppUsers.username] = request.username
            it[passwordHash] = BCrypt.hashpw(request.password, BCrypt.gensalt())
            it[AppUsers.role] = request.role
            it[createdAt] = System.currentTimeMillis()
        }
        UserInfo(request.username, request.role, System.currentTimeMillis())
    }

    fun delete(username: String): Boolean = transaction {
        val exists = AppUsers.selectAll().where { AppUsers.username eq username }.count() > 0L
        if (exists) {
            AppUsers.deleteWhere { AppUsers.username eq username }
        }
        exists
    }

    fun countByRole(role: String): Int = transaction {
        AppUsers.selectAll()
            .where { AppUsers.role eq role }
            .count()
            .toInt()
    }
}
