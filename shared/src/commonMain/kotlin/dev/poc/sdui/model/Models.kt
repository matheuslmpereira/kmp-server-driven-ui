package dev.poc.sdui.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable data class RendererDescriptor(val id: String, val schemaVersion: Int)
@Serializable data class ScreenEnvelope(val screenId: String, val renderer: RendererDescriptor, val viewConfig: JsonElement)
@Serializable enum class EventType { UI, ACTION, NAVIGATION }
@Serializable data class SduiEvent(val screenId: String, val eventId: String, val type: EventType, val payload: JsonElement? = null)
@Serializable data class ActionRequest(val screenId: String, val actionId: String, val payload: JsonElement)
enum class ConcurrencyPolicy { LATEST_WINS, DROP_IF_RUNNING, QUEUE, PARALLEL }

sealed interface ScreenActionState {
    data object Loading : ScreenActionState
    data class Success(val data: JsonElement) : ScreenActionState
    data class Error(val message: String) : ScreenActionState
}

sealed interface NavigationCommand {
    data class Push(val screen: ScreenEnvelope) : NavigationCommand
    data class Replace(val screen: ScreenEnvelope) : NavigationCommand
    data object Pop : NavigationCommand
    data object Close : NavigationCommand
}

data class RemoteFailure(val status: Int, val body: String) : RuntimeException("HTTP $status: $body")
