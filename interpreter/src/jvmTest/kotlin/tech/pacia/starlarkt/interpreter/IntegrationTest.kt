package tech.pacia.starlarkt.interpreter

import kotlinx.io.files.Path
import org.junit.Rule
import org.junit.rules.TestName
import kotlin.test.Ignore
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.fail


abstract class BaseIntegrationTest {
    @get:Rule
    val testName = TestName()

    open val testDataPath: Path = Path("/")

    fun doTest() {
        val testFilePath = Path("/samples", testDataPath.toString(), "${testName.methodName}.star")
        val content =
            this::class.java.getResourceAsStream(testFilePath.toString())?.bufferedReader()?.use { it.readText() }

        if (content == null) throw IllegalStateException("File not found: $testFilePath")

        var expectedLexicalError = ""
        var expectedSyntaxError = ""
        var expectedRuntimeError = ""
        val expectedOutput =
            content.split('\n').filter { line -> line.startsWith('#') }.map { line -> line.removePrefix("# ") }
                .onEach { line ->
                    if (line.startsWith("lexical-error")) {
                        expectedLexicalError += line.substringAfter(": ")
                    } else if (line.startsWith("syntax-error")) {
                        expectedSyntaxError += line.substringAfter(": ")
                    } else if (line.startsWith("runtime-error")) {
                        expectedRuntimeError += line.substringAfter(": ")
                    }
                }.joinToString("\n") { line -> line.substringAfter(": ") }

        val scanner = Scanner(
            src = content,
            onError = { errorMessage -> throw AssertionError(errorMessage) },
        )
        val scan: () -> List<Token> = { scanner.scanTokens() }

        if (expectedLexicalError.isNotEmpty()) {
            val exception = assertFailsWith<AssertionError> { scan() }
            assertEquals(expectedLexicalError, exception.message)
            return
        }

        val tokens = scan()
        val parser = Parser(
            tokens = tokens,
            onError = { errorMessage, cause -> throw AssertionError(errorMessage, cause) },
        )
        val parse: () -> File? = { parser.parse() }

        if (expectedSyntaxError.isNotEmpty()) {
            val exception = assertFailsWith<AssertionError> { parse() }
            assertEquals(expectedSyntaxError, exception.message)
            return
        }

        val actualOutput = StringBuilder()
        val program = parse()
        val evaluator = EvaluatorVisitor(
            onRuntimeError = { errorMessage -> throw AssertionError(errorMessage) },
            onOutput = { text -> actualOutput.append(text) },
        )
        val evaluate: () -> Unit? = { evaluator.interpret(program!!) }

        if (expectedRuntimeError.isNotEmpty()) {
            val exception = assertFailsWith<AssertionError> { str(evaluate()) }
            assertEquals(expectedRuntimeError, exception.message)
            return
        }

        evaluate()
        assertEquals(expectedOutput, actualOutput.toString())
    }
}

@RunWith(Parameterized::class)
abstract class ParametrizedBaseIntegrationTest : BaseIntegrationTest() {
//    val filename: String
//
//    constructor(filename: String) {
//        this.filename = filename
//    }
//
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun data(klass: Class<*>): MutableCollection<Array<Any>> {
            val testCase: Any? = klass.newInstance()
            if (testCase !is FileBasedTestCaseHelper) {
                fail("Parameterized test should implement FileBasedTestCaseHelper")
            }
            
            val testFilePath = Path("/samples", testCase.testDataPath.toString(), "${testName.methodName}.star")
            
            
        val content =
            this::class.java.getResourceAsStream(testFilePath.toString())?.bufferedReader()?.use { it.readText() }
            
            
            return 
        }
    }

    @Test
    fun doSingleTest(){
        
    }
}

class IntegrationTest : BaseIntegrationTest() {

    @Test
    fun bool_compare_1() = doTest()

    @Test
    fun bool_compare_2() = doTest()

    @Test
    fun define_var_bool() = doTest()

    @Test
    fun define_var_int() = doTest()

