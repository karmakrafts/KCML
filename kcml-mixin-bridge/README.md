# KCML Mixin Bridge

The KCML Mixin bridge allows bridging the regular runtime with either  
the Mixin runtime or the Mixin runtime compiler.  
It allows passing values from loader and plugin code up into the compiler agent.

### How to add/expose a runtime value

First, store a constant value into the `MixinBridge` instance.

```kotlin
import dev.karmakrafts.kcml.api.mixin.MixinBridge

fun myRuntimeFunction() {
    MixinBridge.INSTANCE.putConstant("myConstant", "HELLO, WORLD!")
}
```

> Note that any pure Java type may be used here, but using  
> a Kotlin type will cause a fatal runtime exception.

Then, use the value at runtime..

```kotlin
import dev.karmakrafts.kcml.api.mixin.MixinBridge

@DirectMixin(...)
internal class MyMixin {
    @Inject(...)
    fun onTheFunction() {
        // This actually compiles to a call to the bridge
        val runtimeValue = MixinBridge.INSTANCE.getConstant("myConstant")
    }
}
```

..or at compile time using the RT compiler's intrinsic `ConstantTable` API:

```kotlin
import dev.karmakrafts.kcml.api.mixin.ConstantTable

@DirectMixin(...)
internal class MyMixin {
    @Inject(...)
    fun onTheFunction() {
        // This compiles to a single LDC instruction with the string value
        val constantValue = ConstantTable.getString("myConstant")
    }
}
```