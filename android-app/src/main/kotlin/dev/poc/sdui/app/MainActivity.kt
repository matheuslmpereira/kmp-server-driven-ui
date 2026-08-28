package dev.poc.sdui.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import dev.poc.sdui.builder.v1.*
import dev.poc.sdui.builder.v2.*
import dev.poc.sdui.model.*
import dev.poc.sdui.navigation.*
import dev.poc.sdui.network.KtorScreenRepository
import dev.poc.sdui.runtime.SduiRuntime
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class MainActivity : ComponentActivity() {
    private val v1=ViewBuilderV1(); private val v2=ViewBuilderV2()
    private val composeNavigator=ComposeAndroidNavigator()
    private val navigation=AndroidNavigationManager(composeNavigator)
    private val runtime by lazy { SduiRuntime(listOf(v1,v2),KtorScreenRepository("http://10.0.2.2:8080"),navigation,lifecycleScope) }

    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme { SduiApp() } } }

    @Composable private fun SduiApp() {
        val controller=rememberNavController(); LaunchedEffect(controller) { composeNavigator.bind(controller); runtime.start() }
        NavHost(controller,"loading") {
            composable("loading") { CircularProgressIndicator() }
            composable("screen/{key}") { entry ->
                val screen=composeNavigator.screen(entry.arguments?.getString("key").orEmpty())
                if(screen==null) Text("Missing screen") else when(screen.renderer.id) { "v1"->V1Screen(v1); "v2"->V2Screen(v2); else->Text("Unsupported renderer") }
            }
        }
    }
}

private class ComposeAndroidNavigator:AndroidNavigator {
    private lateinit var nav:NavHostController; private val screens=ConcurrentHashMap<String,ScreenEnvelope>(); private val sequence=AtomicLong()
    fun bind(controller:NavHostController){nav=controller}
    fun screen(key:String)=screens[key]
    private fun route(screen:ScreenEnvelope):String { val key="${screen.screenId}-${sequence.incrementAndGet()}"; screens[key]=screen; return "screen/$key" }
    override fun push(screen:ScreenEnvelope){nav.navigate(route(screen))}
    override fun replace(screen:ScreenEnvelope){nav.navigate(route(screen)){popUpTo(nav.graph.startDestinationId){inclusive=true}}}
    override fun pop(){nav.popBackStack()}
    override fun close(){nav.popBackStack(nav.graph.startDestinationId,true)}
}
