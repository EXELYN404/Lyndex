package com.exelyn.lyndex.ui.composables.profile.own_profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.exelyn.lyndex.domain.service.general.BackendType
import com.exelyn.lyndex.ui.composables.widgets.ButtonRowElement
import com.exelyn.lyndex.ui.navigation.AppNavigator
import com.exelyn.lyndex.ui.navigation.Destination
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.stringResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.about_lyndex
import lyndex.app.generated.resources.about_x
import lyndex.app.generated.resources.blocked
import lyndex.app.generated.resources.blocked_accounts
import lyndex.app.generated.resources.bookmark
import lyndex.app.generated.resources.bookmarked_posts
import lyndex.app.generated.resources.followed_hashtags
import lyndex.app.generated.resources.hash
import lyndex.app.generated.resources.heart
import lyndex.app.generated.resources.liked_posts
import lyndex.app.generated.resources.muted
import lyndex.app.generated.resources.muted_accounts
import lyndex.app.generated.resources.pixelfed_logo
import lyndex.app.generated.resources.settings
import lyndex.app.generated.resources.vernissage_logo

@Composable
fun ModalBottomSheetContent(
    navController: AppNavigator,
    instanceDomain: String,
    appIcon: DrawableResource,
    backendType: BackendType,
    closeBottomSheet: () -> Unit,
    openPreferencesDrawer: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(state = rememberScrollState())
            .padding(bottom = 12.dp)
    ) {

        ButtonRowElement(
            icon = Res.drawable.settings, text = stringResource(Res.string.settings), onClick = {
                closeBottomSheet()
                openPreferencesDrawer()
            })

        HorizontalDivider(Modifier.padding(12.dp))

        ButtonRowElement(
            icon = Res.drawable.heart, text = stringResource(Res.string.liked_posts), onClick = {
                closeBottomSheet()
                navController.navigate(Destination.LikedPosts)
            })

        ButtonRowElement(
            icon = Res.drawable.bookmark,
            text = stringResource(Res.string.bookmarked_posts),
            onClick = {
                closeBottomSheet()
                navController.navigate(Destination.BookmarkedPosts)
            })

        ButtonRowElement(
            icon = Res.drawable.hash,
            text = stringResource(Res.string.followed_hashtags),
            onClick = {
                closeBottomSheet()
                navController.navigate(Destination.FollowedHashtags)
            })

        ButtonRowElement(
            icon = Res.drawable.muted, text = stringResource(Res.string.muted_accounts), onClick = {
                closeBottomSheet()
                navController.navigate(Destination.MutedAccounts)
            })

        ButtonRowElement(
            icon = Res.drawable.blocked,
            text = stringResource(Res.string.blocked_accounts),
            onClick = {
                closeBottomSheet()
                navController.navigate(Destination.BlockedAccounts)
            })

        HorizontalDivider(Modifier.padding(12.dp))

        ButtonRowElement(
            image = if (backendType == BackendType.PIXELFED) imageResource(Res.drawable.pixelfed_logo) else imageResource(
                Res.drawable.vernissage_logo
            ),
            roundedImage = false,
            text = stringResource(Res.string.about_x, instanceDomain),
            onClick = {
                closeBottomSheet()
                navController.navigate(Destination.AboutInstance)
            })

        ButtonRowElement(
            image = imageResource(appIcon),
            text = stringResource(Res.string.about_lyndex),
            onClick = {
                closeBottomSheet()
                navController.navigate(Destination.AboutLyndex)
            })

    }
}