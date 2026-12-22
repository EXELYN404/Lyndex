package com.exelyn.lyndex.ui.composables.settings.preferences.prefs.prefs

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.exelyn.lyndex.di.LocalAppComponent
import com.exelyn.lyndex.domain.model.AppTextSize.EXTRA_LARGE
import com.exelyn.lyndex.domain.model.AppTextSize.LARGE
import com.exelyn.lyndex.domain.model.AppTextSize.NORMAL
import com.exelyn.lyndex.domain.model.AppTextSize.SMALL
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.ExpandOptionsPref
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.ValueOption
import com.exelyn.lyndex.ui.composables.settings.preferences.basic.radioButtonBlock
import org.jetbrains.compose.resources.stringResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.font_size
import lyndex.app.generated.resources.text_size
import lyndex.app.generated.resources.text_size_extra_large
import lyndex.app.generated.resources.text_size_large
import lyndex.app.generated.resources.text_size_normal
import lyndex.app.generated.resources.text_size_small
import lyndex.app.generated.resources.theme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TextSizePref() {
    val pref = LocalAppComponent.current.preferences
    val appTextSize by pref.appTextSizeFlow.collectAsState(pref.appTextSize)

    val onOptionClick = { size: Int ->
        pref.appTextSize = size
    }

    val textSizeDesc = when (appTextSize) {
        SMALL -> stringResource(Res.string.text_size_small)
        NORMAL -> stringResource(Res.string.text_size_normal)
        LARGE -> stringResource(Res.string.text_size_large)
        EXTRA_LARGE -> stringResource(Res.string.text_size_extra_large)
        else -> ""
    }

    val openCount = 9
    ExpandOptionsPref(
        leadingIcon = Res.drawable.font_size,
        title = stringResource(Res.string.text_size),
        desc = textSizeDesc,
        index = 2,
        count = 5
    ) {
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 3, count = openCount),
            title = stringResource(Res.string.text_size_small),
            trailingContent = radioButtonBlock(appTextSize == SMALL),
            value = SMALL,
            onOptionClick = onOptionClick,
        )
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 4, count = openCount),
            title = stringResource(Res.string.text_size_normal),
            trailingContent = radioButtonBlock(appTextSize == NORMAL),
            value = NORMAL,
            onOptionClick = onOptionClick,
        )
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 5, count = openCount),
            title = stringResource(Res.string.text_size_large),
            trailingContent = radioButtonBlock(appTextSize == LARGE),
            value = LARGE,
            onOptionClick = onOptionClick,
        )
        ValueOption(
            shapes = ListItemDefaults.segmentedShapes(index = 6, count = openCount),
            title = stringResource(Res.string.text_size_extra_large),
            trailingContent = radioButtonBlock(appTextSize == EXTRA_LARGE),
            value = EXTRA_LARGE,
            onOptionClick = onOptionClick,
        )
    }
}
