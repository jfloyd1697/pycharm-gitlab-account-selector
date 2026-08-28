package gitlab.account.selector

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import java.net.URI
import java.nio.file.Path

class GitAccountConfigurator {

    fun apply(repository: GitRepositoryContext, account: GitLabAccount) {
        require(repository.originHost.equals(URI(account.serverUri).host, ignoreCase = true)) {
            "The selected account belongs to a different GitLab server."
        }

        runGit(repository.repositoryRoot, "config", "--local", "user.name", account.name)
        runGit(repository.repositoryRoot, "config", "--local", "gitlab.selectedAccount", account.name)

        val newOriginUrl = withUsername(repository.originUrl, account.name)
        runGit(repository.repositoryRoot, "remote", "set-url", "origin", newOriginUrl)
    }

    fun restore(repository: GitRepositoryContext) {
        unsetLocalConfig(repository.repositoryRoot, "user.name")
        unsetLocalConfig(repository.repositoryRoot, "gitlab.selectedAccount")

        val neutralOriginUrl = withoutUsername(repository.originUrl)
        runGit(repository.repositoryRoot, "remote", "set-url", "origin", neutralOriginUrl)
    }

    private fun withUsername(originUrl: String, username: String): String {
        val uri = URI(originUrl)

        require(uri.scheme.equals("https", ignoreCase = true)) {
            "Only HTTPS Git remotes are supported."
        }

        return URI(
            uri.scheme,
            username,
            uri.host,
            uri.port,
            uri.path,
            uri.query,
            uri.fragment,
        ).toASCIIString()
    }

    private fun withoutUsername(originUrl: String): String {
        val uri = URI(originUrl)

        require(uri.scheme.equals("https", ignoreCase = true)) {
            "Only HTTPS Git remotes are supported."
        }

        return URI(
            uri.scheme,
            null,
            uri.host,
            uri.port,
            uri.path,
            uri.query,
            uri.fragment,
        ).toASCIIString()
    }

    private fun unsetLocalConfig(root: Path, key: String) {
        runGitAllowMissing(root, "config", "--local", "--unset-all", key)
    }

    private fun runGitAllowMissing(root: Path, vararg arguments: String) {
        val commandLine = GeneralCommandLine("git")
            .withWorkDirectory(root.toFile())
            .withParameters(*arguments)

        val result = CapturingProcessHandler(commandLine).runProcess()

        if (result.exitCode != 0 && result.exitCode != 5) {
            error(
                result.stderr.ifBlank {
                    "Git command failed: git ${arguments.joinToString(" ")}"
                }.trim(),
            )
        }
    }

    private fun runGit(root: Path, vararg arguments: String) {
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
    }
}