package gitlab.account.selector

import com.intellij.ide.ActivityTracker
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ui.Messages

class ClearGitLabAccountAction : AnAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return

        try {
            val repositories = RepositoryCollection.load(project)
            val answer = Messages.showYesNoDialog(
                project,
                "Clear repository-local GitLab identity and restore neutral HTTPS URLs?\n\n" +
                    "The tracked .gitmodules file will not be changed.",
                "Clear GitLab Account",
                "Clear",
                "Cancel",
                Messages.getQuestionIcon(),
            )

            if (answer != Messages.YES) {
                return
            }

            val result = GitAccountConfigurator().clear(repositories)
            GitLabIdentityDisplayCache.set(project, null)
            ActivityTracker.getInstance().inc()

            Messages.showInfoMessage(
                project,
                "GitLab account cleared from ${result.updatedRepositories.size} repository/repositories.",
                "GitLab Account Cleared",
            )
        } catch (exception: Exception) {
            Messages.showErrorDialog(
                project,
                exception.message ?: exception.javaClass.simpleName,
                "Clear GitLab Account",
            )
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = event.project != null
    }
}
