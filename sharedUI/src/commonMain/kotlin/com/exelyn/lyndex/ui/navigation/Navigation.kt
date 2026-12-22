package com.exelyn.lyndex.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.Dialog
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.exelyn.lyndex.EdgeToEdgeDialogProperties
import com.exelyn.lyndex.ui.composables.HomeComposable
import com.exelyn.lyndex.ui.composables.collection.CollectionComposable
import com.exelyn.lyndex.ui.composables.direct_messages.chat.ChatComposable
import com.exelyn.lyndex.ui.composables.direct_messages.conversations.ConversationsComposable
import com.exelyn.lyndex.ui.composables.edit_profile.EditProfileComposable
import com.exelyn.lyndex.ui.composables.explore.ExploreComposable
import com.exelyn.lyndex.ui.composables.followers.FollowersMainComposable
import com.exelyn.lyndex.ui.composables.mention.MentionComposable
import com.exelyn.lyndex.ui.composables.notifications.NotificationsComposable
import com.exelyn.lyndex.ui.composables.places.PlaceComposable
import com.exelyn.lyndex.ui.composables.post_editor.PostEditorComposable
import com.exelyn.lyndex.ui.composables.post_editor.PostEditorViewModel
import com.exelyn.lyndex.ui.composables.profile.other_profile.OtherProfileComposable
import com.exelyn.lyndex.ui.composables.profile.own_profile.OwnProfileComposable
import com.exelyn.lyndex.ui.composables.session.LoginComposable
import com.exelyn.lyndex.ui.composables.settings.about_instance.AboutInstanceComposable
import com.exelyn.lyndex.ui.composables.settings.about_lyndex.AboutLyndexComposable
import com.exelyn.lyndex.ui.composables.settings.blocked_accounts.BlockedAccountsComposable
import com.exelyn.lyndex.ui.composables.settings.bookmarked_posts.BookmarkedPostsComposable
import com.exelyn.lyndex.ui.composables.settings.followed_hashtags.FollowedHashtagsComposable
import com.exelyn.lyndex.ui.composables.settings.icon_selection.IconSelectionComposable
import com.exelyn.lyndex.ui.composables.settings.liked_posts.LikedPostsComposable
import com.exelyn.lyndex.ui.composables.settings.muted_accounts.MutedAccountsComposable
import com.exelyn.lyndex.ui.composables.settings.notification_settings.NotificationSettingsComposable
import com.exelyn.lyndex.ui.composables.single_post.SinglePostComposable
import com.exelyn.lyndex.ui.composables.timelines.hashtag_timeline.HashtagTimelineComposable
import com.exelyn.lyndex.ui.composables.timelines.parametric_timeline_screens.CameraTimelineComposable
import com.exelyn.lyndex.ui.composables.timelines.parametric_timeline_screens.CategoryTimelineComposable
import com.exelyn.lyndex.ui.composables.timelines.parametric_timeline_screens.FilmTimelineComposable
import com.exelyn.lyndex.ui.composables.timelines.parametric_timeline_screens.LensTimelineComposable
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.toKmpUri
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.serialization.Serializable

@Serializable
sealed interface Destination : NavKey {
    @Serializable
    data class Hashtag(val hashtag: String) : Destination

    @Serializable
    data class HashtagTimeline(val hashtag: String) : Destination

    @Serializable
    data class CameraTimeline(val camera: String) : Destination

    @Serializable
    data class CategoryTimeline(val category: String) : Destination

    @Serializable
    data class LensTimeline(val lens: String) : Destination

    @Serializable
    data class FilmTimeline(val film: String) : Destination


    @Serializable
    data class Post(
        val id: String, val refresh: Boolean = false, val openReplies: Boolean = false
    ) : Destination

    @Serializable
    data class EditPost(val id: String) : Destination

    @Serializable
    data class Collection(val id: String) : Destination

    @Serializable
    data class Followers(val userId: String, val username: String, val isFollowers: Boolean) :
        Destination

