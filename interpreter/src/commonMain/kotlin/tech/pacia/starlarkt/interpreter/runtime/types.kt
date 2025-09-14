package tech.pacia.starlarkt.interpreter.runtime

import kotlin.jvm.JvmInline


internal fun Boolean.toStarBool(): StarBool = if (this) StarBool.True else StarBool.False

internal fun String.toStarStr(): StarStr = StarStr(this)

internal fun Int.toStarInt(): StarInt = StarInt(this)

internal fun String.quote(): String = "\"$this\"" // TODO: implement more logic, see syntax/quote.go:236

//region Core interfaces
/**
 * The interface that all types in Starlark must implement.
 *
 * Starlark has 11 [core data types](https://github.com/bazelbuild/starlark/blob/master/spec.md#data-types).
 * An application that embeds the Starlark interpreter may define additional types that behave like Starlark values.
 */
public interface StarValue {
    abstract override fun toString(): String

    /**
     * Returns a string version of this object.
     *
     * See [`object.__str__`](https://docs.python.org/3/reference/datamodel.html#object.__str__) in Python Documentation.
     *
     * @see <a href="https://docs.python.org/3/library/functions.html#func-str">Built-in Functions | str (Python Documentation)</a>
     */
    public val str: StarStr

    /**
     * Return a type of this object.
     *
     * @see <a href="https://docs.python.org/3/library/functions.html#type">Built-in Functions | type (Python Documentation)</a>
     */
    public val type: StarStr


    /**
     * Return a Boolean value, i.e., one of `True` or `False`.
     *
     * @see <a href="https://docs.python.org/3/library/functions.html#bool">Built-in Functions | bool (Python Documentation)</a>
     */
    public val bool: StarBool
}

public interface StarCallable : StarValue {
    public val name: String
    public fun call(
        interpreter: EvaluatorVisitor,
        args: StarTuple,
        kwargs: StarDict,
    ): StarValue
}

/**
 * A data structure of a defined length that contains multiple elements.
 *
 * - Element membership can be tested using the `in` operator.
 * - Elements can be processed in a `for` loop or comprehension
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#collection-types">Collection types (Starlark Spec)</a>
 */
public interface StarCollection : StarValue {
    public fun len(): StarInt
    public fun contains(other: StarValue): StarBool
    public fun iterator(): Iterator<StarValue>
}

/**
 * A [StarCollection] that additionally supports subscript and slicing expressions.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#collection-types">Collection types (Starlark Spec)</a>
 */
public interface StarSequence : StarCollection {
    public operator fun get(index: Int): StarValue
    public fun slice(indices: IntRange): StarSequence
}

/**
 * The interface of types that may have attributes, i.e., fields and methods.
 *
 * Attributes may be read by a dot expression (`y = x.f`).
 *
 * Attribute names may be listed using the [built-in `dir` function][Builtins.dir].
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#dot-expressions">Dot expressions (Starlark Spec)</a>
 */
public interface StarHasAttributes : StarValue {
    public fun attr(name: String): StarValue?
    public fun attrNames(): List<StarValue>
}

//endregion

//region Implementations

/**
 * A distinguished value used to indicate the absence of any other value.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#none">Data types | None (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#the-null-object">Other Built-in Types | The Null Object (Python Documentation)</a>
 */
public object StarNoneValue : StarValue {
    override fun toString(): String = "StarNoneValue"
    override val str: StarStr = "None".toStarStr()
    override val type: StarStr = "NoneType".toStarStr()
    override val bool: StarBool = StarBool.False
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#booleans">Data types | Booleans (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#boolean-type-bool">Boolean Type | bool (Python Documentation)</a>
 */
public sealed class StarBool(public val value: Boolean) : StarValue {
    override fun toString(): String = "StarBoolean:$value"
    override val str: StarStr = (if (value) "True" else "False").toStarStr()
    override val type: StarStr = "bool".toStarStr()
    override val bool: StarBool = this

    public data object True : StarBool(true)
    public data object False : StarBool(false)

