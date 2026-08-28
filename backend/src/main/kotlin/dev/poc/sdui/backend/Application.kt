package dev.poc.sdui.backend

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable data class RendererDescriptor(val id: String, val schemaVersion: Int)
@Serializable data class ScreenEnvelope(val screenId: String, val renderer: RendererDescriptor, val viewConfig: JsonElement)
@Serializable data class EventRequest(val screenId: String, val eventId: String, val type: String, val payload: JsonElement? = null)
@Serializable data class ActionRequest(val screenId: String, val actionId: String, val payload: JsonElement = JsonObject(emptyMap()))

fun main() = EngineMain.main(emptyArray())

fun Application.module() {
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; explicitNulls = false }) }
    routing {
        get("/health") { call.respond(buildJsonObject { put("status", "ok") }) }
        get("/api/v1/screens/start") { call.respond(startScreen()) }
        post("/api/v1/screens/{screenId}/events/{eventId}") {
            val body = call.receive<EventRequest>()
            when (call.parameters["eventId"] ?: body.eventId) {
                "continue" -> call.respond(checkoutScreen())
                else -> call.respond(HttpStatusCode.BadRequest, error("unknown_event"))
            }
        }
        post("/api/v1/screens/{screenId}/actions/{actionId}") {
            call.request.headers["X-Debug-Delay-Ms"]?.toLongOrNull()?.coerceIn(0, 5_000)?.let { delay(it) }
            val body = call.receive<ActionRequest>()
            when (call.parameters["actionId"] ?: body.actionId) {
                "lookupAddress" -> {
                    val cep = body.payload.jsonObject["cep"]?.jsonPrimitive?.content.orEmpty()
                    val address = when (cep) {
                        "30140071" -> Triple("Rua Exemplo", "Belo Horizonte", "MG")
                        "30140072" -> Triple("Avenida B", "Contagem", "MG")
                        else -> null
                    }
                    if (address == null) call.respond(HttpStatusCode.NotFound, error("cep_not_found"))
                    else call.respond(buildJsonObject { put("street", address.first); put("city", address.second); put("state", address.third) })
                }
                "validateCoupon" -> {
                    val coupon = body.payload.jsonObject["coupon"]?.jsonPrimitive?.content.orEmpty()
                    if (coupon == "POC20") call.respond(buildJsonObject {
                        put("valid", true); put("discountPercentage", 20); put("description", "20% de desconto")
                    }) else call.respond(HttpStatusCode.UnprocessableEntity, error("invalid_coupon"))
                }
                else -> call.respond(HttpStatusCode.BadRequest, error("unknown_action"))
            }
        }
    }
}

private fun startScreen() = ScreenEnvelope("address", RendererDescriptor("v1", 1), buildJsonObject {
    put("title", "Endereço"); putJsonArray("fields") { add(buildJsonObject { put("id", "cep"); put("type", "text") }) }
    put("primaryAction", "continue")
})

private fun checkoutScreen() = ScreenEnvelope("checkout", RendererDescriptor("v2", 2), buildJsonObject {
    putJsonObject("layout") { put("type", "column"); putJsonArray("children") {
        add(buildJsonObject { put("component", "input"); put("key", "coupon") })
        add(buildJsonObject { put("component", "button"); put("event", "validateCoupon") })
    } }
})

private fun error(code: String) = buildJsonObject { put("error", code) }
