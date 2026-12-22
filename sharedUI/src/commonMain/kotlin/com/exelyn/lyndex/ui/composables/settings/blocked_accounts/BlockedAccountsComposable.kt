package com.exelyn.lyndex.ui.composables.settings.blocked_accounts

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import com.exelyn.lyndex.ui.composables.widgets.AccountListScreen
import com.exelyn.lyndex.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.blocked_accounts
import lyndex.app.generated.resources.no_blocked_accounts

@Composable
fun BlockedAccountsComposable(
    navController: AppNavigator,
    viewModel: BlockedAccountsViewModel = metroViewModel(key = "blocked-accounts-key")
) {
    AccountListScreen(
        title = stringResource(Res.string.blocked_accounts),
        navController = navController,
        items = viewModel.blockedAccountsState.blockedAccounts,
        isLoading = viewModel.blockedAccountsState.isLoading,
        isRefreshing = viewModel.blockedAccountsState.isRefreshing,
        error = viewModel.blockedAccountsState.error,
        emptyStateText = stringResource(Res.string.no_blocked_accounts),
        onRefresh = { viewModel.getBlockedAccounts(true) },
        itemContent = { account ->
            Row { CustomBlockedAccountRow(account = account, navController = navController, viewModel = viewModel) }
        }
    )
}