    public operator fun not(): StarBool = if (value) False else True
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#integers">Data types | Integers (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#numeric-types-int-float-complex">Numeric Types – int, float, complex (Python Documentation)</a>
 */
@JvmInline
public value class StarInt(
    public val value: Int,
) : StarValue {
    override fun toString(): String = "StarInt:$value"
    override val str: StarStr
        get() = value.toString().toStarStr()
    override val type: StarStr
        get() = "int".toStarStr()
    override val bool: StarBool
        get() = (value != 0).toStarBool()

    public operator fun plus(other: StarInt): StarInt = StarInt(this.value + other.value)
    public operator fun plus(other: StarFloat): StarFloat = StarFloat(this.value + other.value)
    public operator fun minus(other: StarInt): StarInt = StarInt(this.value - other.value)
    public operator fun times(other: StarInt): StarInt = StarInt(this.value * other.value)
    public operator fun times(other: StarFloat): StarFloat = StarFloat(this.value * other.value)
    public operator fun div(other: StarInt): StarInt = StarInt(this.value / other.value)
    public operator fun rem(other: StarInt): StarInt = StarInt(this.value % other.value)
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#floating-point-numbers">Data types | Floating-point numbers (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#numeric-types-int-float-complex">Numeric Types – int, float, complex (Python Documentation)</a>
 */
@JvmInline
public value class StarFloat(
    public val value: Float,
) : StarValue {
    override fun toString(): String = "StarFloat:$value"
    override val str: StarStr
        get() = value.toString().toStarStr()
    override val type: StarStr
        get() = "float".toStarStr()
    override val bool: StarBool
        get() = (value != 0.0f).toStarBool()

    public operator fun plus(other: StarFloat): StarFloat = StarFloat(this.value + other.value)
    public operator fun plus(other: StarInt): StarFloat = StarFloat(this.value + other.value)
    public operator fun minus(other: StarInt): StarFloat = StarFloat(this.value - other.value)
    public operator fun minus(other: StarFloat): StarFloat = StarFloat(this.value - other.value)
    public operator fun times(other: StarFloat): StarFloat = StarFloat(this.value * other.value)
    public operator fun times(other: StarInt): StarFloat = StarFloat(this.value * other.value)
    public operator fun div(other: StarFloat): StarFloat = StarFloat(this.value / other.value)
    public operator fun rem(other: StarFloat): StarFloat = StarFloat(this.value % other.value)
}

/**
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#strings">Data types | Strings (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#text-sequence-type-str">Text Sequence Type | str (Python Documentation)</a>
 */
@JvmInline
public value class StarStr(
    public val value: String,
) : StarValue, StarHasAttributes {
    override fun toString(): String = "StarStr:$value"
    override val str: StarStr
        get() = value.quote().toStarStr()
    override val type: StarStr
        get() = "str".toStarStr()
    override val bool: StarBool
        get() = (value.isNotEmpty()).toStarBool()

    public val length: Int
        get() = value.length

    public operator fun plus(other: StarStr): StarStr = StarStr(this.value + other.value)
    public operator fun get(index: Int): StarStr = StarStr(value[index].toString())

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    public fun len(): StarInt = value.length.toStarInt()

    public fun contains(other: StarValue): StarBool {
        if (other !is StarStr) {
            throw RuntimeError(message = "'in <str>' requires str as left operand, not ${other.type.value}")
        }
        return (other.value in value).toStarBool()
    }

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarStr>> = mapOf(
            "upper" to StarBuiltinFunction("upper") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                return@StarBuiltinFunction fn.receiver.value.uppercase().toStarStr()
            },
            "lower" to StarBuiltinFunction("lower") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                return@StarBuiltinFunction fn.receiver.value.lowercase().toStarStr()
            },
            "capitalize" to StarBuiltinFunction("capitalize") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                return@StarBuiltinFunction if (s.isEmpty()) {
                    "".toStarStr()
                } else {
                    (s.take(1).uppercase() + s.substring(1).lowercase()).toStarStr()
                }
            },
            "title" to StarBuiltinFunction("title") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var newWord = true
                val sb = StringBuilder(s.length)
                for (ch in s) {
                    if (ch.isLetter()) {
                        if (newWord) {
                            sb.append(ch.uppercaseChar())
                            newWord = false
                        } else {
                            sb.append(ch.lowercaseChar())
                        }
                    } else {
                        sb.append(ch)
                        newWord = true
                    }
                }
                return@StarBuiltinFunction sb.toString().toStarStr()
            },
            "islower" to StarBuiltinFunction("islower") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var hasCased = false
                for (ch in s) {
                    if (ch.isLetter()) {
                        hasCased = true
                        if (ch != ch.lowercaseChar()) return@StarBuiltinFunction false.toStarBool()
                    }
                }
                return@StarBuiltinFunction (hasCased && s.any { it.isLetter() }).toStarBool()
            },
            "isupper" to StarBuiltinFunction("isupper") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var hasCased = false
                for (ch in s) {
                    if (ch.isLetter()) {
                        hasCased = true
                        if (ch != ch.uppercaseChar()) return@StarBuiltinFunction false.toStarBool()
                    }
                }
                return@StarBuiltinFunction (hasCased && s.any { it.isLetter() }).toStarBool()
            },
            "istitle" to StarBuiltinFunction("istitle") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                val s = fn.receiver.value
                var hasCased = false
                var newWord = true
                for (ch in s) {
                    if (ch.isLetter()) {
                        hasCased = true
                        if (newWord) {
                            if (ch != ch.uppercaseChar()) return@StarBuiltinFunction false.toStarBool()
                            newWord = false
                        } else {
                            if (ch != ch.lowercaseChar()) return@StarBuiltinFunction false.toStarBool()
                        }
                    } else {
                        newWord = true
                    }
                }
                return@StarBuiltinFunction hasCased.toStarBool()
            },
            // Character classes
            "isalpha" to StarBuiltinFunction("isalpha") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isLetter() }.toStarBool()
            },
            "isdigit" to StarBuiltinFunction("isdigit") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isDigit() }.toStarBool()
            },
            "isalnum" to StarBuiltinFunction("isalnum") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isLetterOrDigit() }.toStarBool()
            },
            "isspace" to StarBuiltinFunction("isspace") { _, fn, _, _ ->
                val s = fn.receiver?.value ?: throw RuntimeError(message = "receiver must not be null")
                if (s.isEmpty()) return@StarBuiltinFunction StarBool.False
                return@StarBuiltinFunction s.all { it.isWhitespace() }.toStarBool()
            },
        )
    }
}


