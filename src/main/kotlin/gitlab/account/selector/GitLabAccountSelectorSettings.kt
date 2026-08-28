package gitlab.account.selector

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@Service(Service.Level.APP)
@State(
    name = "GitLabAccountSelectorSettings",
    storages = [Storage("gitlab-account-selector.xml")],
)
class GitLabAccountSelectorSettings :
    PersistentStateComponent<GitLabAccountSelectorSettings.State> {

    data class State(
        var defaultAccountId: String? = null,
        var customAuthorNames: MutableMap<String, String> = mutableMapOf(),
        var confirmEveryPush: Boolean = true,
        var showIdentityInCommitOptions: Boolean = true,
        var applyToInitializedSubmodules: Boolean = true,
        var updateUserName: Boolean = true,
    )

    private var currentState = State()

    override fun getState(): State = currentState

    override fun loadState(state: State) {
        currentState = state
    }

    fun authorNameFor(account: GitLabAccount): String {
        return currentState.customAuthorNames[account.id]
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: account.name
    }

    companion object {
        fun getInstance(): GitLabAccountSelectorSettings {
            return ApplicationManager.getApplication()
                .getService(GitLabAccountSelectorSettings::class.java)
        }
    }
}
