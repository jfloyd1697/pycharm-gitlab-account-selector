package gitlab.account.selector

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Dimension
import javax.swing.JComponent

class SelectGitLabAccountDialog(
    project: Project,
    private val repository: GitRepositoryContext,
    private val accounts: List<GitLabAccount>,
    initialAccount: GitLabAccount? = null,
    titleText: String = "Select GitLab Account",
    okText: String = "Apply",
) : DialogWrapper(project, true) {

    private val accountComboBox = ComboBox(accounts.map { it.name }.toTypedArray())

    val selectedAccount: GitLabAccount?
        get() = accountComboBox.selectedIndex
            .takeIf { it >= 0 }
            ?.let(accounts::get)

    init {
        title = titleText
        setOKButtonText(okText)

        val currentAccountName = initialAccount?.name
            ?: repository.selectedGitLabAccount
            ?: runCatching {
                java.net.URI(repository.originUrl).userInfo?.substringBefore(":")
            }.getOrNull()
            ?: repository.currentGitUserName

        val currentIndex = accounts.indexOfFirst { it.name == currentAccountName }
        if (currentIndex >= 0) {
            accountComboBox.selectedIndex = currentIndex
        }

        init()
    }

    override fun createCenterPanel(): JComponent {
        val heading = JBLabel("GitLab identity").apply {
            font = font.deriveFont(font.style or java.awt.Font.BOLD)
        }

        val explanation = JBLabel(
            "<html>Select the GitLab account for this repository.</html>",
        ).apply {
            foreground = JBColor.GRAY
        }

        val form = FormBuilder.createFormBuilder()
            .addComponent(heading)
            .addComponent(explanation)
            .addVerticalGap(8)
            .addLabeledComponent("Repository:", readOnlyField(repository.repositoryName), 1, false)
            .addLabeledComponent("Origin:", readOnlyField(repository.originUrl), 1, false)
            .addLabeledComponent("Current identity:", readOnlyField(repository.identityText), 1, false)
            .addSeparator()
            .addLabeledComponent("GitLab account:", accountComboBox, 1, false)
            .panel

        return JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = JBUI.Borders.empty(8)
            preferredSize = Dimension(620, 245)
            add(form, BorderLayout.CENTER)
        }
    }

    private fun readOnlyField(value: String): JBTextField {
        return JBTextField(value).apply {
            isEditable = false
            border = null
            background = null
        }
    }
}