    @Serializable
    data object Conversations : Destination

    @Serializable
    data class Chat(
        val conversationId: String? = null,
        val accountId: String? = null
    ) : Destination

    @Serializable
    data class Mention(val id: String) : Destination

    @Serializable
    data class Place(val id: String, val slug: String) : Destination

    @Serializable
    data object EditProfile : Destination

    @Serializable
    data object IconSelection : Destination

    @Serializable
    data object NotificationSettings : Destination

    @Serializable
    data object MutedAccounts : Destination

    @Serializable
    data object BlockedAccounts : Destination

    @Serializable
    data object LikedPosts : Destination

    @Serializable
    data object BookmarkedPosts : Destination

    @Serializable
    data object FollowedHashtags : Destination

    @Serializable
    data object AboutInstance : Destination

    @Serializable
    data object AboutLyndex : Destination
    @Serializable
    data class Profile(val userId: String?, val username: String?) : Destination

    @Serializable
    data class ProfileByUsername(val userName: String) : Destination

    @Serializable
    data object FirstLogin : Destination

    @Serializable
    data object NewLogin : Destination

    @Serializable
    data class Search(val page: Int = 0) : Destination

    @Serializable
    data object OwnProfile : Destination

    @Serializable
    data object Feeds : Destination

    @Serializable
    data class NewPost(val uris: List<String> = emptyList()) : Destination

    @Serializable
    data object Notifications : Destination

    @Serializable
    data object HomeTabFeeds : Destination

    @Serializable
    data object HomeTabSearch : Destination

    @Serializable
    data class HomeTabNewPost(val uris: List<String> = emptyList()) : Destination

    @Serializable
    data class HomeTabNotifications(val refresh: Boolean) : Destination {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other == null || this::class != other::class) return false
            return true
        }

        override fun hashCode(): Int {
            return HomeTabNotifications.hashCode()
        }
    }

    @Serializable
    data object HomeTabOwnProfile : Destination
}

