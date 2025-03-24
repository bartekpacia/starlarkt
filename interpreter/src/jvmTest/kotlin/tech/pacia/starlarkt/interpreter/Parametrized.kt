package tech.pacia.starlarkt.interpreter

interface FileBasedTestCaseHelper {
    val testDataPath: String
}

//import org.junit.runner.Runner
//import org.junit.runners.model.FrameworkMethod
//import org.junit.runners.parameterized.BlockJUnit4ClassRunnerWithParametersFactory
//import org.junit.runners.parameterized.ParametersRunnerFactory
//import java.lang.reflect.Constructor
//
//
//class Parameterized(klass: Class<*>?) : org.junit.runners.Parameterized(klass) {
//    @Retention(AnnotationRetention.RUNTIME)
//    @Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
//    annotation class Parameters(val name: String = "{index}")
//
//    private var l: MutableList<Runner?>? = null
//
//    init {
//        val parametersMethod: FrameworkMethod? = this.parametersMethod
//        if (parametersMethod != null) {
//            val parameters: Parameters = parametersMethod.getAnnotation(Parameters::class.java)
//            val runnersFactory = Class.forName("org.junit.runners.Parameterized\$RunnersFactory")
//            val constructorRunnersFactory: Constructor<*> = runnersFactory.getDeclaredConstructor(Class::class.java)
//            constructorRunnersFactory.setAccessible(true)
//            val runnersFactoryObj: Any? = constructorRunnersFactory.newInstance(klass)
//            val declaredMethod = runnersFactory.getDeclaredMethod(
//                "createRunnersForParameters",
//                Iterable::class.java,
//                String::class.java,
//                ParametersRunnerFactory::class.java
//            )
//            declaredMethod.setAccessible(true)
//            l = declaredMethod.invoke(
//                runnersFactoryObj,
//                allParameters(klass, parametersMethod),
//                parameters.name,
//                BlockJUnit4ClassRunnerWithParametersFactory::class.java.newInstance()
//            ) as MutableList<Runner?>?
//        }
//    }
//
//
//    override fun getChildren(): MutableList<Runner?>? {
//        return l
//    }
//
//    @get:Throws(Exception::class)
//    private val parametersMethod: FrameworkMethod?
//        get() {
//            val methods = testClass.getAnnotatedMethods(Parameters::class.java)
//            for (each in methods) {
//                if (each.isStatic && each.isPublic) {
//                    return each
//                }
//            }
//
//            return null
//        }
//
//    companion object {
//        @Throws(Throwable::class)
//        private fun allParameters(klass: Class<*>?, parametersMethod: FrameworkMethod): Iterable<Array<Any?>?> {
//            val parameters = parametersMethod.invokeExplosively(null, klass)
//            if (parameters is Iterable<*>) {
//                return parameters as Iterable<Array<Any?>?>
//            } else {
//                throw IllegalArgumentException("Wrong return type")
//            }
//        }
//    }
//}
