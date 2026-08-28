package dev.poc.sdui.runtime

import dev.poc.sdui.model.*
import kotlinx.serialization.json.JsonElement

fun interface ViewEventSink { fun emit(event: SduiEvent) }

interface ViewBuilder {
    val id: String
    fun supports(schemaVersion: Int): Boolean
    fun render(screen: ScreenEnvelope, eventSink: ViewEventSink)
    fun update(screenId: String, state: ScreenActionState)
}

interface NavigationManager { fun execute(command: NavigationCommand) }

interface ScreenRepository {
    suspend fun startScreen(): ScreenEnvelope
    suspend fun sendEvent(event: SduiEvent): ScreenEnvelope?
    suspend fun executeAction(request: ActionRequest, debugDelayMs: Long? = null): JsonElement
}

class UnsupportedRendererException(id: String) : IllegalArgumentException("Unsupported renderer: $id")
class UnsupportedSchemaException(id: String, version: Int) : IllegalArgumentException("Unsupported schema $id/$version")