/**
 * A list is a mutable sequence of values.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#lists">Data types | Lists (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#lists">Sequence Types | list (Python Documentation)</a>
 */
@JvmInline
public value class StarList(
    public val contents: MutableList<StarValue> = mutableListOf(),
) : StarValue, StarHasAttributes, StarCollection, StarSequence {
    override fun toString(): String = "StarList:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = "list".toStarStr()
    override val bool: StarBool
        get() = (contents.isNotEmpty()).toStarBool()

    public val size: Int
        get() = contents.size

    private fun toStr(list: List<StarValue>): String {
        return buildString {
            append("[")
            for (i in list.indices) {
                val element = list[i]
                val isLast = i == list.size - 1
                append(element.str.value)
                if (!isLast) append(", ")
            }
            append("]")
        }
    }

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.iterator()

    override operator fun get(index: Int): StarValue = contents[index]

    override fun slice(indices: IntRange): StarSequence = StarList(contents.slice(indices).toMutableList())

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarList>> = mapOf(
            "clear" to StarBuiltinFunction("clear") { _, fn, _, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                fn.receiver.contents.clear()
                return@StarBuiltinFunction StarNoneValue
            },
            "append" to StarBuiltinFunction("append") { _, fn, args, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                fn.receiver.contents.add(args[0])
                return@StarBuiltinFunction StarNoneValue
            },
            "extend" to StarBuiltinFunction("extend") { _, fn, args, _ ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                if (args.size != 1) throw RuntimeError(message = "extend: got ${args.size} arguments, want 1")

                val iterable = args[0] as? StarCollection ?: throw RuntimeError(
                    message = "extend: got ${args[0].type.value}, want iterable",
                )
                for (item in iterable.iterator()) {
                    fn.receiver.contents.add(item)
                }
                return@StarBuiltinFunction StarNoneValue
            },
            "index" to StarBuiltinFunction("index") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                val minArgCount = 1
                val maxArgsCount = 3
                if (args.size !in minArgCount..maxArgsCount) {
                    val quantifier = if (args.size < minArgCount) "least" else "most"
                    val count = if (args.size < minArgCount) minArgCount else maxArgsCount
                    throw RuntimeError(message = "index: got ${args.size} arguments, want at $quantifier: $count")
                }
                val target = args[0]
                val n = receiver.size
                var start = 0
                var end = n
                if (args.size >= 2) {
                    val a1 = args[1]
                    if (a1 !is StarInt) throw RuntimeError(message = "index: for parameter 1: got ${a1.type.value}, want int")
                    start = a1.value
                }
                if (args.size == 3) {
                    val a2 = args[2]
                    if (a2 !is StarInt) throw RuntimeError(message = "index: for parameter 2: got ${a2.type.value}, want int")
                    end = a2.value
                }
                // normalize slice bounds like Python
                var i = if (start < 0) n + start else start
                var j = if (end < 0) n + end else end
                if (i < 0) i = 0
                if (i > n) i = n
                if (j < 0) j = 0
                if (j > n) j = n
                var k = i
                while (k < j) {
                    if (receiver.contents[k] == target) {
                        return@StarBuiltinFunction StarInt(k)
                    }
                    k++
                }
                throw RuntimeError(message = "index: value ${target.str.value} not in list")
            },
            "insert" to StarBuiltinFunction("insert") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                if (args.size != 2) throw RuntimeError(message = "insert: got ${args.size} arguments, want 2")
                val idxVal = args[0]
                if (idxVal !is StarInt) throw RuntimeError(message = "insert: for parameter 1: got ${idxVal.type.value}, want int")
                var i = idxVal.value
                val v = args[1]
                val n = receiver.size
                if (i < 0) i += n
                if (i < 0) i = 0
                if (i > n) i = n
                receiver.contents.add(i, v)
                return@StarBuiltinFunction StarNoneValue
            },
            "pop" to StarBuiltinFunction("pop") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                val n = receiver.size
                val minArgs = 0
                val maxArgs = 1
                if (args.size !in minArgs..maxArgs) {
                    val quantifier = if (args.size < minArgs) "least" else "most"
                    val count = if (args.size < minArgs) minArgs else maxArgs
                    throw RuntimeError(message = "pop: got ${args.size} arguments, want at $quantifier: $count")
                }
                if (n == 0) throw RuntimeError(message = "pop from empty list")
                var i = if (args.size == 1) {
                    val a0 = args[0]
                    if (a0 !is StarInt) throw RuntimeError(message = "pop: for parameter 1: got ${a0.type.value}, want int")
                    a0.value
                } else n - 1
                if (i < 0) i += n
                if (i !in 0..<n) throw RuntimeError(message = "pop index out of range")
                return@StarBuiltinFunction receiver.contents.removeAt(i)
            },
            "remove" to StarBuiltinFunction("remove") { _, fn, args, _ ->
                val receiver = fn.receiver ?: throw RuntimeError(message = "receiver must not be null")
                if (args.size != 1) throw RuntimeError(message = "remove: got ${args.size} arguments, want 1")
                val target = args[0]
                val it = receiver.contents.listIterator()
                while (it.hasNext()) {
                    val idx = it.nextIndex()
                    if (it.next() == target) {
                        receiver.contents.removeAt(idx)
                        return@StarBuiltinFunction StarNoneValue
                    }
                }
                throw RuntimeError(message = "remove: value ${target.str.value} not in list")
            },
        )
    }
}

