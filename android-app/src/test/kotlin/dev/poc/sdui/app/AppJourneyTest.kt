package dev.poc.sdui.app

import dev.poc.sdui.model.*
import dev.poc.sdui.runtime.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import org.junit.Test
import kotlin.test.*

class AppJourneyTest {
    @Test fun `V1 to V2 actions and back journey`()=runTest {
        val v1=JourneyBuilder("v1",1); val v2=JourneyBuilder("v2",2); val nav=JourneyNav(); val repo=JourneyRepo()
        val runtime=SduiRuntime(listOf(v1,v2),repo,nav,this)
        assertEquals("v1",runtime.start().renderer.id); assertTrue(nav.commands.first() is NavigationCommand.Replace)
        runtime.handleEvent(SduiEvent("address","continue",EventType.NAVIGATION)); val next=(nav.commands.last() as NavigationCommand.Push).screen; assertEquals("v2",next.renderer.id)
        runtime.handleEvent(SduiEvent("checkout","validateCoupon",EventType.ACTION,buildJsonObject { put("coupon","POC20") })); runtime.handleEvent(SduiEvent("checkout","lookupAddress",EventType.ACTION,buildJsonObject { put("cep","30140071") })); advanceUntilIdle()
        assertEquals(listOf("validateCoupon","lookupAddress"),repo.actions.map { it.actionId })
        runtime.handleEvent(SduiEvent("checkout","back",EventType.NAVIGATION)); assertSame(NavigationCommand.Pop,nav.commands.last())
    }
}
private class JourneyBuilder(override val id:String,val version:Int):ViewBuilder { override fun supports(schemaVersion:Int)=schemaVersion==version; override fun render(screen:ScreenEnvelope,eventSink:ViewEventSink)=Unit; override fun update(screenId:String,state:ScreenActionState)=Unit }
private class JourneyNav:NavigationManager { val commands=mutableListOf<NavigationCommand>(); override fun execute(command:NavigationCommand){commands+=command} }
private class JourneyRepo:ScreenRepository { val actions=mutableListOf<ActionRequest>(); override suspend fun startScreen()=journeyScreen("address","v1",1); override suspend fun sendEvent(event:SduiEvent)=journeyScreen("checkout","v2",2); override suspend fun executeAction(request:ActionRequest,debugDelayMs:Long?)=buildJsonObject { put("ok",true) }.also { actions+=request } }
private fun journeyScreen(id:String,renderer:String,version:Int)=ScreenEnvelope(id,RendererDescriptor(renderer,version),if(renderer=="v1") buildJsonObject { put("fields",JsonArray(emptyList())) } else buildJsonObject { putJsonObject("layout") { putJsonArray("children") {} } })
