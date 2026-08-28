package gitlab.account.selector

import com.intellij.openapi.application.PathManager
import org.w3c.dom.Element
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory

class GitLabAccountsReader {

    fun read(): List<GitLabAccount> {
        val configFile = Path.of(PathManager.getConfigPath(), "options", "gitlab.xml")

        if (!Files.exists(configFile)) {
            return emptyList()
        }

        val document = DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(configFile.toFile())

        val components = document.getElementsByTagName("component")

        for (index in 0 until components.length) {
            val component = components.item(index) as? Element ?: continue

            if (component.getAttribute("name") != "GitLabAccounts") {
                continue
            }

            return parseAccounts(component.textContent)
        }

        return emptyList()
    }

    private fun parseAccounts(json: String): List<GitLabAccount> {
        val pattern = Regex(
            """\{\s*"id"\s*:\s*"([^"]+)"\s*,\s*"name"\s*:\s*"([^"]+)"\s*,\s*"server"\s*:\s*\{\s*"uri"\s*:\s*"([^"]+)"\s*}\s*}""",
            setOf(RegexOption.MULTILINE),
        )

        return pattern.findAll(json).map { match ->
            GitLabAccount(
                id = match.groupValues[1],
                name = match.groupValues[2],
                serverUri = match.groupValues[3],
            )
        }.toList()
    }
}
