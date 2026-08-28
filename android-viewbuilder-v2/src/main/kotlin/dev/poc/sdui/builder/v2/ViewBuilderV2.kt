package dev.poc.sdui.builder.v2

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.poc.sdui.model.*
import dev.poc.sdui.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.*

data class V2Model(val screenId:String="",val componentKeys:List<String> = emptyList(),val state:ScreenActionState?=null)
class ViewBuilderV2:ViewBuilder {
    override val id="v2"; val model=MutableStateFlow(V2Model()); private var sink=ViewEventSink {}
    override fun supports(schemaVersion:Int)=schemaVersion==2
    override fun render(screen:ScreenEnvelope,eventSink:ViewEventSink) {
        val children=screen.viewConfig.jsonObject["layout"]!!.jsonObject["children"]!!.jsonArray
        sink=eventSink; model.value=V2Model(screen.screenId,children.mapNotNull { it.jsonObject["key"]?.jsonPrimitive?.content })
    }
    override fun update(screenId:String,state:ScreenActionState){if(model.value.screenId==screenId)model.value=model.value.copy(state=state)}
    fun coupon(value:String)=sink.emit(SduiEvent(model.value.screenId,"validateCoupon",EventType.ACTION,buildJsonObject { put("coupon",value) }))
    fun back()=sink.emit(SduiEvent(model.value.screenId,"back",EventType.NAVIGATION))
}
@Composable fun V2Screen(builder:ViewBuilderV2) {
    val model by builder.model.collectAsState(); var coupon by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("Checkout V2",style=MaterialTheme.typography.headlineMedium)
        OutlinedTextField(coupon,{coupon=it},label={Text("Cupom")})
        Button({builder.coupon(coupon)}){Text("Aplicar cupom")}
        when(val state=model.state){ ScreenActionState.Loading->CircularProgressIndicator(); is ScreenActionState.Success->Text(state.data.toString()); is ScreenActionState.Error->Text(state.message,color=MaterialTheme.colorScheme.error); null->Unit }
        OutlinedButton(builder::back){Text("Voltar")}
    }
}
