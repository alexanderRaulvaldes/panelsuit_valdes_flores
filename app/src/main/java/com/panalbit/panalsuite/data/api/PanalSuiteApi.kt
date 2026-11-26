package com.panalbit.panalsuite.data.api

import com.panalbit.panalsuite.model.Ticket
import com.panalbit.panalsuite.model.User
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val user: User
)

interface PanalSuiteApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/users/{id}")
    suspend fun getUserById(@Path("id") id: Int): Response<User>

    @GET("api/tickets")
    suspend fun getTickets(): Response<List<Ticket>>

    @POST("api/tickets")
    suspend fun createTicket(@Body ticket: Ticket): Response<Ticket>

    @DELETE("api/tickets/{id}")
    suspend fun deleteTicket(@Path("id") id: String): Response<Unit>

    @PUT("api/tickets/{id}")
    suspend fun updateTicket(
        @Path("id") id: String,
        @Body ticket: Ticket
    ): Response<Ticket>
}