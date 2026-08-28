package gitlab.account.selector

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import java.nio.charset.StandardCharsets
import java.nio.file.Path

data class GitCredential(
    val username: String,
    val password: String,
)

class GitCredentialManager {

    fun getCredential(
        repositoryRoot: Path,
        serverUri: String,
        username: String,
    ): GitCredential {
        val host = java.net.URI(serverUri).host
            ?: error("Invalid GitLab server URI: $serverUri")

        val handler = CapturingProcessHandler(
            GeneralCommandLine("git")
                .withWorkDirectory(repositoryRoot.toFile())
                .withParameters("credential", "fill")
                .withCharset(StandardCharsets.UTF_8),
        )

        val input = buildString {
            appendLine("protocol=https")
            appendLine("host=$host")
            appendLine("username=$username")
            appendLine()
        }

        handler.processInput.write(input.toByteArray(StandardCharsets.UTF_8))
        handler.processInput.flush()
        handler.processInput.close()

        val result = handler.runProcess()

        if (result.exitCode != 0) {
            error(
                result.stderr.ifBlank {
                    "Git Credential Manager could not provide credentials for $username@$host."
                }.trim(),
            )
        }

        val values = result.stdout
            .lineSequence()
            .mapNotNull { line ->
                val separator = line.indexOf('=')
                if (separator <= 0) null
                else line.substring(0, separator) to line.substring(separator + 1)
            }
            .toMap()

        return GitCredential(
            username = values["username"]
                ?: error("Git Credential Manager did not return a username for $username@$host."),
            password = values["password"]
                ?: error(
                    "Git Credential Manager has no cached credential for $username@$host. " +
                        "Authenticate that account with Git once, then try again.",
                ),
        )
    }
}
