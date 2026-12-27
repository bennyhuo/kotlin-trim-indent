package com.bennyhuo.kotlin.trimindent.gradle

import com.bennyhuo.kotlin.trimindent.BuildConfig
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Test
import kotlin.test.assertEquals

class TrimIndentGradlePluginTest {

    @Test
    fun pluginMetadataAndApplyWorkAsExpected() {
        val project = ProjectBuilder.builder().build()
        val plugin = TrimIndentGradlePlugin()
        plugin.apply(project)

        assertEquals(BuildConfig.KOTLIN_PLUGIN_ID, plugin.getCompilerPluginId())
        val artifact = plugin.getPluginArtifact()
        assertEquals(BuildConfig.KOTLIN_PLUGIN_GROUP, artifact.groupId)
        assertEquals(BuildConfig.KOTLIN_PLUGIN_NAME, artifact.artifactId)
        assertEquals(BuildConfig.KOTLIN_PLUGIN_VERSION, artifact.version)
    }
}
