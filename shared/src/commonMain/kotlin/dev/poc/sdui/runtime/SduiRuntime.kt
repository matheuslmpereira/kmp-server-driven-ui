package dev.poc.sdui.runtime

import dev.poc.sdui.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SduiRuntime(
    viewBuilders: List<ViewBuilder>,
    private val repository: ScreenRepository,
    private val navigation: NavigationManager,
    private val scope: CoroutineScope,
) {
    private val builders = viewBuilders.associateBy { it.id }
    private val generations = mutableMapOf<String, Long>()
    private val running = mutableSetOf<String>()
    private val queueLocks = mutableMapOf<String, Mutex>()
    private val lock = Mutex()

    suspend fun start(): ScreenEnvelope = repository.startScreen().also {
        render(it)
        navigation.execute(NavigationCommand.Replace(it))
    }

    fun render(screen: ScreenEnvelope): ViewBuilder {
        val builder = resolve(screen)
        builder.render(screen, ViewEventSink { event -> scope.launch { handleEvent(event) } })
        return builder
    }

    fun resolve(screen: ScreenEnvelope): ViewBuilder {
        val builder = builders[screen.renderer.id] ?: throw UnsupportedRendererException(screen.renderer.id)
        if (!builder.supports(screen.renderer.schemaVersion)) throw UnsupportedSchemaException(builder.id, screen.renderer.schemaVersion)
        return builder
    }

    suspend fun handleEvent(event: SduiEvent) {
        when (event.type) {
            EventType.NAVIGATION -> when (event.eventId) {
                "back" -> navigation.execute(NavigationCommand.Pop)
                "close" -> navigation.execute(NavigationCommand.Close)
                else -> repository.sendEvent(event)?.let { next -> render(next); navigation.execute(NavigationCommand.Push(next)) }
            }
            EventType.ACTION -> {
                val payload = event.payload ?: return
                if (event.eventId == "lookupAddress") {
                    val cep = payload.toString().filter(Char::isDigit)
                    if (cep.length != 8) {
                        builders.values.forEach { it.update(event.screenId, ScreenActionState.Error("CEP must have 8 digits")) }
                        return
                    }
                }
                val policy = when (event.eventId) {
                    "lookupAddress" -> ConcurrencyPolicy.LATEST_WINS
                    "validateCoupon" -> ConcurrencyPolicy.DROP_IF_RUNNING
                    else -> ConcurrencyPolicy.PARALLEL
                }
                dispatchAction(ActionRequest(event.screenId, event.eventId, payload), policy)
            }
            EventType.UI -> Unit
        }
    }

    fun dispatchAction(request: ActionRequest, policy: ConcurrencyPolicy, debugDelayMs: Long? = null): Job = scope.launch {
        val key = "${request.screenId}:${request.actionId}"
        when (policy) {
            ConcurrencyPolicy.LATEST_WINS -> latestWins(key, request, debugDelayMs)
            ConcurrencyPolicy.DROP_IF_RUNNING -> dropIfRunning(key, request, debugDelayMs)
            ConcurrencyPolicy.QUEUE -> lock.withLock { queueLocks.getOrPut(key) { Mutex() } }.withLock { execute(request, debugDelayMs) }
            ConcurrencyPolicy.PARALLEL -> execute(request, debugDelayMs)
        }
    }

    private suspend fun latestWins(key: String, request: ActionRequest, delay: Long?) {
        val generation = lock.withLock { (generations[key] ?: 0L).plus(1).also { generations[key] = it } }
        update(request, ScreenActionState.Loading)
        val result = runCatching { repository.executeAction(request, delay) }
        if (lock.withLock { generations[key] == generation }) update(request, result.fold({ ScreenActionState.Success(it) }, { ScreenActionState.Error(it.message ?: "Action failed") }))
    }

    private suspend fun dropIfRunning(key: String, request: ActionRequest, delay: Long?) {
        if (!lock.withLock { if (key in running) false else { running += key; true } }) return
        try { execute(request, delay) } finally { lock.withLock { running -= key } }
    }

    private suspend fun execute(request: ActionRequest, delay: Long?) {
        update(request, ScreenActionState.Loading)
        val state = runCatching { repository.executeAction(request, delay) }.fold({ ScreenActionState.Success(it) }, { ScreenActionState.Error(it.message ?: "Action failed") })
        update(request, state)
    }

    private fun update(request: ActionRequest, state: ScreenActionState) {
        builders.values.forEach { it.update(request.screenId, state) }
    }
}
