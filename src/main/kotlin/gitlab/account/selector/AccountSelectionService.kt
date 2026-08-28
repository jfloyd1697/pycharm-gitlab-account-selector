package gitlab.account.selector

import java.net.URI

class AccountSelectionService {

    fun accountsFor(repository: GitRepositoryContext): List<GitLabAccount> {
        return GitLabAccountsReader().read().filter { account ->
            runCatching {
                URI(account.serverUri).host.equals(repository.originHost, ignoreCase = true)
            }.getOrDefault(false)
        }
    }

    fun apply(
        repositories: RepositoryCollection,
        account: GitLabAccount,
    ): ApplyResult {
        val commitName = GitLabAccountSelectorSettings.getInstance().authorNameFor(account)

        return GitAccountConfigurator().apply(
            repositories = repositories,
            account = account,
            commitName = commitName,
        )
    }

    fun defaultAccount(accounts: List<GitLabAccount>): GitLabAccount? {
        val id = GitLabAccountSelectorSettings.getInstance().state.defaultAccountId
        return accounts.firstOrNull { it.id == id }
    }
}
