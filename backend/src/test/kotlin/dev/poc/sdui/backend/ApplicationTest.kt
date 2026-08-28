package dev.poc.sdui.backend

import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import kotlin.test.*

class ApplicationTest {
    private fun ApplicationTestBuilder.client() = createClient { install(ContentNegotiation) { json() } }

    @Test fun health() = testApplication { application { module() }; assertEquals("ok", client().get("/health").body<JsonObject>()["status"]?.jsonPrimitive?.content) }
    @Test fun startIsV1() = testApplication { application { module() }; assertEquals("v1", client().get("/api/v1/screens/start").body<ScreenEnvelope>().renderer.id) }
    @Test fun navigationReturnsV2() = testApplication { application { module() }; val c=client(); val response=c.post("/api/v1/screens/address/events/continue") { contentType(ContentType.Application.Json); setBody(EventRequest("address","continue","NAVIGATION")) }; assertEquals("v2", response.body<ScreenEnvelope>().renderer.id) }
    @Test fun lookupAddress() = testApplication { application { module() }; val response=action("lookupAddress", buildJsonObject { put("cep","30140071") }); assertEquals("Belo Horizonte", response.body<JsonObject>()["city"]?.jsonPrimitive?.content) }
    @Test fun couponSuccess() = testApplication { application { module() }; val response=action("validateCoupon", buildJsonObject { put("coupon","POC20") }); assertEquals(20, response.body<JsonObject>()["discountPercentage"]?.jsonPrimitive?.int) }
    @Test fun couponInvalid() = testApplication { application { module() }; assertEquals(HttpStatusCode.UnprocessableEntity, action("validateCoupon", buildJsonObject { put("coupon","NOPE") }).status) }
    @Test fun debugDelayAccepted() = testApplication { application { module() }; val before=System.currentTimeMillis(); action("lookupAddress", buildJsonObject { put("cep","30140071") }, 80); assertTrue(System.currentTimeMillis()-before >= 60) }

    private suspend fun ApplicationTestBuilder.action(id:String,payload:JsonElement,delay:Int?=null)=client().post("/api/v1/screens/address/actions/$id") { contentType(ContentType.Application.Json); delay?.let { header("X-Debug-Delay-Ms",it) }; setBody(ActionRequest("address",id,payload)) }
}
