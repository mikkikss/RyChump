package dev.yzewe.rynet.data

import dev.yzewe.rynet.core.Native
import dev.yzewe.rynet.tr
import org.json.JSONArray
import org.json.JSONObject

object ChainConfigBuilder {
    sealed class Result {
        data class Ok(
            val configJson: String,
            val profileName: String,
            val userRules: String,
            val chainServer: Selection,
            val chainProfile: Profile?
        ) : Result()

        data class Error(val reason: String) : Result()

        data object None : Result()
    }

    private val UNSUPPORTED_EXIT_PROTOCOLS = setOf(
        "hysteria",
        "hysteria2",
        "tuic",
        "wireguard",
        "amneziawg",
        "awg"
    )

    fun isUnsupportedExitProtocol(protocol: String): Boolean = protocol.trim().lowercase() in UNSUPPORTED_EXIT_PROTOCOLS

    fun extractOutboundJson(body: String, remarks: String): JSONObject? {
        val nativeJson = runCatching {
            val details = Native.details(body, remarks)
            JSONObject(details).optString("json").takeIf { it.isNotBlank() }?.let(::JSONObject)
        }.getOrNull()
        if (nativeJson != null) return nativeJson
        return extractFromXrayJson(body, remarks)?.first
    }

    fun extractAuxOutbounds(body: String, remarks: String, startTag: String): List<JSONObject> {
        val configObj = findXrayConfigObject(body, remarks) ?: return emptyList()
        val outbounds = configObj.optJSONArray("outbounds") ?: return emptyList()
        val byTag = HashMap<String, JSONObject>()
        for (i in 0 until outbounds.length()) {
            val ob = outbounds.optJSONObject(i) ?: continue
            val tag = ob.optString("tag")
            if (tag.isNotEmpty()) byTag[tag] = ob
        }
        val collected = mutableListOf<JSONObject>()
        val visited = HashSet<String>()
        var cursor: String? = startTag
        while (!cursor.isNullOrEmpty() && visited.add(cursor)) {
            val ob = byTag[cursor] ?: break
            val proto = ob.optString("protocol").lowercase()
            if (proto == "blackhole") break
            val copy = JSONObject(ob.toString())
            val origTag = copy.optString("tag")
            copy.put("tag", "wl-hop-$origTag")
            val next = copy.optJSONObject("streamSettings")
                ?.optJSONObject("sockopt")
                ?.optString("dialerProxy")
                ?.takeIf { it.isNotEmpty() }
            if (next != null) {
                if (next in byTag && next !in visited) {
                    copy.optJSONObject("streamSettings")
                        ?.optJSONObject("sockopt")
                        ?.put("dialerProxy", "wl-hop-$next")
                } else {
                    copy.optJSONObject("streamSettings")
                        ?.optJSONObject("sockopt")
                        ?.remove("dialerProxy")
                }
            }
            collected += copy
            cursor = next
        }
        return collected
    }

    fun composeXrayConfig(
        wlOutbound: JSONObject,
        ruOutbound: JSONObject,
        wlAuxOutbounds: List<JSONObject> = emptyList(),
        profileName: String = WhitelistBypass.CHAIN_PROFILE
    ): Result {
        val ruProto = ruOutbound.optString("protocol")
        if (isUnsupportedExitProtocol(ruProto)) {
            return Result.Error(
                tr(
                    "Hysteria 2 / UDP нельзя использовать как второй узел цепочки — выберите TCP-сервер",
                    "Hysteria 2 / UDP cannot be used as the chain exit — pick a TCP server"
                )
            )
        }
        val ru = JSONObject(ruOutbound.toString())
        val wl = JSONObject(wlOutbound.toString())
        val wlEntryTag = "wl-entry"

        ru.put("tag", "proxy")
        val ruStream = ru.optJSONObject("streamSettings") ?: JSONObject().also { ru.put("streamSettings", it) }
        val ruSockopt = ruStream.optJSONObject("sockopt") ?: JSONObject().also { ruStream.put("sockopt", it) }
        ruSockopt.put("dialerProxy", wlEntryTag)

        wl.put("tag", wlEntryTag)
        val wlSockopt = wl.optJSONObject("streamSettings")?.optJSONObject("sockopt")
        val wlDialer = wlSockopt?.optString("dialerProxy").orEmpty()
        val auxCopies = wlAuxOutbounds.map { JSONObject(it.toString()) }
        val auxTags = auxCopies.map { it.optString("tag") }.toSet()
        if (wlDialer.isNotEmpty()) {
            val mapped = "wl-hop-$wlDialer"
            if (mapped in auxTags) {
                wlSockopt?.put("dialerProxy", mapped)
            } else {
                wlSockopt?.remove("dialerProxy")
            }
        }

        val outbounds = JSONArray()
            .put(ru)
            .put(wl)
        for (aux in auxCopies) outbounds.put(aux)
        outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
        outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole"))

        val configJson = JSONObject()
            .put("remarks", profileName)
            .put("outbounds", outbounds)
            .toString()

        return Result.Ok(
            configJson = configJson,
            profileName = profileName,
            userRules = "",
            chainServer = Selection("", ""),
            chainProfile = null
        )
    }

    private fun extractFromXrayJson(body: String, remarks: String): Pair<JSONObject, List<JSONObject>>? {
        val obj = findXrayConfigObject(body, remarks) ?: return null
        val outbounds = obj.optJSONArray("outbounds") ?: return null
        val memberTag = Profile.parentOf(remarks)?.let { remarks.substringAfter(Profile.MEMBER_SEP) }
        var main: JSONObject? = null
        for (i in 0 until outbounds.length()) {
            val ob = outbounds.optJSONObject(i) ?: continue
            val tag = ob.optString("tag")
            val proto = ob.optString("protocol").lowercase()
            if (memberTag != null && tag == memberTag) {
                main = ob
                break
            }
            if (main == null && proto !in setOf("", "freedom", "blackhole", "dns", "loopback")) {
                main = ob
            }
        }
        return main?.let { it to extractAuxOutbounds(body, remarks, it.optJSONObject("streamSettings")?.optJSONObject("sockopt")?.optString("dialerProxy").orEmpty()) }
    }

    private fun findXrayConfigObject(body: String, remarks: String): JSONObject? {
        val t = body.trim()
        if (!t.startsWith("{") && !t.startsWith("[")) return null
        val list = runCatching {
            if (t.startsWith("[")) {
                val arr = JSONArray(t)
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            } else {
                listOf(JSONObject(t))
            }
        }.getOrNull() ?: return null
        val parentRemarks = Profile.parentOf(remarks)
        return list.firstOrNull { it.optString("remarks") == remarks }
            ?: parentRemarks?.let { p -> list.firstOrNull { it.optString("remarks") == p } }
            ?: list.takeIf { it.size == 1 }?.firstOrNull()
    }
}
