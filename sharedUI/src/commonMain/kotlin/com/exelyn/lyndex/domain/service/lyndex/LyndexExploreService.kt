package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Account
import com.exelyn.lyndex.domain.model.Camera
import com.exelyn.lyndex.domain.model.Category
import com.exelyn.lyndex.domain.model.Country
import com.exelyn.lyndex.domain.model.Film
import com.exelyn.lyndex.domain.model.Lens
import com.exelyn.lyndex.domain.model.License
import com.exelyn.lyndex.domain.model.PagePaginatedResponse
import com.exelyn.lyndex.domain.model.PaginatedResponse
import com.exelyn.lyndex.domain.model.Place
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.model.PostsForPlace
import com.exelyn.lyndex.domain.model.RelatedHashtag
import com.exelyn.lyndex.domain.model.Search
import com.exelyn.lyndex.domain.model.Tag
import com.exelyn.lyndex.domain.service.general.ExploreService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.lyn.LynCodec
import com.exelyn.lyndex.ui.composables.explore.trending.TrendingRange
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Inject
@SingleIn(AppScope::class)
class LyndexExploreService(
    private val api: LyndexApi
) : ExploreService {

    override fun getTrendingAccounts(
        range: TrendingRange, maxId: String?
    ): Flow<Resource<PaginatedResponse<Account>>> = flowResult {
        val profiles = api.get<List<LyndexProfileDto>>(
            "/profiles",
            mapOf(
                "select" to "*",
                "order" to "follower_count.desc",
                "limit" to "30"
            )
        )
        PaginatedResponse(profiles.map { it.toAccount() })
    }

    override fun getTrendingPosts(
        range: TrendingRange, maxId: String?
    ): Flow<Resource<PaginatedResponse<Post>>> = explorePosts()

    override fun search(
        searchText: String, type: String?, limit: Int, includePosts: Boolean
    ): Flow<Resource<Search>> = flowResult {
        val element = api.rpc(
            "search_users",
            buildJsonObject {
                put("p_query", searchText)
            }
        )
        val profiles = api.json.decodeFromJsonElement<List<LyndexProfileDto>>(element)
        val posts = if (searchText.isBlank()) emptyList() else api.get<List<LyndexPostDto>>(
            "/posts",
            mapOf(
                "select" to "id,caption,visibility,like_count,comment_count,sensitive,comments_disabled,created_at,author:profiles!posts_author_id_fkey(id,username,display_name,avatar_url),media:post_media(id,url,alt_text,width,height,position)",
                "caption" to "ilike.*${searchText.trim().replace("*", "").replace("%", "")}*",
                "visibility" to "eq.public",
                "order" to "created_at.desc",
                "limit" to limit.toString()
            )
        ).map { it.toPost() }.let { api.enrichPosts(it) }
        Search(
            accounts = profiles.map { it.toAccount() },
            posts = posts,
            tags = tagsFromPosts(posts)
        )
    }

    override fun searchLocations(
        searchText: String, countryCode: String?
    ): Flow<Resource<List<Place>>> = flowOfSuccess(emptyList())

    override fun getPostsForPlace(id: String, slug: String): Flow<Resource<PostsForPlace>> =
        flowOfError("Places are not part of Lyndex")

    override fun getAllCountries(): Flow<Resource<List<Country>>> = flowOfSuccess(emptyList())

    override fun getTrendingHashtags(
        range: TrendingRange, maxId: String?
    ): Flow<Resource<PaginatedResponse<Tag>>> = flowResult {
        val rows = api.get<List<LyndexCaptionRow>>(
            "/posts",
            mapOf(
                "select" to "caption",
                "visibility" to "eq.public",
                "order" to "created_at.desc",
                "limit" to "200"
            )
        )
        val tags = rows.flatMap { LynCodec.extractHashtags(it.caption) }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(20)
            .map { (name, count) ->
                Tag(
                    id = "tag:$name",
                    name = name,
                    url = "",
                    following = false,
                    postsCount = count,
                    hashtag = name
                )
            }
        PaginatedResponse(tags)
    }

    override fun getFollowedHashtags(): Flow<Resource<List<Tag>>> = flowOfSuccess(emptyList())

    override fun getRelatedHashtags(hashtag: String): Flow<Resource<List<RelatedHashtag>>> =
        flowOfSuccess(emptyList())

    override fun getHashtag(hashtag: String): Flow<Resource<Tag>> = flowOfSuccess(
        Tag(
            id = hashtag,
            name = hashtag,
            url = "",
            following = false,
            postsCount = 0,
            hashtag = hashtag
        )
    )

    override fun followHashtag(tagId: String): Flow<Resource<Tag>> = flowOfSuccess(
        Tag(id = tagId, name = tagId, url = "", following = true, postsCount = 0, hashtag = tagId)
    )

    override fun unfollowHashtag(tagId: String): Flow<Resource<Unit>> = flowOfSuccess(Unit)

    override fun getEditorsChoicePosts(
        maxId: String?
    ): Flow<Resource<PaginatedResponse<Post>>> = explorePosts()

    override fun getEditorsChoiceAccounts(
        maxId: String?
    ): Flow<Resource<PaginatedResponse<Account>>> = getTrendingAccounts(TrendingRange.DAILY, maxId)

    override fun getCategories(): Flow<Resource<List<Category>>> = flowOfSuccess(emptyList())

    override fun getCameras(page: Int, size: Int): Flow<Resource<PagePaginatedResponse<Camera>>> =
        flowOfSuccess(PagePaginatedResponse(emptyList(), page, size, 0))

    override fun getLenses(page: Int, size: Int): Flow<Resource<PagePaginatedResponse<Lens>>> =
        flowOfSuccess(PagePaginatedResponse(emptyList(), page, size, 0))

    override fun getFilms(page: Int, size: Int): Flow<Resource<PagePaginatedResponse<Film>>> =
        flowOfSuccess(PagePaginatedResponse(emptyList(), page, size, 0))

    override fun getLicenses(): Flow<Resource<List<License>>> = flowOfSuccess(emptyList())

    private fun explorePosts(): Flow<Resource<PaginatedResponse<Post>>> = flowResult {
        val element = api.rpc("get_explore", buildJsonObject { put("p_limit", 30) })
        val posts = api.json.decodeFromJsonElement<List<LyndexPostDto>>(element)
        PaginatedResponse(api.enrichPosts(posts.map { it.toPost() }))
    }

    private fun <T> flowResult(block: suspend () -> T): Flow<Resource<T>> = flow {
        emit(Resource.Loading())
        try {
            emit(Resource.Success(block()))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Lyndex request failed"))
        }
    }

    private fun <T> flowOfSuccess(value: T): Flow<Resource<T>> = flow {
        emit(Resource.Success(value))
    }

    private fun <T> flowOfError(message: String): Flow<Resource<T>> = flow {
        emit(Resource.Error(message))
    }

    private fun tagsFromPosts(posts: List<Post>): List<Tag> =
        posts.flatMap { post -> LynCodec.extractHashtags(post.content) }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(12)
            .map { (name, count) ->
                Tag(
                    id = "tag:$name",
                    name = name,
                    url = "",
                    following = false,
                    postsCount = count,
                    hashtag = name
                )
            }

    @Serializable
    private data class LyndexCaptionRow(val caption: String = "")
}
