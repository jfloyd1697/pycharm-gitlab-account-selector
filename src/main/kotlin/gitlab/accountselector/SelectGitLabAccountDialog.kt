package gitlab.accountselector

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
import javax.swing.JPanel

class SelectGitLabAccountDialog(
    project: Project,
    private val repository: GitRepositoryContext,
    private val accounts: List<GitLabAccount>,
) : DialogWrapper(project, true) {

    private val accountComboBox = ComboBox(accounts.map { it.name }.toTypedArray())

    val selectedAccount: GitLabAccount?
        get() = accountComboBox.selectedIndex
            .takeIf { it >= 0 }
            ?.let(accounts::get)

    init {
        title = "Select GitLab Account"
        setOKButtonText("Apply")

        val currentAccount = repository.selectedGitLabAccount
            ?: extractOriginUsername(repository.originUrl)
            ?: repository.currentGitUserName

        val currentIndex = accounts.indexOfFirst { it.name == currentAccount }
        if (currentIndex >= 0) {
            accountComboBox.selectedIndex = currentIndex
        }

        init()
    }

    override fun createCenterPanel(): JComponent {
        val heading = JBLabel("Repository identity")
        heading.font = heading.font.deriveFont(heading.font.style or java.awt.Font.BOLD)

        val explanation = JBLabel(
            "<html>Select which PyCharm GitLab account Git should use for this repository.<br>" +
                "The change is repository-local and does not modify the shared global Git config.</html>",
        )
        explanation.foreground = JBColor.GRAY

        val projectField = readOnlyField(repository.projectName)
        val repositoryField = readOnlyField(repository.repositoryName)
        val pathField = readOnlyField(repository.repositoryRoot.toString())
        val originField = readOnlyField(repository.originUrl)
        val currentNameField = readOnlyField(repository.currentGitUserName ?: "(not set)")
        val currentEmailField = readOnlyField(repository.currentGitUserEmail ?: "(not set)")
        val selectedField = readOnlyField(repository.selectedGitLabAccount ?: "(not selected)")

        val form = FormBuilder.createFormBuilder()
            .addComponent(heading)
            .addComponent(explanation, 0)
            .addVerticalGap(8)
            .addLabeledComponent("Project:", projectField, 1, false)
            .addLabeledComponent("Repository:", repositoryField, 1, false)
            .addLabeledComponent("Path:", pathField, 1, false)
            .addLabeledComponent("Origin:", originField, 1, false)
            .addSeparator()
            .addLabeledComponent("Git user.name:", currentNameField, 1, false)
            .addLabeledComponent("Git user.email:", currentEmailField, 1, false)
            .addLabeledComponent("Selected account:", selectedField, 1, false)
            .addSeparator()
            .addLabeledComponent("Use GitLab account:", accountComboBox, 1, false)
            .panel

        return JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = JBUI.Borders.empty(8)
            preferredSize = Dimension(640, 360)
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

    private fun extractOriginUsername(originUrl: String): String? {
        return runCatching {
            java.net.URI(originUrl).userInfo
                ?.substringBefore(":")
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