    @Test
    fun define_var_str() = doTest()

    @Test
    fun expr_1() = doTest()

    @Test
    fun expr_2() = doTest()

    @Test
    fun expr_3() = doTest()

    @Test
    fun expr_4() = doTest()

    @Test
    fun expr_5() = doTest()

    @Test
    fun expr_6() = doTest()

    @Test
    fun expr_7() = doTest()

    @Test
    fun expr_8() = doTest()

    @Test
    fun expr_9() = doTest()

    @Test
    fun expr_10_scanner_err() = doTest()

    @Test
    fun expr_11_parser_err() = doTest()

    @Test
    fun expr_12_parser_err() = doTest()

    @Test
    fun expr_13_runtime_err() = doTest()

    @Test
    fun illegal_token() = doTest()

    @Test
    fun int_compare_1() = doTest()

    @Test
    fun int_compare_1_negate() = doTest()

    @Test
    fun int_compare_2() = doTest()

    @Test
    fun int_compare_2_negate() = doTest()

    @Test
    fun none() = doTest()

    @Test
    fun print_multiple() = doTest()

    @Test
    fun print_multiple_same_line() = doTest()

    @Test
    fun print_quote_double() = doTest()

    @Test
    fun print_quote_single() = doTest()

    @Test
    fun str_concat() = doTest()

    @Test
    fun str_interpolation() = doTest()

    @Test
    fun str_multiply() = doTest()

    @Test
    fun str_unfinished() = doTest()
}

/**
 * Learn more about indentation [here](https://github.com/bartekpacia/starlarkt/issues/6#issuecomment-2708543647).
 */
class IndentsTest : BaseIntegrationTest() {

    override val testDataPath = Path("indentation")

    @Test
    fun broken_outdent_not_matching() = doTest()

    @Test
    fun broken_unexpected_indent() = doTest()

    @Test
    fun pass() = doTest()

    @Test
    fun tabs_and_spaces_mixed() = doTest()
}

class IfTest : BaseIntegrationTest() {
    override val testDataPath = Path("if")

    @Test
    fun if_elif_else() = doTest()

    @Test
    fun if_else() = doTest()

    @Test
    fun if_logical_and() = doTest()

    @Test
    fun if_logical_mixed() = doTest()

    @Test
    fun if_logical_or() = doTest()

    @Test
    fun if_nested_assign() = doTest()

    @Test
    fun single_if_bool() = doTest()

    @Test
    fun single_if_int() = doTest()

    @Test
    fun single_if_str() = doTest()
}

class CallTest : BaseIntegrationTest() {
    override val testDataPath = Path("call")

    @Test
    fun call_1() = doTest()

    @Test
    fun call_2() = doTest()

    @Test
    fun call_3() = doTest()

    @Test
    fun call_4() = doTest()

    @Test
    fun call_5_arg() = doTest()

    @Test
    fun call_6_args_too_few() = doTest()

    @Test
    fun call_7_args_too_many() = doTest()

    @Test
    fun call_8_named() = doTest()

    @Test
    fun call_fibonacci() = doTest()

    @Test
    fun call_string() = doTest()

    @Test
    fun function_to_string_1() = doTest()

    @Test
    fun function_to_string_2() = doTest()

    @Test
    fun functions_compare() = doTest()
}

class LoopsTest : BaseIntegrationTest() {
    override val testDataPath = Path("loops")

    @Test
    fun while_1() = doTest()

    @Test
    fun while_2() = doTest()

    @Test
    fun while_fizz_buzz() = doTest()
}

class MathTest : BaseIntegrationTest() {
    override val testDataPath = Path("math")

    @Ignore // TODO: Implement
    @Test
    fun augmented_ops() = doTest()

    @Test
    fun binary_shift() = doTest()

    @Test
    fun floor_div() = doTest()

    @Test
    fun modulo() = doTest()

    @Ignore
    @Test
    fun modulo_by_zero_fp() = doTest()
}