/**
 * A tuple is an immutable sequence of values.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#tuples">Data types | Tuples (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#tuples">Sequence Types | tuple (Python Documentation)</a>
 */
@JvmInline
public value class StarTuple(
    public val contents: List<StarValue> = listOf(),
) : StarValue, StarHasAttributes, StarCollection, StarSequence {
    override fun toString(): String = "StarTuple:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = "tuple".toStarStr()
    override val bool: StarBool
        get() = (contents.isNotEmpty()).toStarBool()

    public val size: Int
        get() = contents.size

    private fun toStr(list: List<StarValue>): String {
        return buildString {
            append("(")
            list.forEachIndexed { i, element ->
                append(element.str.value)
                val isLast = i == list.size - 1
                if (!isLast) append(", ")
            }
            append(")")
        }
    }

    override fun attr(name: String): StarValue? = null // Tuples have no methods.

    override fun attrNames(): List<StarValue> = emptyList()

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.iterator()

    override operator fun get(index: Int): StarValue = contents[index]

    override fun slice(indices: IntRange): StarSequence = StarTuple(contents.slice(indices))
}


/**
 * A dictionary is a mutable mapping from keys to values.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#dictionaries">Data types | Dictionaries (Starlark Spec)</a>
 * @see <a href="https://docs.python.org/3/library/stdtypes.html#mapping-types-dict">Mapping Types | dict (Python Documentation)</a>
 */
