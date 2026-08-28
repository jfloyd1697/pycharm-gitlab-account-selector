package gitlab.account.selector

import com.intellij.openapi.project.Project
import java.nio.file.Path

data class RepositoryCollection(
    val main: GitRepositoryContext,
    val initializedSubmodules: List<GitRepositoryContext>,
) {
    val all: List<GitRepositoryContext>
        get() = listOf(main) + initializedSubmodules

    companion object {
        fun load(project: Project): RepositoryCollection {
            val main = GitRepositoryContext.load(project)

            val submoduleRoots = GitCommand.runOrNull(
                main.repositoryRoot,
                "submodule",
                "foreach",
                "--recursive",
                "--quiet",
                "git rev-parse --show-toplevel",
            )
                ?.lineSequence()
                ?.map(String::trim)
                ?.filter(String::isNotBlank)
                ?.map(Path::of)
                ?.distinct()
                ?.toList()
                ?: emptyList()

            val submodules = submoduleRoots.mapNotNull { root ->
                runCatching {
                    GitRepositoryContext.load(project.name, root)
                }.getOrNull()
            }

            return RepositoryCollection(main, submodules)
        }
    }

    fun repositoriesToManage(): List<GitRepositoryContext> {
        return if (GitLabAccountSelectorSettings.getInstance().state.applyToInitializedSubmodules) {
            all
        } else {
            listOf(main)
        }
    }
}
