package gitlab.account.selector

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import java.nio.file.Path

object GitCommand {

    fun run(root: Path, vararg arguments: String): String {
        val result = CapturingProcessHandler(
            GeneralCommandLine("git")
                .withWorkDirectory(root.toFile())
                .withParameters(*arguments),
        ).runProcess()

        if (result.exitCode != 0) {
            error(
                result.stderr.ifBlank {
                    "Git command failed: git ${arguments.joinToString(" ")}"
                }.trim(),
            )
        }

        return result.stdout.trim()
    }

    fun runOrNull(root: Path, vararg arguments: String): String? {
        return runCatching { run(root, *arguments) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun unsetLocal(root: Path, key: String) {
        // `git config --unset-all` returns 5 when the key did not exist.
        runCatching {
            val result = CapturingProcessHandler(
                GeneralCommandLine("git")
                    .withWorkDirectory(root.toFile())
                    .withParameters("config", "--local", "--unset-all", key),
            ).runProcess()

            if (result.exitCode != 0 && result.exitCode != 5) {
                error(result.stderr.ifBlank { "Could not clear $key." }.trim())
            }
        }.getOrThrow()
    }
}