@JvmInline
public value class StarDict(
    // Map keys must be hashable.
    // In Starlark, hashable values include None, Booleans, numbers, strings, and bytes, and tuples composed from hashable values.
    // Most mutable values, such as lists, dictionaries, and sets, are not hashable, unless they are frozen.
    // Attempting to use a non-hashable value as a key in a dictionary results in a dynamic error.
    // Idea: check hashability at insertion time.
    public val contents: MutableMap<StarValue, StarValue> = mutableMapOf(), // TODO: Make sure it preserves insertion order
) : StarValue, StarHasAttributes, StarCollection {
    override fun toString(): String = "StarDict:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = StarStr("dict")
    override val bool: StarBool
        get() = contents.isNotEmpty().toStarBool()

    private fun toStr(map: Map<StarValue, StarValue>): String {
        return buildString {
            append("{")
            map.entries.forEachIndexed { i, (k, v) ->
                append(k.str.value)
                append(": ")
                append(v.str.value)
                if (i < map.size - 1) {
                    append(", ")
                }
            }
            append("}")
        }
    }

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.keys.iterator()

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarDict>> = mapOf(
            "clear" to StarBuiltinFunction("clear") { _, fn, args, kwargs ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                if (args.contents.isNotEmpty()) throw RuntimeError(message = "clear: got ${args.size} arguments, want 0")
                if (kwargs.contents.isNotEmpty()) throw RuntimeError(message = "clear: unexpected keyword arguments")
                fn.receiver.contents.clear()
                return@StarBuiltinFunction StarNoneValue
            },
        )
    }
}

@JvmInline
public value class StarSet(
    public val contents: MutableSet<StarValue> = mutableSetOf(),
) : StarValue, StarHasAttributes, StarCollection {
    override fun toString(): String = "StarSet:$contents"
    override val str: StarStr
        get() = toStr(contents).toStarStr()
    override val type: StarStr
        get() = "set".toStarStr()
    override val bool: StarBool
        get() = (contents.isNotEmpty()).toStarBool()

    private fun toStr(set: Set<StarValue>): String {
        return buildString {
            append("(")
            set.forEachIndexed { i, element ->
                append(element.str.value)
                val isLast = i == set.size - 1
                if (!isLast) append(", ")
            }
            append(")")
        }
    }

    override fun attr(name: String): StarValue {
        val function = methods[name] ?: throw RuntimeError(message = "attribute '$name' not found in '${this}'")
        return function.bindReceiver(this)
    }

    override fun attrNames(): List<StarValue> = attrNames(methods)

    override fun len(): StarInt = contents.size.toStarInt()

    override fun contains(other: StarValue): StarBool = (other in contents).toStarBool()

    override fun iterator(): Iterator<StarValue> = contents.iterator()

    public companion object {
        public val methods: Map<String, StarBuiltinFunction<StarSet>> = mapOf(
            "clear" to StarBuiltinFunction("clear") { _, fn, args, kwargs ->
                if (fn.receiver == null) throw RuntimeError(message = "receiver must not be null")
                if (args.contents.isNotEmpty()) throw RuntimeError(message = "clear: got ${args.size} arguments, want 0")
                if (kwargs.contents.isNotEmpty()) throw RuntimeError(message = "clear: unexpected keyword arguments")
                fn.receiver.contents.clear()
                return@StarBuiltinFunction StarNoneValue
            },
        )
    }
}

