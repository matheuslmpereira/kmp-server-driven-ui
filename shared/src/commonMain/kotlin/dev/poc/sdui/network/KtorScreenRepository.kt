package dev.poc.sdui.network

import dev.poc.sdui.model.*
import dev.poc.sdui.runtime.ScreenRepository
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.*

class KtorScreenRepository(private val baseUrl: String, client: HttpClient? = null) : ScreenRepository {
    private val http = client ?: HttpClient { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }

    override suspend fun startScreen(): ScreenEnvelope = checked(http.get("$baseUrl/api/v1/screens/start"))
    override suspend fun sendEvent(event: SduiEvent): ScreenEnvelope? = checked(http.post("$baseUrl/api/v1/screens/${event.screenId}/events/${event.eventId}") { contentType(ContentType.Application.Json); setBody(event) })
    override suspend fun executeAction(request: ActionRequest, debugDelayMs: Long?): JsonElement = checked(http.post("$baseUrl/api/v1/screens/${request.screenId}/actions/${request.actionId}") {
        contentType(ContentType.Application.Json); debugDelayMs?.let { header("X-Debug-Delay-Ms", it) }; setBody(request)
    })
    private suspend inline fun <reified T> checked(response: HttpResponse): T {
        if (!response.status.isSuccess()) throw RemoteFailure(response.status.value, response.bodyAsText())
        return response.body()
    }
}
