package com.exelyn.lyndex.ui.composables.edit_profile

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.request.UpdateFieldRequest
import com.exelyn.lyndex.domain.model.request.UpdateUserRequest
import com.exelyn.lyndex.domain.service.general.AccountService
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.suggestions.HashtagMentionsSuggestionsManager
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.toKmpUri
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class EditProfileViewModel(
    private val accountService: AccountService,
    val hashtagMentionsSuggestionsManager: HashtagMentionsSuggestionsManager,
    session: Session
) : ViewModel() {
    val capabilities = session.capabilities
    var accountState by mutableStateOf(EditProfileState())
    var avatarState by mutableStateOf(EditImageState())

    var headerState by mutableStateOf(EditImageState())
    var firstLoaded by mutableStateOf(false)
    var displayName by mutableStateOf(TextFieldValue())
    var note by mutableStateOf(TextFieldValue())
    var website by mutableStateOf(TextFieldValue())
    var avatarUri by mutableStateOf<KmpUri?>(null)
    var headerUri by mutableStateOf<KmpUri?>(null)
    var privateProfile by mutableStateOf(false)
    var manuallyAcceptNewFollowers by mutableStateOf<Boolean?>(null)
    var includePublicPostsInSearchEngine by mutableStateOf<Boolean?>(null)
    var includeProfileInSearchEngine by mutableStateOf<Boolean?>(null)
    var fields = mutableStateListOf<UpdateFieldRequest>()


    val isEdited: Boolean by derivedStateOf {
        val account = accountState.account ?: return@derivedStateOf false

        val originalFields = account.fields
        val fieldsChanged = fields.size != originalFields.size || fields.zip(originalFields).any { (newField, oldField) ->
            newField.key != oldField.key || newField.value != oldField.value
        }

        val isDisplayNameUnchanged = displayName.text == (account.displayname ?: "")
        val isNoteUnchanged = note.text == (account.note)
        val editedSite = website.text.trim().removePrefix("https://").removePrefix("http://").trim()
        val currentSite = account.website.orEmpty().trim().removePrefix("https://").removePrefix("http://").trim()
        val isWebsiteUnchanged = editedSite == currentSite
        val areImagesUnchanged = avatarState.newImage == null && headerState.newImage == null
        val areSettingsUnchanged = privateProfile == account.locked &&
                manuallyAcceptNewFollowers == account.manuallyApprovesFollowers &&
                includeProfileInSearchEngine == account.includeProfilePageInSearchEngines &&
                includePublicPostsInSearchEngine == account.includePublicPostsInSearchEngines

        fieldsChanged || !(isDisplayNameUnchanged && isNoteUnchanged && isWebsiteUnchanged && areImagesUnchanged && areSettingsUnchanged)
    }

    init {
        getAccount()
    }

    fun getAccount() {
        accountState = EditProfileState(isLoading = true)
        accountService.getOwnAccount().onEach { result ->
            when (result) {
                is Resource.Success -> {
                    accountState = EditProfileState(account = result.data)
                    displayName = TextFieldValue(accountState.account?.displayname ?: "")
                    note = TextFieldValue(accountState.account?.note ?: "")
                    website =
                        TextFieldValue(accountState.account?.website?.replace("https://", "") ?: "")
                    avatarUri = accountState.account?.avatar?.toKmpUri()
                    headerUri = accountState.account?.headerUrl?.toKmpUri()
                    privateProfile = accountState.account?.locked ?: false
                    manuallyAcceptNewFollowers =
                        accountState.account?.manuallyApprovesFollowers
                    includeProfileInSearchEngine =
                        accountState.account?.includeProfilePageInSearchEngines
                    includePublicPostsInSearchEngine =
                        accountState.account?.includePublicPostsInSearchEngines
                    accountState.account?.fields?.map {
                        UpdateFieldRequest(
                            id = it.id,
                            key = it.key,
                            value = it.value,
                            valueHtml = it.valueHtml,
                            isVerified = it.isVerified
                        )
                    }?.let {
                        fields.addAll(it)
                    }
                    firstLoaded = true
                }

                is Resource.Error -> {
                    accountState = EditProfileState(error = result.message)
                }

                is Resource.Loading -> {
                    accountState =
                        EditProfileState(isLoading = true, account = accountState.account)
                }
            }
        }.launchIn(viewModelScope)
    }


    fun updateHeader(header: ImageBitmap) {
        accountService.updateHeader(
            username = accountState.account!!.username, header
        ).onEach { result ->
            headerState = when (result) {
                is Resource.Success -> {
                    headerState.copy(
                        isLoading = false, newImage = null, newUploadedImage = header
                    )
                }

                is Resource.Error -> {
                    headerState.copy(isLoading = false, error = result.message)
                }

                is Resource.Loading -> {
                    headerState.copy(isLoading = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun updateAvatar(avatar: ImageBitmap) {
        accountService.updateAvatar(
            username = accountState.account!!.username, avatar
        ).onEach { result ->
            avatarState = when (result) {
                is Resource.Success -> {
                    avatarState.copy(
                        isLoading = false, newImage = null, newUploadedImage = avatar
                    )
                }

                is Resource.Error -> {
                    avatarState.copy(isLoading = false, error = result.message)
                }

                is Resource.Loading -> {
                    avatarState.copy(isLoading = true)
                }
            }
        }.launchIn(viewModelScope)
    }

    fun save() {
        val account = accountState.account ?: run {
            accountState = EditProfileState(error = "No user found")
            return
        }
        viewModelScope.launch {
            accountState = EditProfileState(isLoading = true, account = account)
            try {
                avatarState.newImage?.let { image ->
                    avatarState = avatarState.copy(isLoading = true, error = "")
                    when (val result = accountService.updateAvatar(account.username, image).last()) {
                        is Resource.Error -> {
                            avatarState = avatarState.copy(isLoading = false, error = result.message)
                            accountState = EditProfileState(error = result.message, account = account)
                            return@launch
                        }
                        is Resource.Success -> avatarState = avatarState.copy(
                            isLoading = false, newImage = null, newUploadedImage = image
                        )
                        is Resource.Loading -> Unit
                    }
                }
                headerState.newImage?.let { image ->
                    headerState = headerState.copy(isLoading = true, error = "")
                    when (val result = accountService.updateHeader(account.username, image).last()) {
                        is Resource.Error -> {
                            headerState = headerState.copy(isLoading = false, error = result.message)
                            accountState = EditProfileState(error = result.message, account = account)
                            return@launch
                        }
                        is Resource.Success -> headerState = headerState.copy(
                            isLoading = false, newImage = null, newUploadedImage = image
                        )
                        is Resource.Loading -> Unit
                    }
                }
                val site = website.text.trim()
                    .removePrefix("https://").removePrefix("http://").trim()
                    .ifBlank { null }
                val updateUserRequest = UpdateUserRequest(
                    displayName = displayName.text,
                    note = note.text,
                    website = site?.let { "https://$it" },
                    locked = privateProfile,
                    manuallyAcceptNewFollowers = manuallyAcceptNewFollowers,
                    includeProfilePageInSearchEngines = includeProfileInSearchEngine,
                    includePublicPostsInSearchEngines = includePublicPostsInSearchEngine,
                    fields = fields
                )
                when (val result = accountService.updateAccount(account.username, updateUserRequest).last()) {
                    is Resource.Success -> accountState = EditProfileState(account = result.data)
                    is Resource.Error -> accountState = EditProfileState(error = result.message, account = account)
                    is Resource.Loading -> Unit
                }
            } catch (error: Throwable) {
                accountState = EditProfileState(
                    error = error.message?.takeIf { it.isNotBlank() } ?: "Profile update failed",
                    account = account,
                )
            }
        }
    }

    fun updateNote(newNote: TextFieldValue) {
        note = newNote
        hashtagMentionsSuggestionsManager.changeText(newNote, viewModelScope)
    }

    fun addField() {
        fields.add(
            UpdateFieldRequest()
        )
    }

    fun removeField(index: Int) {
        if (index in fields.indices) {
            fields.removeAt(index)
        }
    }

    fun updateFieldKey(index: Int, newKey: String) {
        if (index in fields.indices) {
            fields[index] = fields[index].copy(key = newKey)
        }
    }

    fun updateFieldValue(index: Int, newValue: String) {
        if (index in fields.indices) {
            fields[index] = fields[index].copy(value = newValue)
        }
    }
}