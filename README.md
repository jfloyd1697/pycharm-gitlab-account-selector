# GitLab Account Selector for PyCharm

## 0.6.3

The authenticated GitLab token/profile is the authoritative GitLab identity.
Git commit author naming is kept separate from authentication.

### Settings

Open:

**Settings → Tools → GitLab Account Selector**

For the selected default account you can set a custom **Commit author name**.
That value is written to repository-local `user.name` when the account is applied.

If the custom name is blank, the plugin uses the authenticated GitLab profile's
human-readable display name. If GitLab does not provide one, it falls back to the
authenticated username.

The token-backed authenticated profile still determines:

- the real GitLab username
- the GitLab email used for `user.email`
- the username embedded in the HTTPS remote for Git Credential Manager selection
- the value recorded in `gitlab.selectedAccount`

A custom commit name cannot change which GitLab account is actually used.

### Push confirmation

When **Confirm the GitLab account before every push** is enabled, the plugin shows
its account confirmation dialog before pushing. When disabled, the default account
from Settings is applied automatically.

### Commit identity

The Commit options area can show Git's effective identity:

```text
Git identity: Custom Name <authenticated-email@example.com>
```

### Clear

**Tools → GitLab Account → Clear GitLab Account** removes the repository-local
identity overrides and restores neutral HTTPS remote URLs without modifying
`.gitmodules`.

### Build

```powershell
.\gradlew.bat clean buildPlugin
```

The installable plugin ZIP is written to:

```text
build\distributions\
```


### 0.6.3 build fix

The Gradle IntelliJ Platform dependency for the pre-push VCS API is `bundledModule("intellij.platform.vcs.impl")`. `<depends>com.intellij.modules.vcs</depends>` remains in `plugin.xml` for runtime compatibility.


### 0.6.3 build fix

The pre-push API (`com.intellij.dvcs.push.PrePushHandler`) is provided by the `intellij.platform.dvcs.impl` bundled module, so Gradle now depends on that module.


### 0.6.3 dependency fix

PyCharm 2025.2 does not expose the DVCS implementation as an addressable `bundledModule`. The project now depends on the bundled Git plugin using `bundledPlugin("Git4Idea")`, and `plugin.xml` declares `<depends>Git4Idea</depends>`.


## 0.7.0

The Settings page now uses titled group boxes with shorter labels.

The Account section contains:

- Default account
- Author name

Each GitLab account stores its own optional author name. Selecting another account
loads that account's saved author name. The account username is shown as placeholder
text when the field is blank.

A blank author name means the repository uses the GitLab account username for
`user.name`.


## 0.7.1

- Shows the selected GitLab account directly in the Commit tool window.
- The Commit-window account display is clickable and opens account selection.
- Selecting or clearing an account forces the Commit-window display to refresh.
- Removes the old identity line from the Commit options popup.
- Blank custom author names now fall back to the GitLab account username.


## 0.7.2

Performance changes:

- Account selection no longer scans submodules before opening the dialog.
- Recursive initialized-submodule discovery is deferred until Apply.
- The Commit-window account indicator is cached instead of running Git commands
  on every action-system refresh.
- The account-selection dialog is smaller and contains only information needed
  to make the selection.


## 0.7.3

- Fixes the pre-push account confirmation dialog call after the dialog API was simplified in 0.7.2.
- The pre-push handler now passes the main repository context instead of the full repository collection.


## 0.8.0

Account selection is now local-only:

- No Git Credential Manager lookup.
- No `git credential fill`.
- No GitLab `/api/v4/user` request.
- No automatic profile-email lookup.
- Blank author name uses the GitLab account username.

Selecting an account updates only repository-local state:

- `user.name` when enabled.
- `gitlab.selectedAccount`.
- HTTPS `origin` username.

The old Clear GitLab Account action is now **Restore GitLab URLs**.
It only removes usernames from matching HTTPS origin URLs. It does not
clear the selected account, author name, email, or `.gitmodules`.

Also fixes the pre-push confirmation dialog constructor after the 0.7.2
dialog simplification.
