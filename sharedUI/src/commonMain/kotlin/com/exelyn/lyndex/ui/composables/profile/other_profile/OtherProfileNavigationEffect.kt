package com.exelyn.lyndex.ui.composables.profile.other_profile

sealed interface OtherProfileNavigationEffect {
    data object OpenOwnProfile : OtherProfileNavigationEffect
}
