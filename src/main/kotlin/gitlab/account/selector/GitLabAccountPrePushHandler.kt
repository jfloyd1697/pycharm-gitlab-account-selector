package gitlab.account.selector

import com.intellij.dvcs.push.PrePushHandler
import com.intellij.dvcs.push.PushInfo
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.project.Project
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicReference

class GitLabAccountPrePushHandler : PrePushHandler {

    override fun getPresentableName(): String = "GitLab account confirmation"

    override fun handle(
        project: Project,
        pushDetails: List<PushInfo>,
        indicator: ProgressIndicator,
    ): PrePushHandler.Result {
        if (pushDetails.isEmpty()) {
            return PrePushHandler.Result.OK
        }

        return try {
            val root = Path.of(pushDetails.first().repository.root.path)
            val main = GitRepositoryContext.load(project.name, root)
            val repositories = RepositoryCollection.load(project)
            val service = AccountSelectionService()
            val accounts = service.accountsFor(main)

            if (accounts.isEmpty()) {
                return PrePushHandler.Result.OK
            }

            val settings = GitLabAccountSelectorSettings.getInstance().state

            val account = if (settings.confirmEveryPush) {
                confirmAccount(
                    project = project,
                    repository = repository,
                    accounts = accounts,
                    initialAccount = service.defaultAccount(accounts)
                        ?: accounts.firstOrNull { it.name == main.selectedGitLabAccount },
                    indicator = indicator,
                ) ?: return PrePushHandler.Result.ABORT
            } else {
                service.defaultAccount(accounts)
                    ?: throw IllegalStateException(
                        "No default GitLab account is selected. " +
                            "Choose one in Settings | Tools | GitLab Account Selector.",
                    )
            }

            service.apply(repositories, account)
            PrePushHandler.Result.OK
        } catch (exception: Exception) {
            showError(project, exception.message ?: exception.javaClass.simpleName, indicator)
            PrePushHandler.Result.ABORT
        }
    }

    private fun confirmAccount(
        project: Project,
        repository: GitRepositoryContext,
        accounts: List<GitLabAccount>,
        initialAccount: GitLabAccount?,
        indicator: ProgressIndicator,
    ): GitLabAccount? {
        val result = AtomicReference<GitLabAccount?>()

        ApplicationManager.getApplication().invokeAndWait(
            {
                val dialog = SelectGitLabAccountDialog(
                    project = project,
                    repository = main,
                    accounts = accounts,
                    initialAccount = initialAccount,
                    titleText = "Confirm GitLab Account Before Push",
                    okText = "Use Account and Push",
                )

                if (dialog.showAndGet()) {
                    result.set(dialog.selectedAccount)
                }
            },
            indicator.modalityState,
        )

        return result.get()
    }

    private fun showError(
        project: Project,
        message: String,
        indicator: ProgressIndicator,
    ) {
        ApplicationManager.getApplication().invokeAndWait(
            {
                com.intellij.openapi.ui.Messages.showErrorDialog(
                    project,
                    message,
                    "GitLab Account",
                )
            },
            indicator.modalityState,
        )
    }
}
