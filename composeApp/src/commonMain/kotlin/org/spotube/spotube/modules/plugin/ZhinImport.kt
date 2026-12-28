// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.plugin

internal val zhinIOS get() = org.spotube.spotube.getPlatform().type == org.spotube.spotube.PlatformType.IOS

internal fun PluginManagerStates.Data.zhinDefault(ability: PluginAbility): PluginEntry? =
    ZhinCatalog.entries.filter { it.ability == ability }.firstNotNullOfOrNull { it.installedIn(this) }
        ?: plugins.firstOrNull { it.isBuiltIn && ability in it.abilities }

internal data class ZhinRepository(val owner: String, val repo: String, val tag: String?, val asset: String?) {
    fun packageUrl(releases: List<GitHubRelease>): String? = asset ?: releases.asSequence()
        .filter { !it.draft && if (tag == null) !it.prerelease else it.tagName == tag }
        .flatMap { it.assets.asSequence() }
        .filter { it.name.endsWith(".smplug", true) }
        .map { it.browserDownloadUrl }
        .firstOrNull { url ->
            val source = parse(url)
            source?.asset != null && source.owner.equals(owner, true) && source.repo.equals(repo, true)
        }

    companion object {
        private val slug = Regex("[a-zA-Z0-9_-][a-zA-Z0-9_.-]{0,99}")
        fun parse(input: String): ZhinRepository? {
            val url = input.trim().substringBefore('?').substringBefore('#').trimEnd('/')
            if (!url.startsWith("https://github.com/")) return null
            val path = url.removePrefix("https://github.com/").split('/')
            if (path.size < 2 || path.any { !slug.matches(it) || it.endsWith('.') }) return null
            val owner = path.first()
            val repo = path[1].removeSuffix(".git")
            val rest = path.drop(2)
            return when {
                rest.isEmpty() || rest == listOf("releases") || rest == listOf("releases","latest") ->
                    ZhinRepository(owner, repo, null, null)
                rest.size == 3 && rest.take(2) == listOf("releases","tag") ->
                    ZhinRepository(owner, repo, rest.last(), null)
                rest.size == 4 && rest[0] == "releases" && rest.last().endsWith(".smplug", true)
                    && (rest[1] == "download" || (rest[1] == "latest" && rest[2] == "download")) ->
                    ZhinRepository(owner, repo, null, url)
                else -> null
            }
        }
    }
}
