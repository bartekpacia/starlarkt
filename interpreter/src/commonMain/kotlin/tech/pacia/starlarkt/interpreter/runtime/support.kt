package tech.pacia.starlarkt.interpreter.runtime

import kotlin.jvm.JvmStatic

public data class Module(
    // TODO: add name?
    public val globals: Map<String, StarValue>,
) {
    public companion object {
        @JvmStatic
        public val EMPTY: Module = Module(emptyMap())
    }
}

internal inline fun <reified T : StarValue> starTypeName(): String = when (T::class) {
    StarInt::class -> "int"
    StarFloat::class -> "float"
    StarStr::class -> "str"
    StarBool::class -> "bool"
    StarTuple::class -> "tuple"
    StarList::class -> "list"
    StarFunction::class -> "function"
    StarBuiltinFunction::class -> "builtin_function_or_method"
    StarRange::class -> "range"
    else -> "unknown" // See KT-80751
}

internal inline fun <reified T : StarValue> extractArg(args: StarTuple, index: Int): T {
    return args.contents[index] as? T ?: throw RuntimeError(
        message = "range: for parameter ${index + 1}: got ${args.contents[index].type.value}, want ${starTypeName<T>()}",
    )
}

internal fun subscriptIndex(idx: Int, size: Int): Int {
    if (idx < 0) {
        return size + idx
    } else if (idx >= size) {
        throw RuntimeError(message = "index $idx out of range [${-size}:${size - 1}]")
    }
    return idx
}

internal fun attrNames(values: Map<String, StarValue>): List<StarStr> {
    return values.map { value -> value.key.toStarStr() }.sortedBy { name -> name.value }
}
