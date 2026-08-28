package gitlab.account.selector

import com.intellij.openapi.project.Project
import java.net.URI
import java.nio.file.Path

data class GitRepositoryContext(
    val projectName: String,
    val repositoryName: String,
    val repositoryRoot: Path,
    val originUrl: String,
    val currentGitUserName: String?,
    val currentGitUserEmail: String?,
    val selectedGitLabAccount: String?,
) {
    val originHost: String?
        get() = runCatching { URI(originUrl).host }.getOrNull()

    val identityText: String
        get() = when {
            currentGitUserName != null && currentGitUserEmail != null ->
                "$currentGitUserName <$currentGitUserEmail>"
            currentGitUserName != null -> currentGitUserName
            currentGitUserEmail != null -> currentGitUserEmail
            else -> "(Git identity not configured)"
        }

    companion object {
        fun load(project: Project): GitRepositoryContext {
            val basePath = project.basePath
                ?: error("The current project does not have a local filesystem path.")

            val root = Path.of(GitCommand.run(Path.of(basePath), "rev-parse", "--show-toplevel"))
            return load(project.name, root)
        }

        fun load(projectName: String, root: Path): GitRepositoryContext {
            val normalizedRoot = Path.of(GitCommand.run(root, "rev-parse", "--show-toplevel"))

            return GitRepositoryContext(
                projectName = projectName,
                repositoryName = normalizedRoot.fileName.toString(),
                repositoryRoot = normalizedRoot,
                originUrl = GitCommand.run(normalizedRoot, "remote", "get-url", "origin"),
                currentGitUserName = GitCommand.runOrNull(normalizedRoot, "config", "--get", "user.name"),
                currentGitUserEmail = GitCommand.runOrNull(normalizedRoot, "config", "--get", "user.email"),
                selectedGitLabAccount = GitCommand.runOrNull(
                    normalizedRoot,
                    "config",
                    "--local",
                    "--get",
                    "gitlab.selectedAccount",
                ),
            )
        }
    }
}
