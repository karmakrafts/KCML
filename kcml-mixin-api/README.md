# KCML Mixin API

This module exposes the KCML Mixin API for JVM (K2) targets.  
It may be used by plugins as it is re-exported by `kcml-plugin-api`'s K2 target.

> Note that Mixins should be used sparingly and only as a last resort,
> if KCML does not offer the required hooks out of the box.  
> **If you are missing functionality in the KCML plugin API, consider opening an issue,
> and we can most likely offer it first hand.**

### How to write a Mixin

```kotlin
@DirectMixin(TheTargetClass::class)
@RewriteAccess(Opcodes.ACC_PUBLIC) // Make the class public and non-final
internal class MyMixin {
    // Inject code into a function
    @Inject("<init>")
    fun onInit() {
        println("I am injected into the constructor body!")
    }
    
    // Inject code into a function and return a value from it or capture locals
    @Inject("theTargetFunction")
    fun onTheTargetFunction(
        @Capture myParam: Int,
        @Capture myLocal: String,
        context: ReturnContext<String>
    ) {
        if(myParam == 42 && myLocal.isNotBlank()) {
            context.returnFromTarget("BOOM!")
        }
    }
}
```

### How it works

The KCML compiler agent contains an OW2 ASM based runtime compiler for handling mixins on the fly
during class loading (or instrumentation in that context).  

Mixin classes are parsed into runtime state machines/representations before being applied to a given class.