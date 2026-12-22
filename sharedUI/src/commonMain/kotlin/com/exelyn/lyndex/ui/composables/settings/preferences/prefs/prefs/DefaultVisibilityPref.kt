package com.exelyn.lyndex.ui.composables.settings.preferences.prefs.prefs

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.exelyn.lyndex.di.LocalAppComponent
import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.domain.service.capabilities.Capabilities
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.ExpandOptionsPref
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.ValueOption
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.imageVectorIconBlock
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.radioButtonBlock
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.audience_public
import lyndex.app.generated.resources.default_visibility
import lyndex.app.generated.resources.eye
import lyndex.app.generated.resources.eye_off
import lyndex.app.generated.resources.followers_only
import lyndex.app.generated.resources.globe
import lyndex.app.generated.resources.lock
import lyndex.app.generated.resources.mentioned_only
import lyndex.app.generated.resources.send
import lyndex.app.generated.resources.unlisted

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DefaultVisibilityPref(capabilities: Capabilities) {
    val pref = LocalAppComponent.current.preferences
    val visibility by pref.defaultVisibilityFlow.collectAsState(pref.defaultVisibility)

    val onOptionClick = { mode: Visibility ->
        pref.defaultVisibility = mode
    }

    val visibilityDesc = when (visibility) {
        Visibility.PUBLIC -> stringResource(Res.string.audience_public)
        Visibility.UNLISTED -> stringResource(Res.string.unlisted)
        Visibility.PRIVATE -> stringResource(Res.string.followers_only)
        Visibility.DIRECT -> stringResource(Res.string.mentioned_only)
    }

    val openCount = if (capabilities.newPost.includeDirectVisibility) {7} else {6}
    ExpandOptionsPref(
        leadingIcon = Res.drawable.eye,
        title = stringResource(Res.string.default_visibility),
        desc = visibilityDesc,
        index = 2,
        count = 4
    ) {
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 2, count = openCount),
            leadingIcon = imageVectorIconBlock(
                imageVector = vectorResource(Res.drawable.globe),
                contentDescription = stringResource(Res.string.audience_public)
            ),
            title = stringResource(Res.string.audience_public),
            trailingContent = radioButtonBlock(visibility == Visibility.PUBLIC),
            value = Visibility.PUBLIC,
            onOptionClick = onOptionClick,
        )
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 3, count = openCount),
            leadingIcon = imageVectorIconBlock(
                imageVector = vectorResource(Res.drawable.eye_off),
                contentDescription = stringResource(Res.string.unlisted)
            ),
            title = stringResource(Res.string.unlisted),
            trailingContent = radioButtonBlock(visibility == Visibility.UNLISTED),
            value = Visibility.UNLISTED,
            onOptionClick = onOptionClick,
        )
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 4, count = openCount),
            leadingIcon = imageVectorIconBlock(
                imageVector = vectorResource(Res.drawable.lock),
                contentDescription = stringResource(Res.string.followers_only)
            ),
            title = stringResource(Res.string.followers_only),
            trailingContent = radioButtonBlock(visibility == Visibility.PRIVATE),
            value = Visibility.PRIVATE,
            onOptionClick = onOptionClick,
        )
        if (capabilities.newPost.includeDirectVisibility) {
            ValueOption(
                shapes = ListItemDefaults.segmentedShapes(index = 5, count = openCount),
                leadingIcon = imageVectorIconBlock(
                    imageVector = vectorResource(Res.drawable.send),
                    contentDescription = stringResource(Res.string.mentioned_only)
                ),
                title = stringResource(Res.string.mentioned_only),
                trailingContent = radioButtonBlock(visibility == Visibility.DIRECT),
                value = Visibility.DIRECT,
                onOptionClick = onOptionClick,
            )
        }
    }
}