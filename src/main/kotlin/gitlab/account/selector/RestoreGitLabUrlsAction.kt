package gitlab.account.selector

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ui.Messages

class RestoreGitLabUrlsAction : AnAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return

        try {
            val repositories = RepositoryCollection.load(project)

            val answer = Messages.showYesNoDialog(
                project,
                "Remove account usernames from the HTTPS origin URLs?\n\n" +
                    "The selected account, commit author, and tracked .gitmodules file will not be changed.",
                "Restore GitLab URLs",
                "Restore URLs",
                "Cancel",
                Messages.getQuestionIcon(),
            )

            if (answer != Messages.YES) {
                return
            }

            val result = GitAccountConfigurator().restoreUrls(repositories)

            Messages.showInfoMessage(
                project,
                "Restored HTTPS URLs in ${result.updatedRepositories.size} repository/repositories.",
                "GitLab URLs Restored",
            )
        } catch (exception: Exception) {
            Messages.showErrorDialog(
                project,
                exception.message ?: exception.javaClass.simpleName,
                "Restore GitLab URLs",
            )
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = event.project != null
    }
}
