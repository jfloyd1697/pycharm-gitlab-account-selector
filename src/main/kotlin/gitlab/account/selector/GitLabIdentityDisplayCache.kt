package gitlab.account.selector

import com.intellij.openapi.project.Project
import java.util.concurrent.ConcurrentHashMap

object GitLabIdentityDisplayCache {

    private data class Entry(
        val loaded: Boolean,
        val accountName: String?,
    )

    private val values = ConcurrentHashMap<Project, Entry>()

    fun get(project: Project): String? {
        val existing = values[project]
        if (existing != null && existing.loaded) {
            return existing.accountName
        }

        val accountName = runCatching {
            val repository = GitRepositoryContext.load(project)

            repository.selectedGitLabAccount
                ?: runCatching {
                    java.net.URI(repository.originUrl)
                        .userInfo
                        ?.substringBefore(":")
                }.getOrNull()
        }.getOrNull()

        values[project] = Entry(
            loaded = true,
            accountName = accountName,
        )

        return accountName
    }

    fun set(project: Project, accountName: String?) {
        values[project] = Entry(
            loaded = true,
            accountName = accountName,
        )
    }

    fun invalidate(project: Project) {
        values.remove(project)
    }
}
