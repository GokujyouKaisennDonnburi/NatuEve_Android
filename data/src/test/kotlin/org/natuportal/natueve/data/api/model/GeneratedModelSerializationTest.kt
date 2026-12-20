package org.natuportal.natueve.data.api.model

import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test

/**
 * swagger から生成した型が kotlinx.serialization で JSON と相互に変換できることを確かめる。
 */
class GeneratedModelSerializationTest {
    private val json = Json

    @Test
    fun `number型のexpirationTimeを含むCreatePushSubscriptionRequestを変換できる`() {
        val source =
            """
            {
              "endpoint": "https://push.example.com/send/abc",
              "keys": {"auth": "auth-value", "p256dh": "p256dh-value"},
              "expirationTime": 1767225600000
            }
            """.trimIndent()

        val decoded = json.decodeFromString<CreatePushSubscriptionRequest>(source)

        assertEquals("https://push.example.com/send/abc", decoded.endpoint)
        assertEquals(PushSubscriptionKeys(auth = "auth-value", p256dh = "p256dh-value"), decoded.propertyKeys)
        assertEquals(1767225600000.0, decoded.expirationTime)

        val encoded = json.encodeToString(decoded)

        assertEquals(
            1767225600000.0,
            json.parseToJsonElement(encoded).jsonObject.getValue("expirationTime").jsonPrimitive.double,
        )
        assertEquals(decoded, json.decodeFromString<CreatePushSubscriptionRequest>(encoded))
    }
}
