package gitlab.account.selector

import com.intellij.openapi.vcs.CheckinProjectPanel
import com.intellij.openapi.vcs.changes.CommitContext
import com.intellij.openapi.vcs.checkin.CheckinHandler
import com.intellij.openapi.vcs.checkin.CheckinHandlerFactory
import com.intellij.openapi.vcs.ui.RefreshableOnComponent
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.nio.file.Path
import javax.swing.JComponent
import javax.swing.JPanel

class GitIdentityCheckinHandlerFactory : CheckinHandlerFactory() {

    override fun createHandler(
        panel: CheckinProjectPanel,
        commitContext: CommitContext,
    ): CheckinHandler {
        return object : CheckinHandler() {
            override fun getBeforeCheckinConfigurationPanel(): RefreshableOnComponent? {
                if (!GitLabAccountSelectorSettings.getInstance().state.showIdentityInCommitOptions) {
                    return null
                }

                return GitIdentityCommitComponent(panel)
            }
        }
    }
}

private class GitIdentityCommitComponent(
    private val checkinPanel: CheckinProjectPanel,
) : RefreshableOnComponent {

    private val identityLabel = JBLabel()
    private val component = JPanel(BorderLayout()).apply {
        border = JBUI.Borders.empty(2, 0)
        add(JBLabel("Git identity: "), BorderLayout.WEST)
        add(identityLabel, BorderLayout.CENTER)
    }

    init {
        refreshIdentity()
    }

    override fun getComponent(): JComponent = component

    override fun refresh() {
        refreshIdentity()
    }

    override fun saveState() {
    }

    override fun restoreState() {
        refreshIdentity()
    }

    private fun refreshIdentity() {
        val project = checkinPanel.project
        val basePath = project.basePath

        if (basePath == null) {
            identityLabel.text = "(unknown)"
            return
        }

        identityLabel.text = runCatching {
            val root = Path.of(GitCommand.run(Path.of(basePath), "rev-parse", "--show-toplevel"))
            GitRepositoryContext.load(project.name, root).identityText
        }.getOrElse {
            "(Git identity unavailable)"
        }
    }
}
