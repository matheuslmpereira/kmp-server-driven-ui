package dev.poc.sdui.navigation

import dev.poc.sdui.model.*
import kotlinx.serialization.json.JsonObject
import org.junit.Test
import kotlin.test.assertEquals

class AndroidNavigationManagerTest {
    @Test fun mapsAllCommandsWithoutBusinessRules() {
        val nav=FakeNavigator(); val manager=AndroidNavigationManager(nav); val screen=ScreenEnvelope("x",RendererDescriptor("v1",1),JsonObject(emptyMap()))
        manager.execute(NavigationCommand.Push(screen)); manager.execute(NavigationCommand.Replace(screen)); manager.execute(NavigationCommand.Pop); manager.execute(NavigationCommand.Close)
        assertEquals(listOf("push:x","replace:x","pop","close"),nav.calls)
    }
}
private class FakeNavigator:AndroidNavigator { val calls=mutableListOf<String>(); override fun push(screen:ScreenEnvelope){calls+="push:${screen.screenId}"}; override fun replace(screen:ScreenEnvelope){calls+="replace:${screen.screenId}"}; override fun pop(){calls+="pop"}; override fun close(){calls+="close"} }