internal fun appEntryProvider(
    navigator: AppNavigator,
    openPreferencesDrawer: () -> Unit,
    exitApp: () -> Unit
) = entryProvider<NavKey> {
    val noTransitionMetadata = metadata {
        put(NavDisplay.TransitionKey) { EnterTransition.None togetherWith ExitTransition.None }
        put(NavDisplay.PopTransitionKey) { EnterTransition.None togetherWith ExitTransition.None }
        put(NavDisplay.PredictivePopTransitionKey) { EnterTransition.None togetherWith ExitTransition.None }
    }

    entry<Destination.FirstLogin> {
        Dialog(onDismissRequest = exitApp, properties = EdgeToEdgeDialogProperties()) {
            LoginComposable(navController = navigator)
        }
    }

    entry<Destination.NewPost>(metadata = noTransitionMetadata) { args ->
        val imageUris: List<KmpUri> = args.uris.map { it.toKmpUri() }
        PostEditorComposable(navigator, imageUris)
    }

    entry<Destination.NewLogin>(
        metadata = DialogSceneStrategy.dialog(EdgeToEdgeDialogProperties())
    ) {
        LoginComposable(true, navigator)
    }

    entry<Destination.HomeTabFeeds>(metadata = noTransitionMetadata) {
        HomeComposable(navigator, openPreferencesDrawer)
    }

    entry<Destination.HomeTabSearch>(metadata = noTransitionMetadata) {
        ExploreComposable(navigator, 0)
    }

    entry<Destination.HomeTabNewPost>(metadata = noTransitionMetadata) { args ->
        val imageUris: List<KmpUri> = args.uris.map { it.toKmpUri() }
        PostEditorComposable(navigator, imageUris)
    }

    entry<Destination.HomeTabNotifications>(metadata = noTransitionMetadata) { args ->
        NotificationsComposable(navigator, refresh = args.refresh)
    }

    entry<Destination.HomeTabOwnProfile>(metadata = noTransitionMetadata) {
        OwnProfileComposable(navigator, openPreferencesDrawer)
    }

    entry<Destination.Feeds>(metadata = noTransitionMetadata) {
        HomeComposable(navigator, openPreferencesDrawer)
    }

    entry<Destination.Notifications>(metadata = noTransitionMetadata) {
        NotificationsComposable(navigator)
    }

    entry<Destination.HashtagTimeline> { args ->
        HashtagTimelineComposable(navigator, args.hashtag)
    }

    entry<Destination.CameraTimeline> { args ->
        CameraTimelineComposable(navigator, args.camera)
    }

    entry<Destination.CategoryTimeline> { args ->
        CategoryTimelineComposable(navigator, args.category)
    }

    entry<Destination.FilmTimeline> { args ->
        FilmTimelineComposable(navigator, args.film)
    }

    entry<Destination.LensTimeline> { args ->
        LensTimelineComposable(navigator, args.lens)
    }

    entry<Destination.Profile> { args ->
        OtherProfileComposable(navigator, userId = args.userId, username = args.username)
    }

    entry<Destination.ProfileByUsername> { args ->
        OtherProfileComposable(navigator, userId = null, username = args.userName)
    }

    entry<Destination.Hashtag> { args ->
        HashtagTimelineComposable(navigator, args.hashtag)
    }

    entry<Destination.EditProfile> {
        EditProfileComposable(navigator)
    }

    entry<Destination.IconSelection> {
        IconSelectionComposable(navigator)
    }

    entry<Destination.NotificationSettings> {
        NotificationSettingsComposable(navigator)
    }

    entry<Destination.EditPost> { args ->
        val viewModel: PostEditorViewModel =
            metroViewModel(key = "edit-post-${args.id}")

        LaunchedEffect(args.id) {
            viewModel.initForEdit(args.id)
        }

        PostEditorComposable(
            navController = navigator, uris = null, viewModel = viewModel
        )
    }

    entry<Destination.MutedAccounts> {
        MutedAccountsComposable(navigator)
    }

    entry<Destination.BlockedAccounts> {
        BlockedAccountsComposable(navigator)
    }

    entry<Destination.LikedPosts> {
        LikedPostsComposable(navigator)
    }

    entry<Destination.BookmarkedPosts> {
        BookmarkedPostsComposable(navigator)
    }

    entry<Destination.FollowedHashtags> {
        FollowedHashtagsComposable(navigator)
    }

    entry<Destination.AboutInstance> {
        AboutInstanceComposable(navigator)
    }

    entry<Destination.AboutLyndex> {
        AboutLyndexComposable(navigator)
    }
    entry<Destination.OwnProfile>(metadata = noTransitionMetadata) {
        OwnProfileComposable(navigator, openPreferencesDrawer)
    }

    entry<Destination.Followers> { args ->
        FollowersMainComposable(
            navigator,
            accountId = args.userId,
            username = args.username,
            isFollowers = args.isFollowers
        )
    }

    entry<Destination.Post> { args ->
        SinglePostComposable(navigator, postId = args.id, args.refresh, args.openReplies)
    }

    entry<Destination.Collection> { args ->
        CollectionComposable(navigator, collectionId = args.id)
    }

    entry<Destination.Search>(metadata = noTransitionMetadata) { args ->
        ExploreComposable(navigator, args.page)
    }

    entry<Destination.Conversations> {
        ConversationsComposable(navController = navigator)
    }

    entry<Destination.Chat> { args ->
        ChatComposable(
            navController = navigator,
            conversationId = args.conversationId,
            accountId = args.accountId
        )
    }

    entry<Destination.Mention> { args ->
        MentionComposable(navController = navigator, mentionId = args.id)
    }

    entry<Destination.Place> { args ->
        PlaceComposable(navController = navigator, placeId = args.id, slug = args.slug)
    }
}
