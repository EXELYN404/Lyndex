package com.exelyn.lyndex.domain.service.platform

actual object PlatformFeatures {
    actual val notificationWidgets = false
    actual val inAppBrowser = true
    actual val downloadToGallery = false //https://github.com/vinceglb/FileKit/issues/215
    actual val customAppIcon = true
    actual val addCollection = false
    actual val supportsDynamicColors = false
    actual val supportsPullToRefresh = true
    actual val pushDistributorSelector = false
    actual val supportsPushNotifications = true
}