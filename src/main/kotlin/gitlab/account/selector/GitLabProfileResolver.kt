package gitlab.account.selector

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class GitLabProfileResolver(
    private val credentialManager: GitCredentialManager = GitCredentialManager(),
) {
    fun resolve(
        repository: GitRepositoryContext,
        account: GitLabAccount,
    ): GitLabProfile {
        val credential = credentialManager.getCredential(
            repository.repositoryRoot,
            account.serverUri,
            account.name,
        )

        val request = HttpRequest.newBuilder(
            URI(account.serverUri.trimEnd('/') + "/api/v4/user"),
        )
            .header("PRIVATE-TOKEN", credential.password)
            .header("Accept", "application/json")
            .GET()
            .build()

        val response = HttpClient.newHttpClient().send(
            request,
            HttpResponse.BodyHandlers.ofString(),
        )

        if (response.statusCode() !in 200..299) {
            error(
                "GitLab could not authenticate ${account.name} when retrieving the account profile " +
                    "(HTTP ${response.statusCode()}).",
            )
        }

        val username = jsonString(response.body(), "username")
            ?: error("GitLab profile did not contain a username.")

        if (username != account.name) {
            error(
                "The cached Git credential resolved to '$username', but '${account.name}' was selected. " +
                    "No Git configuration was changed.",
            )
        }

        val email = jsonString(response.body(), "email")
            ?.takeIf(String::isNotBlank)
            ?: error(
                "GitLab did not return an email address for '${account.name}'. " +
                    "No Git configuration was changed.",
            )

        return GitLabProfile(
            username = username,
            name = jsonString(response.body(), "name"),
            email = email,
        )
    }

    private fun jsonString(json: String, key: String): String? {
        val pattern = Regex(
            """"${Regex.escape(key)}"\s*:\s*"((?:\\.|[^"\\])*)"""",
        )

        val encoded = pattern.find(json)?.groupValues?.get(1) ?: return null

        return encoded
            .replace("""\"""", "\"")
            .replace("""\\""", "\\")
            .replace("""\/""", "/")
            .replace("""\n""", "\n")
            .replace("""\r""", "\r")
            .replace("""\t""", "\t")
    }
}
