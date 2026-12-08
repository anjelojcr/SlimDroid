package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.NotifyHubStore
import dev.anjelojcr.slimdroid.tools.NotifyRule
import dev.anjelojcr.slimdroid.tools.NotifyRuleAction
import dev.anjelojcr.slimdroid.tools.OtpCopierManager
import dev.anjelojcr.slimdroid.tools.WifiNetworkEntry
import dev.anjelojcr.slimdroid.tools.WifiPasswordsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToolboxManagersTest {

    @Test
    fun extractsOtpCodesFromEnglishAndSpanishMessages() {
        assertEquals("482910", OtpCopierManager.extractOtp("Your verification code is 482910."))
        assertEquals("903412", OtpCopierManager.extractOtp("Tu código de seguridad: 903412"))
        assertNull(OtpCopierManager.extractOtp("Hello, how are you today?"))
    }

    @Test
    fun parsesWifiConfigStoreXmlAndGeneratesQrPayload() {
        val sampleXml = """
            <WifiConfigStoreData>
              <NetworkList>
                <Network>
                  <WifiConfiguration>
                    <string name="SSID">&quot;HomeFiber5G&quot;</string>
                    <string name="PreSharedKey">&quot;Sup3rS3cret!&quot;</string>
                    <byte-array name="AllowedKeyMgmt" num="1">02</byte-array>
                  </WifiConfiguration>
                </Network>
              </NetworkList>
            </WifiConfigStoreData>
        """.trimIndent()

        val parsed = WifiPasswordsManager.parseWifiConfigXml(sampleXml)
        assertEquals(1, parsed.size)
        assertEquals("HomeFiber5G", parsed[0].ssid)
        assertEquals("Sup3rS3cret!", parsed[0].password)
        assertEquals("WIFI:T:WPA;S:HomeFiber5G;P:Sup3rS3cret!;;", parsed[0].toQrPayload())
    }

    @Test
    fun matchesNotificationRulesByPackageAndKeyword() {
        val rules = listOf(
            NotifyRule("1", "Bank Flash", "com.bank.app", "transfer", NotifyRuleAction.SCREEN_FLASH, "10B981", true),
            NotifyRule("2", "Disabled Rule", "", "promo", NotifyRuleAction.AUTO_DISMISS, enabled = false),
            NotifyRule("3", "Spam Mute", "", "discount", NotifyRuleAction.AUTO_DISMISS, enabled = true)
        )

        assertEquals("Bank Flash", NotifyHubStore.matchRule(rules, "com.bank.app", "New transfer received")?.name)
        assertNull(NotifyHubStore.matchRule(rules, "com.other.app", "New transfer received"))
        assertEquals("Spam Mute", NotifyHubStore.matchRule(rules, "com.shop.app", "50% discount today")?.name)
        assertNull(NotifyHubStore.matchRule(rules, "com.shop.app", "promo alert"))
    }

    @Test
    fun formatsOpenWifiQrPayload() {
        val open = WifiNetworkEntry("CafeWiFi", null, "Open")
        assertEquals("WIFI:T:nopass;S:CafeWiFi;P:;;", open.toQrPayload())
    }
}