/**
 * Function implemented in Starlark.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#functions">Data types | Functions (Starlark Spec)</a>
 */
public class StarFunction(
    public override val name: String,
    private val implementation: (interpreter: EvaluatorVisitor, args: StarTuple, kwargs: StarDict) -> StarValue,
) : StarValue, StarCallable {
    override fun toString(): String = "Function:$name"
    override val str: StarStr = "<function $name>".toStarStr()
    override val type: StarStr = "function".toStarStr()
    override val bool: StarBool = StarBool.True

    override fun call(
        interpreter: EvaluatorVisitor,
        args: StarTuple,
        kwargs: StarDict,
    ): StarValue = implementation(interpreter, args, kwargs)
}

/**
 * Function or method implemented by the interpreter or host application (i.e., not implemented in Starlark).
 *
 * Also known as `builtin_function_or_method`.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#built-in-functions">Data types | Built-in functions (Starlark Spec)</a>
 */
public class StarBuiltinFunction<T : StarValue>(
    public override val name: String,
    public val receiver: T? = null,
    private val implementation: (
        interpreter: EvaluatorVisitor, fn: StarBuiltinFunction<T>, args: StarTuple, kwargs: StarDict,
    ) -> StarValue,
    /**
     * A receiver for bound methods, for example `"some_string".startswith`.
     */
) : StarValue, StarCallable {
    override fun toString(): String = "StarBuiltinFunction:$name"
    override val str: StarStr = "<built-in function $name>".toStarStr()
    override val type: StarStr = "builtin_function_or_method".toStarStr()
    override val bool: StarBool = StarBool.True

    override fun call(
        interpreter: EvaluatorVisitor,
        args: StarTuple,
        kwargs: StarDict,
    ): StarValue {
        return implementation(interpreter, this, args, kwargs)
    }

    /**
     * Returns a new builtin value representing a method closure – a built-in function bound to a receiver value.
     *
     * In the example below,
     * the value of `f` is the `string.index` built-in method bound to the receiver value "abc":
     *
     * ```plaintext
     * f = "abc".index
     * f("a")
     * f("b")
     * ```
     */
    public fun bindReceiver(receiver: T): StarBuiltinFunction<T> {
        return StarBuiltinFunction(name, receiver, implementation)
    }
}

/**
 * A special object returned by the built-in `range` function.
 *
 * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#range">range (Starlark Spec)</a>
 */
internal class StarRange(
    private val end: Int,
    private val start: Int = 0,
    private val step: Int = 1,
) : StarValue, StarCollection {
    override fun toString(): String = "StarRange:${buildRange()}"
    override val str: StarStr = "range${buildRange()}".toStarStr()
    override val type: StarStr = "range".toStarStr()
    override val bool: StarBool =
        StarBool.True // FIXME: "The truth value of a range value is True if its length is non-zero."

    val progression: IntProgression
        get() = (start..<end step step)

    override fun len(): StarInt = progression.count().toStarInt()

    override fun contains(other: StarValue): StarBool {
        if (other !is StarInt) {
            throw RuntimeError(message = "'in <range>' requires int as left operand, not ${other.type.value}")
        }
        return (other.value in progression).toStarBool()
    }

    override fun iterator(): Iterator<StarValue> {
        val iterator = progression.iterator()
        return object : Iterator<StarValue> {
            override fun next(): StarValue = iterator.next().toStarInt()
            override fun hasNext(): Boolean = iterator.hasNext()
        }
    }

    private fun buildRange(): String {
        return if (start != 0 && step != 1) "($start, $end, $step)"
        else if (start != 0) "($start, $end)"
        else "($end)"
    }
}

//endregion
