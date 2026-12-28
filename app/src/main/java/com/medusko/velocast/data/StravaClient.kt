package com.medusko.velocast.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class StravaAuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long,
    val athleteId: Long,
    val athleteName: String
)

data class StravaRouteSummary(
    val id: String,
    val name: String,
    val distanceMeters: Double,
    val elevationGainMeters: Double,
    val summaryPolyline: String
)

object StravaClient {

    const val REDIRECT_URI = "velocast://localhost/strava"

    fun authorizeUrl(clientId: String): String {
        val encodedRedirect = URLEncoder.encode(REDIRECT_URI, "UTF-8")
        return "https://www.strava.com/oauth/mobile/authorize" +
                "?client_id=${URLEncoder.encode(clientId.trim(), "UTF-8")}" +
                "&redirect_uri=$encodedRedirect" +
                "&response_type=code" +
                "&approval_prompt=auto" +
                "&scope=read,read_all"
    }

    fun exchangeCode(clientId: String, clientSecret: String, code: String): StravaAuthTokens {
        val body = httpPostForm(
            urlStr = "https://www.strava.com/oauth/token",
            params = mapOf(
                "client_id" to clientId.trim(),
                "client_secret" to clientSecret.trim(),
                "code" to code.trim(),
                "grant_type" to "authorization_code"
            )
        )
        return parseTokenResponse(JSONObject(body))
    }

    fun refreshToken(
        clientId: String,
        clientSecret: String,
        refreshToken: String,
        fallbackAthleteId: Long,
        fallbackAthleteName: String
    ): StravaAuthTokens {
        val body = httpPostForm(
            urlStr = "https://www.strava.com/oauth/token",
            params = mapOf(
                "client_id" to clientId.trim(),
                "client_secret" to clientSecret.trim(),
                "refresh_token" to refreshToken,
                "grant_type" to "refresh_token"
            )
        )
        return parseTokenResponse(JSONObject(body), fallbackAthleteId, fallbackAthleteName)
    }

    fun listRoutes(athleteId: Long, accessToken: String): List<StravaRouteSummary> {
        val url = "https://www.strava.com/api/v3/athletes/$athleteId/routes?page=1&per_page=50"
        val arr = JSONArray(httpGetBearer(url, accessToken))
        val out = mutableListOf<StravaRouteSummary>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val idStr = obj.optString("id_str", "").ifBlank { obj.optLong("id", 0L).toString() }
            val name = obj.optString("name", "Strava Route").ifBlank { "Strava Route" }
            val distance = obj.optDouble("distance", 0.0)
            val elevGain = obj.optDouble("elevation_gain", 0.0)
            val summaryPoly = obj.optJSONObject("map")?.optString("summary_polyline", "") ?: ""
            out.add(
                StravaRouteSummary(
                    id = idStr,
                    name = name,
                    distanceMeters = distance,
                    elevationGainMeters = elevGain,
                    summaryPolyline = summaryPoly
                )
            )
        }
        return out
    }

    fun routePolyline(routeId: String, accessToken: String): String {
        val url = "https://www.strava.com/api/v3/routes/$routeId"
        val obj = JSONObject(httpGetBearer(url, accessToken))
        val mapObj = obj.optJSONObject("map")
        val full = mapObj?.optString("polyline", "") ?: ""
        return full.ifBlank { mapObj?.optString("summary_polyline", "") ?: "" }
    }

    private fun parseTokenResponse(
        obj: JSONObject,
        fallbackAthleteId: Long = 0L,
        fallbackAthleteName: String = ""
    ): StravaAuthTokens {
        val access = obj.getString("access_token")
        val refresh = obj.getString("refresh_token")
        val expiresAt = obj.getLong("expires_at")
        val athlete = obj.optJSONObject("athlete")
        val athleteId = athlete?.optLong("id", fallbackAthleteId) ?: fallbackAthleteId
        val first = athlete?.optString("firstname", "")?.trim().orEmpty()
        val last = athlete?.optString("lastname", "")?.trim().orEmpty()
        val fullName = listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ")
            .ifBlank { fallbackAthleteName.ifBlank { "Strava Athlete" } }

        return StravaAuthTokens(
            accessToken = access,
            refreshToken = refresh,
            expiresAt = expiresAt,
            athleteId = athleteId,
            athleteName = fullName
        )
    }

    private fun httpGetBearer(urlStr: String, bearerToken: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Authorization", "Bearer $bearerToken")
            setRequestProperty("Accept", "application/json")
        }
        return readResponse(conn)
    }

    private fun httpPostForm(urlStr: String, params: Map<String, String>): String {
        val encoded = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(encoded) }
        return readResponse(conn)
    }

    private fun readResponse(conn: HttpURLConnection): String {
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = if (stream != null) {
                BufferedReader(InputStreamReader(stream)).use { it.readText() }
            } else {
                ""
            }
            if (code !in 200..299) {
                throw IOException("HTTP $code: $body")
            }
            body
        } finally {
            conn.disconnect()
        }
    }
}
