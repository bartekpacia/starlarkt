package tech.pacia.starlarkt.interpreter.runtime

public object Builtins {
    public val str: StarBuiltinFunction<Nothing> = StarBuiltinFunction("str", null) { _, _, args, _ ->
        val argCount = 1
        if (args.size != argCount) throw RuntimeError(
            message = "str: got ${args.size} arguments, want $argCount",
        )
        return@StarBuiltinFunction args.contents.first().str
    }

    /**
     * Returns a string representation of the argument.
     * All strings in the result are double-quoted.
     *
     * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#repr">repr (Starlark Spec)</a>
     * @see <a href="https://docs.python.org/3/library/functions.html#repr">Built-in Functions | repr (Python Documentation)</a>
     * @see <a href="https://docs.python.org/3/reference/datamodel.html#object.__repr__"><code>object.__repr__</code> (Python Documentation)</a>
     */
    public val repr: StarBuiltinFunction<Nothing> = StarBuiltinFunction("repr", null) { _, _, args, _ ->
        val argCount = 1
        if (args.size != argCount) throw RuntimeError(
            message = "repr: got ${args.size} arguments, want $argCount",
        )
        val arg = args.contents.first()
        return@StarBuiltinFunction arg.str
    }


    /**
     * Returns a string describing the type of the argument.
     *
     * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#type">type (Starlark Spec)</a>
     * @see <a href="https://docs.python.org/3/library/functions.html#type">Built-in Functions | repr (Python Documentation)</a>
     */
    public val type: StarBuiltinFunction<Nothing> = StarBuiltinFunction("type", null) { _, _, args, _ ->
        val argCount = 1
        if (args.size != argCount) throw RuntimeError(
            message = "type: got ${args.size} arguments, want $argCount",
        )
        return@StarBuiltinFunction args.contents.first().type
    }

    /**
     * Returns a new sorted list with the names of the [attributes][StarHasAttributes] of its operand.
     *
     * @see <a href="https://github.com/bazelbuild/starlark/blob/master/spec.md#dir">dir (Starlark Spec)</a>
     * @see <a href="https://docs.python.org/3/library/functions.html#dir">Built-in Functions | dir (Python Documentation)</a>
     */
    public val dir: StarBuiltinFunction<Nothing> = StarBuiltinFunction("dir", null) { _, _, args, _ ->
        val argCount = 1
        if (args.size != argCount) throw RuntimeError(
            message = "dir: got ${args.size} arguments, want $argCount",
        )
        val value = args.contents.first()
        val attrs = mutableListOf<StarValue>()
        if (value is StarHasAttributes) attrs.addAll(value.attrNames())
        return@StarBuiltinFunction StarList(contents = attrs)
    }

    public val set: StarBuiltinFunction<Nothing> = StarBuiltinFunction("set", null) { _, _, args, kwargs ->
        val maxArgCount = 1
        if (kwargs.contents.isNotEmpty()) throw RuntimeError(message = "set: unexpected keyword arguments")
        if (args.size > maxArgCount) throw RuntimeError(
            message = "set: got ${args.size} arguments, want at most $maxArgCount",
        )
        val contents = mutableSetOf<StarValue>()
        if (args.size == 1) {
            val arg = args[0] as? StarCollection ?: throw RuntimeError(
                message = "set: for parameter 1: got ${args[0].type.str.value}, want iterable"
            )
            for (item in arg.iterator()) {
                contents.add(item)
            }
        }
        return@StarBuiltinFunction StarSet(contents = contents)
    }

    public val range: StarBuiltinFunction<Nothing> = StarBuiltinFunction("range", null) { _, _, args, _ ->
        val minArgCount = 1
        val maxArgCount = 3

        when (args.size) {
            minArgCount -> {
                return@StarBuiltinFunction StarRange(end = extractArg<StarInt>(args, 0).value)
            }

            2 -> {
                return@StarBuiltinFunction StarRange(
                    start = extractArg<StarInt>(args, 0).value,
                    end = extractArg<StarInt>(args, 1).value,
                )
            }

            maxArgCount -> {
                return@StarBuiltinFunction StarRange(
                    start = extractArg<StarInt>(args, 0).value,
                    end = extractArg<StarInt>(args, 1).value,
                    step = extractArg<StarInt>(args, 2).value,
                )
            }

            else -> {
                val quantifier = if (args.size < minArgCount) "least" else "most"
                val argCount = if (args.size < minArgCount) minArgCount else maxArgCount
                throw RuntimeError(
                    message = "range: got ${args.size} arguments, want at $quantifier: $argCount",
                )
            }
        }
    }
}

