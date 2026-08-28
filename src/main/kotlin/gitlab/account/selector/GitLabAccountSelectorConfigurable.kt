package gitlab.account.selector

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.DefaultComboBoxModel
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.border.TitledBorder

class GitLabAccountSelectorConfigurable : Configurable {

    private var panel: JPanel? = null
    private var accounts: List<GitLabAccount> = emptyList()
    private val editedAuthorNames = mutableMapOf<String, String>()

    private val defaultAccount = ComboBox<String>()
    private val authorName = JBTextField()

    private val confirmEveryPush = JBCheckBox("Confirm before every push")
    private val showIdentityInCommitOptions = JBCheckBox("Show account in Commit window")

    private val applyToSubmodules = JBCheckBox("Include initialized submodules")
    private val updateUserName = JBCheckBox("Set commit author name")
    private var selectedAccountIndex = -1

    override fun getDisplayName(): String = "GitLab Account Selector"

    override fun createComponent(): JComponent {
        accounts = GitLabAccountsReader().read()

        val choices = mutableListOf("(none)")
        choices.addAll(accounts.map { it.name })
        defaultAccount.model = DefaultComboBoxModel(choices.toTypedArray())

        defaultAccount.addActionListener {
            saveCurrentAuthorName()
            selectedAccountIndex = defaultAccount.selectedIndex - 1
            loadSelectedAuthorName()
        }

        val root = JPanel(GridBagLayout()).apply {
            border = JBUI.Borders.empty(12)
        }

        val constraints = GridBagConstraints().apply {
            gridx = 0
            weightx = 1.0
            fill = GridBagConstraints.HORIZONTAL
            anchor = GridBagConstraints.NORTHWEST
            insets = Insets(0, 0, 10, 0)
        }

        root.add(accountGroup(), constraints)

        constraints.gridy = 1
        root.add(pushGroup(), constraints)

        constraints.gridy = 2
        root.add(repositoryGroup(), constraints)

        constraints.gridy = 3
        constraints.weighty = 1.0
        constraints.fill = GridBagConstraints.BOTH
        root.add(JPanel(), constraints)

        panel = root
        reset()
        return root
    }

    override fun isModified(): Boolean {
        saveCurrentAuthorName()

        val state = GitLabAccountSelectorSettings.getInstance().state

        return selectedDefaultAccountId() != state.defaultAccountId ||
            normalizedAuthorNames() != normalizedStoredAuthorNames(state.customAuthorNames) ||
            confirmEveryPush.isSelected != state.confirmEveryPush ||
            showIdentityInCommitOptions.isSelected != state.showIdentityInCommitOptions ||
            applyToSubmodules.isSelected != state.applyToInitializedSubmodules ||
            updateUserName.isSelected != state.updateUserName
    }

    override fun apply() {
        saveCurrentAuthorName()

        val state = GitLabAccountSelectorSettings.getInstance().state
        state.defaultAccountId = selectedDefaultAccountId()
        state.customAuthorNames = normalizedAuthorNames().toMutableMap()
        state.confirmEveryPush = confirmEveryPush.isSelected
        state.showIdentityInCommitOptions = showIdentityInCommitOptions.isSelected
        state.applyToInitializedSubmodules = applyToSubmodules.isSelected
        state.updateUserName = updateUserName.isSelected
    }

    override fun reset() {
        val state = GitLabAccountSelectorSettings.getInstance().state

        editedAuthorNames.clear()
        editedAuthorNames.putAll(state.customAuthorNames)

        val index = accounts.indexOfFirst { it.id == state.defaultAccountId }
        selectedAccountIndex = index
        defaultAccount.selectedIndex = if (index >= 0) index + 1 else 0
        loadSelectedAuthorName()

        confirmEveryPush.isSelected = state.confirmEveryPush
        showIdentityInCommitOptions.isSelected = state.showIdentityInCommitOptions
        applyToSubmodules.isSelected = state.applyToInitializedSubmodules
        updateUserName.isSelected = state.updateUserName
    }

    override fun disposeUIResources() {
        panel = null
    }

    private fun accountGroup(): JPanel {
        return groupBox("Account").apply {
            layout = GridBagLayout()

            val labelConstraints = GridBagConstraints().apply {
                gridx = 0
                anchor = GridBagConstraints.WEST
                insets = Insets(0, 0, 6, 10)
            }

            val fieldConstraints = GridBagConstraints().apply {
                gridx = 1
                weightx = 1.0
                fill = GridBagConstraints.HORIZONTAL
                insets = Insets(0, 0, 6, 0)
            }

            labelConstraints.gridy = 0
            fieldConstraints.gridy = 0
            add(JBLabel("Default account"), labelConstraints)
            add(defaultAccount, fieldConstraints)

            labelConstraints.gridy = 1
            fieldConstraints.gridy = 1
            add(JBLabel("Author name"), labelConstraints)
            add(authorName, fieldConstraints)
        }
    }

    private fun pushGroup(): JPanel {
        return groupBox("Push").apply {
            layout = GridBagLayout()
            addFullWidth(confirmEveryPush, 0)
            addFullWidth(showIdentityInCommitOptions, 1)
        }
    }

    private fun repositoryGroup(): JPanel {
        return groupBox("Repository").apply {
            layout = GridBagLayout()
            addFullWidth(applyToSubmodules, 0)
            addFullWidth(updateUserName, 1)
        }
    }

    private fun JPanel.addFullWidth(component: JComponent, row: Int) {
        add(
            component,
            GridBagConstraints().apply {
                gridx = 0
                gridy = row
                weightx = 1.0
                fill = GridBagConstraints.HORIZONTAL
                anchor = GridBagConstraints.WEST
                insets = Insets(0, 0, 4, 0)
            },
        )
    }

    private fun groupBox(title: String): JPanel {
        return JPanel().apply {
            border = TitledBorder(
                JBUI.Borders.customLine(
                    JBUI.CurrentTheme.CustomFrameDecorations.separatorForeground(),
                ),
                title,
            )
        }
    }

    private fun saveCurrentAuthorName() {
        val account = accounts.getOrNull(selectedAccountIndex) ?: return
        editedAuthorNames[account.id] = authorName.text.trim()
    }

    private fun loadSelectedAuthorName() {
        val account = accounts.getOrNull(selectedAccountIndex)

        authorName.isEnabled = account != null

        if (account == null) {
            authorName.text = ""
            authorName.emptyText.text = ""
            return
        }

        authorName.text = editedAuthorNames[account.id].orEmpty()
        authorName.emptyText.text = account.name
    }

    private fun selectedDefaultAccountId(): String? {
        return accounts.getOrNull(defaultAccount.selectedIndex - 1)?.id
    }

    private fun normalizedAuthorNames(): Map<String, String> {
        return editedAuthorNames
            .mapValues { (_, value) -> value.trim() }
            .filterValues { it.isNotEmpty() }
    }

    private fun normalizedStoredAuthorNames(values: Map<String, String>): Map<String, String> {
        return values
            .mapValues { (_, value) -> value.trim() }
            .filterValues { it.isNotEmpty() }
    }
}
