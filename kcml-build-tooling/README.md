# KCML Build Tooling

A collection of mostly AI generated code with Gradle  
tasks and utils used for building KCML or generating code.

> **Note:** If AI is used to generate code, please keep functions at a reasonable size
> and don't stuff 10 different classes into one `kt` file.

The `GenerateFirTreeInterfaces` and `GenerateK2FirTree` tasks generate the
public FIR interfaces and their K2 wrappers from `FirTreeModel.kt`. Change the
model rather than editing generated files. The FIR modules run their generators
automatically when compiling or packaging sources.