package com.example.data.remote

import com.example.data.model.FeeStatus
import com.example.data.model.UserSubmission
import com.example.data.model.WheelchairStatus
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface OverpassApiService {
    @FormUrlEncoded
    @POST
    suspend fun queryToilets(
        @Url endpoint: String,
        @Field("data") query: String
    ): OverpassResponse
}

interface NominatimApiService {
    @GET("search")
    suspend fun searchPlaces(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("limit") limit: Int = 6,
        @Query("addressdetails") addressDetails: Int = 0
    ): List<NominatimResult>
}

object OsmChangesetXmlBuilder {
    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    fun buildChangesetXml(comment: String): String {
        return """
            |<osm>
            |  <changeset>
            |    <tag k="created_by" v="WCBul-Android/2.0"/>
            |    <tag k="comment" v="${escapeXml(comment)}"/>
            |  </changeset>
            |</osm>
        """.trimMargin()
    }

    fun buildNodeXml(submission: UserSubmission, changesetId: String): String {
        val tags = mutableListOf<Pair<String, String>>()
        tags += "amenity" to "toilets"
        tags += "name" to submission.name
        when (submission.feeStatus) {
            FeeStatus.FREE -> tags += "fee" to "no"
            FeeStatus.PAID -> {
                tags += "fee" to "yes"
                submission.chargeText?.takeIf { it.isNotBlank() }?.let { tags += "charge" to it }
            }
            FeeStatus.UNKNOWN -> Unit
        }
        when (submission.wheelchair) {
            WheelchairStatus.YES -> tags += "wheelchair" to "yes"
            WheelchairStatus.LIMITED -> tags += "wheelchair" to "limited"
            WheelchairStatus.NO -> tags += "wheelchair" to "no"
            WheelchairStatus.UNKNOWN -> Unit
        }
        if (submission.changingTable) tags += "changing_table" to "yes"
        if (submission.isOpen247) tags += "opening_hours" to "24/7"
        if (submission.hasBidet) tags += "bidet" to "yes"
        if (submission.notes.isNotBlank()) tags += "note" to submission.notes
        tags += "source" to "WCBul community submission"

        val tagsXml = tags.joinToString("\n") { (k, v) ->
            """    <tag k="${escapeXml(k)}" v="${escapeXml(v)}"/>"""
        }
        return """
            |<osm>
            |  <node changeset="${escapeXml(changesetId)}" lat="${submission.latitude}" lon="${submission.longitude}">
            |$tagsXml
            |  </node>
            |</osm>
        """.trimMargin()
    }
}

class OverpassQueryException(
    val userMessageTr: String,
    val httpCode: Int? = null,
    cause: Throwable? = null
) : Exception(userMessageTr, cause)

object OsmNetworkClient {
    const val OVERPASS_PRIMARY = "https://overpass-api.de/api/interpreter"
    const val OVERPASS_FALLBACK_FR = "https://overpass.openstreetmap.fr/api/interpreter"
    const val OVERPASS_FALLBACK_KUMI = "https://overpass.kumi.systems/api/interpreter"
    const val OVERPASS_FALLBACK_LZ4 = "https://lz4.overpass-api.de/api/interpreter"
    val OVERPASS_ENDPOINTS = listOf(
        OVERPASS_FALLBACK_FR,
        OVERPASS_PRIMARY,
        OVERPASS_FALLBACK_KUMI,
        OVERPASS_FALLBACK_LZ4
    )
    const val USER_AGENT = "WCBul-Android/5.4.2 (Universal Restroom Finder)"
    private const val NOMINATIM_BASE = "https://nominatim.openstreetmap.org/"
    private const val OSM_API_V06 = "https://api.openstreetmap.org/api/0.6"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(70, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .header("Accept-Language", "tr,en;q=0.8")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val overpassApi: OverpassApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://overpass-api.de/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OverpassApiService::class.java)
    }

    val nominatimApi: NominatimApiService by lazy {
        Retrofit.Builder()
            .baseUrl(NOMINATIM_BASE)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NominatimApiService::class.java)
    }

    /**
     * Submits an approved restroom node directly to OpenStreetMap API v0.6 using
     * an admin-supplied OAuth2 Bearer token (never hardcoded in source).
     */
    fun uploadNodeToOsm(
        submission: UserSubmission,
        bearerToken: String
    ): Result<String> {
        val trimmedToken = bearerToken.trim()
        if (trimmedToken.isEmpty()) {
            return Result.failure(IllegalArgumentException("OSM OAuth token gerekli."))
        }
        val xmlMedia = "text/xml; charset=utf-8".toMediaType()
        return try {
            val csBody = OsmChangesetXmlBuilder
                .buildChangesetXml("WCBul: ${submission.name} tuvalet eklendi")
                .toRequestBody(xmlMedia)
            val csReq = Request.Builder()
                .url("$OSM_API_V06/changeset/create")
                .header("Authorization", "Bearer $trimmedToken")
                .put(csBody)
                .build()
            val changesetId = okHttpClient.newCall(csReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("OSM Changeset hatası (${resp.code})"))
                }
                resp.body?.string()?.trim().orEmpty()
            }
            if (changesetId.isEmpty()) {
                return Result.failure(IllegalStateException("OSM Changeset ID alınamadı"))
            }

            val nodeBody = OsmChangesetXmlBuilder
                .buildNodeXml(submission, changesetId)
                .toRequestBody(xmlMedia)
            val nodeReq = Request.Builder()
                .url("$OSM_API_V06/node/create")
                .header("Authorization", "Bearer $trimmedToken")
                .put(nodeBody)
                .build()
            val nodeId = okHttpClient.newCall(nodeReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("OSM Node ekleme hatası (${resp.code})"))
                }
                resp.body?.string()?.trim().orEmpty()
            }

            val closeReq = Request.Builder()
                .url("$OSM_API_V06/changeset/$changesetId/close")
                .header("Authorization", "Bearer $trimmedToken")
                .put("".toRequestBody(null))
                .build()
            okHttpClient.newCall(closeReq).execute().close()

            Result.success("$changesetId (node/$nodeId)")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
