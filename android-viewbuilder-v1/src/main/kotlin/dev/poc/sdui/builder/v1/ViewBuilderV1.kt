package dev.poc.sdui.builder.v1

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.poc.sdui.model.*
import dev.poc.sdui.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*

data class V1Model(val screenId:String="",val title:String="",val state:ScreenActionState?=null)

class ViewBuilderV1 : ViewBuilder {
    override val id="v1"
    val model=MutableStateFlow(V1Model())
    private var sink=ViewEventSink {}
    override fun supports(schemaVersion:Int)=schemaVersion==1
    override fun render(screen:ScreenEnvelope,eventSink:ViewEventSink) {
        val config=screen.viewConfig.jsonObject
        require(config["fields"] is JsonArray) { "V1 requires fields" }
        sink=eventSink; model.value=V1Model(screen.screenId,config["title"]?.jsonPrimitive?.content ?: "SDUI")
    }
    override fun update(screenId:String,state:ScreenActionState) { if(model.value.screenId==screenId) model.value=model.value.copy(state=state) }
    fun lookup(cep:String)=sink.emit(SduiEvent(model.value.screenId,"lookupAddress",EventType.ACTION,buildJsonObject { put("cep",cep.filter(Char::isDigit)) }))
    fun continueFlow()=sink.emit(SduiEvent(model.value.screenId,"continue",EventType.NAVIGATION))
}

@Composable fun V1Screen(builder:ViewBuilderV1) {
    val model by builder.model.collectAsState(); var cep by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(model.title,style=MaterialTheme.typography.headlineMedium)
        OutlinedTextField(cep,{cep=it},label={Text("CEP")})
        Button({builder.lookup(cep)},enabled=cep.filter(Char::isDigit).length==8){Text("Buscar CEP")}
        when(val state=model.state){ ScreenActionState.Loading->CircularProgressIndicator(); is ScreenActionState.Success->Text(state.data.toString()); is ScreenActionState.Error->Text(state.message,color=MaterialTheme.colorScheme.error); null->Unit }
        Button(builder::continueFlow){Text("Continuar para checkout")}
    }
}
