package gitlab.account.selector

import com.intellij.ide.DataManager
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.actionSystem.ex.CustomComponentAction
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import java.awt.Cursor
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JComponent

class GitLabCommitIdentityAction :
    DumbAwareAction("GitLab: none"),
    CustomComponentAction {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        GitLabAccountSelectionController.select(project)
    }

    override fun update(event: AnActionEvent) {
        val project = event.project
        val settings = GitLabAccountSelectorSettings.getInstance().state

        if (project == null || !settings.showIdentityInCommitOptions) {
            event.presentation.isEnabledAndVisible = false
            return
        }

        val selected = GitLabIdentityDisplayCache.get(project)

        event.presentation.text = "GitLab: ${selected ?: "none"}"
        event.presentation.description = "Select GitLab account"
        event.presentation.isEnabledAndVisible = true
    }

    override fun createCustomComponent(
        presentation: Presentation,
        place: String,
    ): JComponent {
        return JBLabel(presentation.text).apply {
            border = JBUI.Borders.empty(0, 6)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            toolTipText = presentation.description

            addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(event: MouseEvent) {
                    val dataContext = DataManager.getInstance().getDataContext(this@apply)
                    val project = CommonDataKeys.PROJECT.getData(dataContext) ?: return
                    GitLabAccountSelectionController.select(project)
                }
            })
        }
    }

    override fun updateCustomComponent(
        component: JComponent,
        presentation: Presentation,
    ) {
        if (component !is JBLabel) {
            return
        }

        component.text = presentation.text
        component.toolTipText = presentation.description
        component.isEnabled = presentation.isEnabled
        component.isVisible = presentation.isVisible
    }
}
