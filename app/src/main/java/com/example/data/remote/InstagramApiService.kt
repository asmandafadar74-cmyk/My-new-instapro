package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class InstagramProfile(
    @Json(name = "id") val id: String,
    @Json(name = "username") val username: String,
    @Json(name = "name") val name: String? = null,
    @Json(name = "account_type") val accountType: String? = null,
    @Json(name = "media_count") val mediaCount: Int? = null,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class InstagramMediaResponse(
    @Json(name = "data") val data: List<InstagramMediaItem> = emptyList(),
    @Json(name = "paging") val paging: InstagramPaging? = null
)

@JsonClass(generateAdapter = true)
data class InstagramPaging(
    @Json(name = "cursors") val cursors: InstagramCursors? = null,
    @Json(name = "next") val next: String? = null
)

@JsonClass(generateAdapter = true)
data class InstagramCursors(
    @Json(name = "before") val before: String? = null,
    @Json(name = "after") val after: String? = null
)

@JsonClass(generateAdapter = true)
data class InstagramChildrenWrapper(
    @Json(name = "data") val data: List<InstagramChildItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class InstagramChildItem(
    @Json(name = "id") val id: String,
    @Json(name = "media_type") val mediaType: String,
    @Json(name = "media_url") val mediaUrl: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class InstagramMediaItem(
    @Json(name = "id") val id: String,
    @Json(name = "caption") val caption: String? = null,
    @Json(name = "media_type") val mediaType: String,
    @Json(name = "media_url") val mediaUrl: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "permalink") val permalink: String? = null,
    @Json(name = "timestamp") val timestamp: String? = null,
    @Json(name = "children") val children: InstagramChildrenWrapper? = null
) {
    val isVideo: Boolean get() = mediaType.equals("VIDEO", ignoreCase = true)
    val isCarousel: Boolean get() = mediaType.equals("CAROUSEL_ALBUM", ignoreCase = true)
    val displayThumbnail: String? get() = if (isVideo) thumbnailUrl ?: mediaUrl else mediaUrl ?: thumbnailUrl
}

@JsonClass(generateAdapter = true)
data class TokenExchangeResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "user_id") val userId: String? = null
)

/**
 * Official Instagram Graph API interface (Instagram API with Instagram Login).
 * Only fetches authorized user profile and media granted by the user's OAuth scope.
 */
interface InstagramApiService {

    @GET("me")
    suspend fun getProfile(
        @Query("fields") fields: String = "id,username,name,account_type,media_count,profile_picture_url",
        @Query("access_token") accessToken: String
    ): InstagramProfile

    @GET("me/media")
    suspend fun getUserMedia(
        @Query("fields") fields: String = "id,caption,media_type,media_url,thumbnail_url,permalink,timestamp,children{id,media_type,media_url,thumbnail_url}",
        @Query("limit") limit: Int = 25,
        @Query("after") after: String? = null,
        @Query("access_token") accessToken: String
    ): InstagramMediaResponse

    companion object {
        const val BASE_URL = "https://graph.instagram.com/"
    }
}
