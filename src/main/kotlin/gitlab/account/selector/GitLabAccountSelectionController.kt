package gitlab.account.selector

import com.intellij.ide.ActivityTracker
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages

object GitLabAccountSelectionController {

    fun select(project: Project) {
        try {
            val repository = GitRepositoryContext.load(project)
            val service = AccountSelectionService()
            val accounts = service.accountsFor(repository)

            if (accounts.isEmpty()) {
                Messages.showErrorDialog(
                    project,
                    "No GitLab accounts are configured for ${repository.originHost}.",
                    "Select GitLab Account",
                )
                return
            }

            val dialog = SelectGitLabAccountDialog(
                project = project,
                repository = repository,
                accounts = accounts,
                initialAccount = currentAccount(accounts, repository, service),
            )

            if (!dialog.showAndGet()) {
                return
            }

            val account = dialog.selectedAccount ?: return

            // The expensive recursive submodule scan is intentionally deferred
            // until the user has actually chosen to apply an account.
            val repositories = RepositoryCollection.load(project)
            service.apply(repositories, account)

            GitLabIdentityDisplayCache.set(project, account.name)
            ActivityTracker.getInstance().inc()
        } catch (exception: Exception) {
            Messages.showErrorDialog(
                project,
                exception.message ?: exception.javaClass.simpleName,
                "Select GitLab Account",
            )
        }
    }

    private fun currentAccount(
        accounts: List<GitLabAccount>,
        repository: GitRepositoryContext,
        service: AccountSelectionService,
    ): GitLabAccount? {
        val selectedName = repository.selectedGitLabAccount
        return accounts.firstOrNull { it.name == selectedName }
            ?: service.defaultAccount(accounts)
    }
}
