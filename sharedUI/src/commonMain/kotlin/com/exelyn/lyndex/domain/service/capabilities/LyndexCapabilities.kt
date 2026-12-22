package com.exelyn.lyndex.domain.service.capabilities

val LyndexCapabilities = Capabilities(
    general = GeneralCapabilities(
        supportsDMs = true,
        supportsDMRequests = false,
        supportsPushNotifications = false
    ),
    post = PostCapabilities(
        showCameraMetadata = false,
        showLikedBy = true
    ),
    profile = ProfileCapabilities(
        showCollectionsOwnProfile = false,
        showAdvancedMuteOptions = false,
        blockReason = false,
        showRepostSettings = false
    ),
    notification = NotificationCapabilities(
        supportsFollowRequestActions = false
    ),
    editProfile = EditProfileCapabilities(
        privateAccountToggle = true,
        manuallyAcceptNewFollowersToggle = false,
        includePostsInSearchEngineToggle = false,
        includeProfileInSearchEngineToggle = false,
        websiteField = true,
        headerImage = false,
        includeFields = false
    ),
    trending = TrendingCapabilities(
        supportsMultipleProfileTimeRanges = false,
        supportsMultipleHashtagTimeRanges = false,
        supportsAdvancedCategories = false
    ),
    newPost = NewPostCapabilities(
        supportsAdvancedMediaMetadata = false,
        includeDirectVisibility = false,
        showCountryDropdown = false,
        showLocationInputInGeneral = false,
        showLocationInputInImageTab = false,
        showMetadata = false,
        showCategoriesDropdown = false,
        supportLicenses = false,
        supportVideos = true
    )
)
