package com.exelyn.lyndex.ui.composables.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.exelyn.lyndex.LocalSnackbarPresenter
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.domain.service.platform.PlatformFeatures
import com.exelyn.lyndex.ui.composables.profile.other_profile.BlockAccountAlert
import com.exelyn.lyndex.ui.composables.settings.muted_accounts.MuteAccountAlert
import com.exelyn.lyndex.ui.composables.widgets.ButtonRowElement
import com.exelyn.lyndex.ui.navigation.AppNavigator
import com.exelyn.lyndex.ui.navigation.Destination
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.audience_public
import lyndex.app.generated.resources.block_this_profile
import lyndex.app.generated.resources.blocked
import lyndex.app.generated.resources.delete_this_post
import lyndex.app.generated.resources.download
import lyndex.app.generated.resources.download_image
import lyndex.app.generated.resources.edit
import lyndex.app.generated.resources.edit_post
import lyndex.app.generated.resources.eye
import lyndex.app.generated.resources.followers_only
import lyndex.app.generated.resources.mute_this_profile
import lyndex.app.generated.resources.muted
import lyndex.app.generated.resources.open
import lyndex.app.generated.resources.open_in_browser
import lyndex.app.generated.resources.pin
import lyndex.app.generated.resources.pin_post
import lyndex.app.generated.resources.pinning
import lyndex.app.generated.resources.report_this_post
import lyndex.app.generated.resources.share
import lyndex.app.generated.resources.share_this_post
import lyndex.app.generated.resources.trash
import lyndex.app.generated.resources.unlisted
import lyndex.app.generated.resources.unpin
import lyndex.app.generated.resources.unpin_post
import lyndex.app.generated.resources.unpinning
import lyndex.app.generated.resources.visibility_x
import lyndex.app.generated.resources.warning

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShareBottomSheet(
    url: String,
    minePost: Boolean,
    viewModel: PostViewModel,
    post: Post,
    currentMediaAttachmentNumber: Int,
    navController: AppNavigator,
    closeBottomSheet: () -> Unit,
    updatePost: (post: Post) -> Unit
) {

    var humanReadableVisibility by remember {
        mutableStateOf("")
    }

    var isReportDialogOpen by remember { mutableStateOf(false) }
    var showMuteAlert by remember { mutableStateOf(false) }
    var showBlockAlert by remember { mutableStateOf(false) }

    val mediaAttachment: MediaAttachment? = viewModel.post?.mediaAttachments?.let { attachments ->
        if (attachments.isNotEmpty() && currentMediaAttachmentNumber in attachments.indices) {
            attachments[currentMediaAttachmentNumber]
        } else {
            null
        }
    }

    LaunchedEffect(Unit) {
        humanReadableVisibility = when (post.visibility) {
            Visibility.PUBLIC -> getString(Res.string.audience_public)
            Visibility.UNLISTED -> getString(Res.string.unlisted)
            Visibility.PRIVATE -> getString(Res.string.followers_only)
            else -> ""
        }
    }


    Column(
        modifier = Modifier.padding(bottom = 32.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.eye),
                contentDescription = "",
                Modifier.padding(start = 18.dp, top = 12.dp, bottom = 12.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(text = stringResource(Res.string.visibility_x, humanReadableVisibility))
        }

        HorizontalDivider(Modifier.padding(12.dp))

        ButtonRowElement(
            icon = Res.drawable.open, text = stringResource(
                Res.string.open_in_browser
            ), onClick = {
                viewModel.openUrl(url)
                closeBottomSheet()
            })

        ButtonRowElement(
            icon = Res.drawable.share,
            text = stringResource(Res.string.share_this_post),
            onClick = {
                viewModel.shareText(url)
                closeBottomSheet()
            })

        if (PlatformFeatures.downloadToGallery && mediaAttachment?.url != null) {
            val snackbarPresenter = LocalSnackbarPresenter.current
            ButtonRowElement(
                icon = Res.drawable.download,
                text = stringResource(Res.string.download_image),
                onClick = {
                    viewModel.saveImage(mediaAttachment.url)
                    snackbarPresenter("Image saved to the gallery")
                    closeBottomSheet()
                })
        }

        if (minePost) {
            HorizontalDivider(Modifier.padding(12.dp))

            if (viewModel.isPinningLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Box(modifier = Modifier.padding(start = 18.dp, top = 12.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(text = stringResource(if (post.pinned) {Res.string.unpinning} else {Res.string.pinning}))
                    }
                }
            } else if (!post.pinned) {
                ButtonRowElement(
                    icon = Res.drawable.pin,
                    text = stringResource(Res.string.pin_post),
                    onClick = {
                        viewModel.pinPost(post.id, updatePost)
                    })
            } else {
                ButtonRowElement(
                    icon = Res.drawable.unpin,
                    text = stringResource(Res.string.unpin_post),
                    onClick = {
                        viewModel.unpinPost(post.id, updatePost)
                    }
                )
            }

            ButtonRowElement(
                icon = Res.drawable.edit, text = stringResource(Res.string.edit_post), onClick = {
                    navController.navigate(Destination.EditPost(post.id))
                })

            ButtonRowElement(
                icon = Res.drawable.trash,
                text = stringResource(Res.string.delete_this_post),
                onClick = {
                    viewModel.deleteDialog = post.id
                },
                color = MaterialTheme.colorScheme.error
            )
        } else {
            HorizontalDivider(Modifier.padding(12.dp))

            val relationship = viewModel.relationshipState.accountRelationship

            if (relationship == null || relationship.muted == true || relationship.mutedNotifications == true || relationship.mutedStatuses == true || relationship.mutedReblogs == true) {
                ButtonRowElement(
                    icon = Res.drawable.muted, text = stringResource(
                        Res.string.mute_this_profile
                    ), onClick = {
                        showMuteAlert = true
                    }, color = MaterialTheme.colorScheme.error
                )
            }
            if (relationship == null || !relationship.blocked) {
                ButtonRowElement(
                    icon = Res.drawable.blocked, text = stringResource(
                        Res.string.block_this_profile
                    ), onClick = {
                        showBlockAlert = true
                    }, color = MaterialTheme.colorScheme.error
                )
            }



            ButtonRowElement(
                icon = Res.drawable.warning,
                text = stringResource(Res.string.report_this_post),
                onClick = {
                    isReportDialogOpen = true
                },
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (showMuteAlert) {
        LaunchedEffect(Unit) {
            viewModel.getRelationship()
        }
        MuteAccountAlert(
            onDismissRequest = { showMuteAlert = false },
            onConfirmation = { userMuteRequest ->
                showMuteAlert = false
                viewModel.post?.account?.let {
                    viewModel.muteAccount(
                        it.id, it.username, userMuteRequest
                    )
                }
                closeBottomSheet()
            },
            mutedAccount = viewModel.mutedAccount,
            capabilities = viewModel.capabilities.value
        )
    }
    if (showBlockAlert) {
        BlockAccountAlert(
            onDismissRequest = { showBlockAlert = false },
            onConfirmation = { userBlockRequest ->
                showBlockAlert = false
                viewModel.post?.account?.let {
                    viewModel.blockAccount(
                        it.id, it.username, userBlockRequest
                    )
                }
                closeBottomSheet()
            },
            account = viewModel.post?.account,
            capabilities = viewModel.capabilities.value
        )
    }

    if (isReportDialogOpen) {
        ReportDialog(
            dismissDialog = {
                isReportDialogOpen = false
                viewModel.reportState = null
            }, reportState = viewModel.reportState
        ) { category ->
            viewModel.reportPost(category)
            viewModel.reportState = null
        }
    }
}
