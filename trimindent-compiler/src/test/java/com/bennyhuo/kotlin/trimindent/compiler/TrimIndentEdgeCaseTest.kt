package com.bennyhuo.kotlin.trimindent.compiler

import com.bennyhuo.kotlin.compiletesting.extensions.module.IR_OUTPUT_TYPE_KOTLIN_LIKE_JC
import com.bennyhuo.kotlin.compiletesting.extensions.module.KotlinModule
import com.bennyhuo.kotlin.compiletesting.extensions.module.checkResult
import com.bennyhuo.kotlin.compiletesting.extensions.source.TextBasedModuleInfoLoader
import com.bennyhuo.kotlin.trimindent.BuildConfig
import com.tschuchort.compiletesting.KotlinCompilation
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCompilerApi::class)
class TrimIndentEdgeCaseTest {

    @Test
    fun minCommonIndentHandlesEmptyBlankAndMixedIndentLines() {
        assertEquals(0, emptyList<String>().minCommonIndent())
        assertEquals(0, listOf("", "   ", "\t").minCommonIndent())
        assertEquals(2, listOf("", "  a", "    b", " ").minCommonIndent())
        assertEquals(0, listOf("zero", "    four").minCommonIndent())
        assertEquals(2, listOf("\t\ta", "\t\t\tb").minCommonIndent())
    }

    @Test
    fun commandLineProcessorMetadataMatchesBuildConfig() {
        val processor = TrimIndentCommandLineProcessor()
        assertEquals(BuildConfig.KOTLIN_PLUGIN_ID, processor.pluginId)
        assertTrue(processor.pluginOptions.isEmpty())
    }

    @Test
    fun emptyBlankSingleLineAndTabLiteralsMatchRuntimeTrimIndent() {
        val loader = TextBasedModuleInfoLoader(
            """
            // SOURCE
            // FILE: EdgeLiterals.kt [EdgeLiteralsKt#main]
            val emptyStr = "".trimIndent()
            val blankTwoLines = "   \n   ".trimIndent()
            val singleLine = "   hello".trimIndent()
            val tabs = "\t\tline1\n\t\t\tline2".trimIndent()
            val shortBlank = "    a\n  \n    b".trimIndent()

            fun main() {
                println("empty=[${'$'}emptyStr]")
                println("blank=[${'$'}blankTwoLines]")
                println("single=[${'$'}singleLine]")
                println("tabs=[${'$'}tabs]")
                println("shortBlank=[${'$'}shortBlank]")
            }
            // EXPECT
            // FILE: EdgeLiteralsKt.main.stdout
            empty=[]
            blank=[]
            single=[hello]
            tabs=[line1
            	line2]
            shortBlank=[a

            b]
            """.trimIndent()
        )

        val module = KotlinModule(
            loader.loadSourceModuleInfos().single(),
            compilerPluginRegistrars = listOf(TrimIndentCompilerPluginRegistrar())
        )
        module.checkResult(
            loader.loadExpectModuleInfos().single(),
            checkExitCode = true,
            executeEntries = true,
            checkGeneratedIr = true,
            irOutputType = IR_OUTPUT_TYPE_KOTLIN_LIKE_JC
        )

        // Verify compile-time folding: IR should no longer call trimIndent() on literal constants.
        val irText = module.irTransformedSourceDir.resolve("EdgeLiterals.kt.ir").readText()
        assertFalse(irText.contains("trimIndent("), "Expected compile-time folding of literal trimIndent calls:\n$irText")
    }

    @Test
    fun customTrimIndentAndNonLiteralReceiversAreNotTransformed() {
        val loader = TextBasedModuleInfoLoader(
            """
            // SOURCE
            // FILE: NonTargets.kt [custom.NonTargetsKt#main]
            package custom

            class Wrapper(private val raw: String) {
                fun trimIndent(): String = "member:${'$'}raw"
            }

            fun Int.trimIndent(): String = "int:${'$'}this"

            fun dynamicTrim(input: String): String = input.trimIndent()

            fun main() {
                println(Wrapper("  hi").trimIndent())
                println(42.trimIndent())
                println(dynamicTrim("    a\n    b"))
            }
            // EXPECT
            // FILE: custom.NonTargetsKt.main.stdout
            member:  hi
            int:42
            a
            b
            """.trimIndent()
        )

        val module = KotlinModule(
            loader.loadSourceModuleInfos().single(),
            compilerPluginRegistrars = listOf(TrimIndentCompilerPluginRegistrar())
        )
        module.checkResult(
            loader.loadExpectModuleInfos().single(),
            checkExitCode = true,
            executeEntries = true
        )
    }

    @Test
    fun pureExpressionConcatenationAndNestedTrimIndentWorkCorrectly() {
        val loader = TextBasedModuleInfoLoader(
            """
            // SOURCE
            // FILE: Templates.kt [TemplatesKt#main]
            fun joinOnly(a: String, b: String): String = "${'$'}a${'$'}b".trimIndent()

            val nested = ""${'"'}
                outer-start
                  ${'$'}{
                      ""${'"'}
                          inner-1
                            inner-2
                      ""${'"'}.trimIndent()
                  }
                outer-end
            ""${'"'}.trimIndent()

            fun main() {
                println(joinOnly("    x\n", "    y"))
                println(nested)
            }
            // EXPECT
            // FILE: TemplatesKt.main.stdout
            x
            y
            outer-start
              inner-1
                inner-2
            outer-end
            """.trimIndent()
        )

        val module = KotlinModule(
            loader.loadSourceModuleInfos().single(),
            compilerPluginRegistrars = listOf(TrimIndentCompilerPluginRegistrar())
        )
        module.checkResult(
            loader.loadExpectModuleInfos().single(),
            checkExitCode = true,
            executeEntries = true
        )
    }
}
