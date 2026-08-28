package gitlab.account.selector

import java.net.URI

data class ApplyResult(
    val updatedRepositories: List<GitRepositoryContext>,
    val skippedRepositories: List<GitRepositoryContext>,
)

class GitAccountConfigurator {

    fun apply(
        repositories: RepositoryCollection,
        account: GitLabAccount,
        commitName: String,
    ): ApplyResult {
        val settings = GitLabAccountSelectorSettings.getInstance().state
        val accountHost = URI(account.serverUri).host
            ?: error("The selected GitLab account has an invalid server URI.")

        require(repositories.main.originHost.equals(accountHost, ignoreCase = true)) {
            "The selected account belongs to a different GitLab server."
        }

        val candidates = repositories.repositoriesToManage()
        val matching = candidates.filter {
            it.originHost.equals(accountHost, ignoreCase = true)
        }
        val skipped = candidates.filterNot {
            it.originHost.equals(accountHost, ignoreCase = true)
        }

        matching.forEach { repository ->
            if (settings.updateUserName) {
                GitCommand.run(
                    repository.repositoryRoot,
                    "config",
                    "--local",
                    "user.name",
                    commitName,
                )
            }

            GitCommand.run(
                repository.repositoryRoot,
                "config",
                "--local",
                "gitlab.selectedAccount",
                account.name,
            )

            GitCommand.run(
                repository.repositoryRoot,
                "remote",
                "set-url",
                "origin",
                withUsername(repository.originUrl, account.name),
            )
        }

        return ApplyResult(matching, skipped)
    }

    fun restoreUrls(repositories: RepositoryCollection): ApplyResult {
        val mainHost = repositories.main.originHost
        val candidates = repositories.repositoriesToManage()

        val matching = candidates.filter {
            it.originHost.equals(mainHost, ignoreCase = true)
        }
        val skipped = candidates.filterNot {
            it.originHost.equals(mainHost, ignoreCase = true)
        }

        matching.forEach { repository ->
            GitCommand.run(
                repository.repositoryRoot,
                "remote",
                "set-url",
                "origin",
                withoutUserInfo(repository.originUrl),
            )
        }

        return ApplyResult(matching, skipped)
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

    private fun withoutUserInfo(originUrl: String): String {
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
}
