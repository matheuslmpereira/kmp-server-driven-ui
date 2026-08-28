package dev.poc.sdui.runtime

import dev.poc.sdui.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import kotlin.test.*

class SduiRuntimeTest {
    private val v1 = FakeBuilder("v1", 1)
    private val v2 = FakeBuilder("v2", 2)
    private val nav = FakeNavigation()
    private val repo = FakeRepository()
    private fun runtime(scope: CoroutineScope) = SduiRuntime(listOf(v1,v2),repo,nav,scope)

    @Test fun startScreenAndV1Resolution() = runTest { val screen=runtime(this).start(); assertEquals("address",screen.screenId); assertEquals(1,v1.rendered.size) }
    @Test fun v2Resolution() = runTest { assertSame(v2,runtime(this).resolve(screen("checkout","v2",2))) }
    @Test fun unsupportedBuilderIsExplicit() = runTest { assertFailsWith<UnsupportedRendererException> { runtime(this).resolve(screen("x","v3",1)) } }
    @Test fun unsupportedSchemaIsExplicit() = runTest { assertFailsWith<UnsupportedSchemaException> { runtime(this).resolve(screen("x","v1",9)) } }
    @Test fun navigationEventRoutesThroughRepositoryAndManager() = runTest { runtime(this).handleEvent(SduiEvent("address","continue",EventType.NAVIGATION)); assertTrue(nav.commands.single() is NavigationCommand.Push); assertEquals("continue",repo.events.single().eventId) }
    @Test fun actionLoadingAndSuccess() = runTest { runtime(this).dispatchAction(action("lookupAddress"),ConcurrencyPolicy.PARALLEL).join(); assertIs<ScreenActionState.Loading>(v1.states[0]); assertIs<ScreenActionState.Success>(v1.states[1]) }
    @Test fun actionError() = runTest { repo.failure=IllegalStateException("boom"); runtime(this).dispatchAction(action("lookupAddress"),ConcurrencyPolicy.PARALLEL).join(); assertEquals("boom",(v1.states.last() as ScreenActionState.Error).message) }
    @Test fun latestWinsDiscardsSlowResponse() = runTest {
        repo.action = { req -> val cep=req.payload.jsonObject["cep"]!!.jsonPrimitive.content; if(cep.endsWith("71")) delay(200) else delay(10); buildJsonObject { put("cep",cep) } }
        val r=runtime(this)
        r.dispatchAction(action("lookupAddress","cep","30140071"),ConcurrencyPolicy.LATEST_WINS)
        advanceTimeBy(1)
        r.dispatchAction(action("lookupAddress","cep","30140072"),ConcurrencyPolicy.LATEST_WINS)
        advanceUntilIdle()
        val successes=v1.states.filterIsInstance<ScreenActionState.Success>()
        assertEquals(listOf("30140072"),successes.map { it.data.jsonObject["cep"]!!.jsonPrimitive.content })
    }
    @Test fun dropIfRunningIgnoresSecondCoupon() = runTest {
        repo.action={ delay(100); buildJsonObject { put("ok",true) } }
        val r=runtime(this); r.dispatchAction(action("validateCoupon","coupon","POC20"),ConcurrencyPolicy.DROP_IF_RUNNING); r.dispatchAction(action("validateCoupon","coupon","POC20"),ConcurrencyPolicy.DROP_IF_RUNNING); advanceUntilIdle()
        assertEquals(1,repo.actions.size)
    }

    private fun action(id:String,key:String="x",value:String="y")=ActionRequest("address",id,buildJsonObject { put(key,value) })
}

private fun screen(id:String="address",renderer:String="v1",version:Int=1)=ScreenEnvelope(id,RendererDescriptor(renderer,version),JsonObject(emptyMap()))
private class FakeBuilder(override val id:String,private val version:Int):ViewBuilder {
    val rendered=mutableListOf<ScreenEnvelope>(); val states=mutableListOf<ScreenActionState>()
    override fun supports(schemaVersion:Int)=schemaVersion==version
    override fun render(screen:ScreenEnvelope,eventSink:ViewEventSink){rendered+=screen}
    override fun update(screenId:String,state:ScreenActionState){states+=state}
}
private class FakeNavigation:NavigationManager { val commands=mutableListOf<NavigationCommand>(); override fun execute(command:NavigationCommand){commands+=command} }
private class FakeRepository:ScreenRepository {
    val events=mutableListOf<SduiEvent>(); val actions=mutableListOf<ActionRequest>(); var failure:Throwable?=null
    var action:suspend(ActionRequest)->JsonElement={ buildJsonObject { put("ok",true) } }
    override suspend fun startScreen()=screen()
    override suspend fun sendEvent(event:SduiEvent)=screen("checkout","v2",2).also { events+=event }
    override suspend fun executeAction(request:ActionRequest,debugDelayMs:Long?):JsonElement { actions+=request; failure?.let { throw it }; return action(request) }
}
