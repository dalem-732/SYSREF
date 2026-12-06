# jpackage Linux installer resources

These files are passed to `jpackage --resource-dir` when building `.deb` and `.rpm`.
They are the default templates from the Temurin 17 `jdk.jpackage` module
(`template.postinst`, `template.prerm`, `template.spec`), with only the
changes needed so a package upgrade does not delete the application menu entry.

Placeholders such as `APPLICATION_PACKAGE` and `DESKTOP_COMMANDS_INSTALL` must
be kept: `jpackage` substitutes them.

## What was changed

- `prerm`: run `DESKTOP_COMMANDS_UNINSTALL` only on `remove`, not on `upgrade`.
- `sysref.spec`:
  - `%preun` uninstalls the menu entry only when `"$1" = 0` (full removal).
  - `%posttrans` runs `DESKTOP_COMMANDS_INSTALL` again so an upgrade from a
    package whose old `%preun` still has no guard (SYSREF 1.6.0 and earlier)
    restores the shortcut after that old scriptlet has removed it.
- `postinst` is the unchanged default (`configure` already reinstalls the menu).

If the JDK used in CI changes, re-copy the templates from
`$JAVA_HOME/jmods/jdk.jpackage.jmod` and re-apply the same edits.

The resource names (`postinst`, `prerm`, `sysref.spec`) are what `jpackage`
looks up in `--resource-dir`. The RPM spec name must match `linux.packageName`.
