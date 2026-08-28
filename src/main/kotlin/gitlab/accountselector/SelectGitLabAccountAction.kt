package gitlab.accountselector

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.ui.Messages
import java.net.URI

class SelectGitLabAccountAction : AnAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return

        try {
            val repository = GitRepositoryContext.load(project)
            val accounts = GitLabAccountsReader()
                .read()
                .filter { account ->
                    runCatching {
                        URI(account.serverUri).host.equals(repository.originHost, ignoreCase = true)
                    }.getOrDefault(false)
                }

            if (accounts.isEmpty()) {
                Messages.showErrorDialog(
                    project,
                    "PyCharm has no configured GitLab accounts for ${repository.originHost}.",
                    "Select GitLab Account",
                )
                return
            }

            val dialog = SelectGitLabAccountDialog(project, repository, accounts)

            if (!dialog.showAndGet()) {
                return
            }

            val account = dialog.selectedAccount ?: return

            GitAccountConfigurator().apply(repository, account)

            val ide = ApplicationInfo.getInstance()

            Messages.showInfoMessage(
                project,
                """
                GitLab account selected.

                Program: ${ide.fullApplicationName}
                Project: ${repository.projectName}
                Repository: ${repository.repositoryName}
                Account: ${account.name}

                Repository-local Git user.name was updated.
                Git user.email was left unchanged because PyCharm's GitLab account metadata does not contain it.
                """.trimIndent(),
                "GitLab Account Updated",
            )
        } catch (exception: Exception) {
            Messages.showErrorDialog(
                project,
                exception.message ?: exception.javaClass.simpleName,
                "Select GitLab Account",
            )
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = event.project != null
    }
}
