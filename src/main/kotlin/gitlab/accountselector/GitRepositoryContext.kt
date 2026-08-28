package gitlab.accountselector

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import com.intellij.openapi.project.Project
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
        get() = runCatching { java.net.URI(originUrl).host }.getOrNull()

    companion object {
        fun load(project: Project): GitRepositoryContext {
            val basePath = project.basePath
                ?: error("The current project does not have a local filesystem path.")

            val rootText = runGit(Path.of(basePath), "rev-parse", "--show-toplevel")
            val root = Path.of(rootText)
            val origin = runGit(root, "remote", "get-url", "origin")

            return GitRepositoryContext(
                projectName = project.name,
                repositoryName = root.fileName.toString(),
                repositoryRoot = root,
                originUrl = origin,
                currentGitUserName = runGitOrNull(root, "config", "--get", "user.name"),
                currentGitUserEmail = runGitOrNull(root, "config", "--get", "user.email"),
                selectedGitLabAccount = runGitOrNull(root, "config", "--local", "--get", "gitlab.selectedAccount"),
            )
        }

        private fun runGit(root: Path, vararg arguments: String): String {
            val commandLine = GeneralCommandLine("git")
                .withWorkDirectory(root.toFile())
                .withParameters(*arguments)

            val result = CapturingProcessHandler(commandLine).runProcess()

            if (result.exitCode != 0) {
                error(
                    result.stderr.ifBlank {
                        "Git command failed: git ${arguments.joinToString(" ")}"
                    }.trim(),
                )
            }

            return result.stdout.trim()
        }

        private fun runGitOrNull(root: Path, vararg arguments: String): String? {
            return runCatching { runGit(root, *arguments) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
        }
    }
}
