package com.exelyn.lyndex

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeUIViewController
import coil3.SingletonImageLoader
import com.exelyn.lyndex.di.AppComponent
import com.exelyn.lyndex.domain.service.icon.IosAppIconManager
import com.exelyn.lyndex.utils.KmpContext
import com.exelyn.lyndex.utils.PushNotificationHandlerHolder
import com.exelyn.lyndex.utils.configureLogger
import dev.zacsweers.metro.createGraphFactory
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi

class IosUrlCallback {
    var onRedirect: (String) -> Unit = {}
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class,
    ExperimentalNativeApi::class
)
fun AppViewController(urlCallback: IosUrlCallback): UIViewController {
    var viewController: UIViewController? = null
    val appComponent = createGraphFactory<AppComponent.Factory>().create(
        object : KmpContext() {
            override val viewController get() = viewController!!
        },
        IosAppIconManager()
    )

    configureLogger()

    SingletonImageLoader.setSafe {
        appComponent.provideImageLoader()
    }

    urlCallback.onRedirect = {
        appComponent.systemUrlHandler.onRedirect(it)
    }

    PushNotificationHandlerHolder.onNotificationTapped = { accountId ->
        appComponent.pushNotificationIntentHandler.onNotificationsOpen(accountId)
    }
    PushNotificationHandlerHolder.onNotificationReceived = {
        appComponent.pushNotificationIntentHandler.onPushActivity()
    }

    val finishApp = {}
    viewController = ComposeUIViewController(
        configure = {
            parallelRendering = true
        }
    ) {
        App(appComponent) {
            finishApp()
        }
    }

    return viewController
}