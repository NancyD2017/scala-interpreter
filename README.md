# scala-interpreter

A small lambda-calculus interpreter with Hindley-Milner type inference, written in Scala 3. The language is intentionally minimal — lambdas, `let` / `let rec`, `if`, integers, booleans, and a handful of operators — but the type system does proper parametric polymorphism via Algorithm W.

The codebase is around 700 lines of Scala (including tests). You can read all of it in an afternoon.

## What's in here

The interpreter is structured as a classic pipeline:

```
source  →  Lexer  →  Parser  →  TypeChecker  →  Evaluator  →  value
                       AST       (Algorithm W)
```

Each stage lives in its own file under `src/main/scala/interpreter/`. No parser combinators, no cats-effect, no friction — just hand-written code you can follow top to bottom.

## Project layout

```
src/
├── main/scala/interpreter/
│   ├── Expr.scala          AST
│   ├── Token.scala         tokens
│   ├── Type.scala          Type enum + TypeEnv alias
│   ├── Scheme.scala        ∀-quantified type schemes
│   ├── TypeVarGen.scala    fresh type-variable supply + shared substitution
│   ├── Value.scala         runtime values
│   ├── Lexer.scala         hand-written tokenizer
│   ├── Parser.scala        recursive-descent parser
│   ├── TypeChecker.scala   Algorithm W (imperative style)
│   ├── Evaluator.scala     tree-walking interpreter
│   └── Main.scala          REPL
└── test/scala/interpreter/
    ├── ParserTest.scala
    ├── TypeInferenceTest.scala
    ├── TypeCheckerTest.scala
    └── EvaluatorTest.scala
```

91 tests in total, all on munit.

## Getting started

You need JDK 17+ and sbt. The project targets Scala 3.

```bash
sbt test      # run the test suite
sbt run       # start the REPL
```

The test dependency is munit (`org.scalameta::munit`).

## The language

### Syntax

```
expr   ::=  "let" name "=" expr "in" expr
          | "let" "rec" name "=" expr "in" expr
          | "fun" name+ "->" expr
          | "if" expr "then" expr "else" expr
          | cmp

cmp    ::=  add  (("==" | "!=" | "<" | ">") add)?       -- non-associative
add    ::=  mul  (("+" | "-") mul)*                     -- left-associative
mul    ::=  app  (("*" | "/") app)*                     -- left-associative
app    ::=  atom atom*                                  -- left-associative
atom   ::=  NUM | "true" | "false" | name | "(" expr ")"
```

A few things worth knowing:

- **Application binds tighter than `*`.** `f x * 2` parses as `(f x) * 2`. This is the ML convention and keeps curried calls uncluttered.
- **Multi-parameter lambdas desugar to curried form.** `fun x y -> x * y` becomes `fun x -> fun y -> x * y`.
- **Comparisons are non-associative.** `1 < 2 < 3` is a parse error, not `(1 < 2) < 3`.
- **There is no unary minus.** `-5` does not parse; use `0 - 5` if you need it.
- **No comments, no strings, no floats.** The surface area is deliberately tiny.

### Operator precedence (lowest to highest)

```
let / let rec / fun / if          forms
== != < >                         comparison (non-associative)
+ -                               additive (left-associative)
* /                               multiplicative (left-associative)
application                       juxtaposition (left-associative)
atoms                             literals, variables, parens
```

### Examples

```
1 + 2 * 3                              => 7
(1 + 2) * 3                            => 9
10 - 3 - 2                             => 5   (left-assoc)

let x = 10 in x + 5                    => 15
let add = fun x y -> x + y in add 2 3  => 5   (curried)

if 1 < 2 then 100 else 200             => 100
if true then 1 else 2                  => 1

let rec fact = fun n ->
  if n == 0 then 1 else n * fact (n - 1)
in fact 5                              => 120
```

### Types

The type system has only four forms:

```
Int                  integer
Bool                 boolean
TVar(id)             a type variable (printed as T0, T1, ...)
TFun(from, to)       function type, right-associative:
                     Int -> Int -> Int  =  Int -> (Int -> Int)
```

Schemes add quantification on top: `Scheme(vars, t)` represents `∀ vars. t`. They only show up at `let` / `let rec` bindings.

## REPL

Launch with `sbt run`. The prompt is `λ>`.

```
scala-interpreter with type inference (Hindley-Milner)
Insert your expression or ':quit' to exit
Use ':let name = expr' to save a binding for later lines
Use ':env' to see saved bindings

λ> 1 + 2 * 3
   => 7 : Int

λ> fun x -> x
   => <fun x -> ...> : T0 -> T0

λ> :let id = fun x -> x
   id : T0 -> T0 = <fun x -> ...>

λ> id 42
   => 42 : Int

λ> id true
   => true : Bool

λ> :env
   id : forall T0. T0 -> T0

λ> :quit
see you!
```

Three commands:

- `:let name = expr` — bind a name at the top level. Its type is generalized, so it stays polymorphic across later lines.
- `:env` — print the current type environment.
- `:quit` — exit.

Anything else is parsed, type-checked, evaluated, and printed as `=> value : type`. Errors are caught and shown as `Error: ...` without leaving the REPL.

## How Type Inference Works

This is the interesting part. The implementation follows **Algorithm W** — the classic Hindley-Milner inference algorithm — but in an imperative style. Instead of threading `(Type, Substitution)` through every recursive call, the current substitution is kept in a mutable `SubstBox` and updated in place via `unifyM`. Same algorithm, less ceremony.

### Types and type schemes

Every type is one of:

```
Int              TInt
Bool             TBool
TVar(id)         a fresh type variable, e.g. T0, T1, ...
TFun(a, b)       function from a to b
```

A **type scheme** is `Scheme(vars, t)` — meaning `∀vars. t`. The difference between a type and a scheme is what makes let-polymorphism work:

- A `Type` is *monomorphic*: every occurrence of `TVar(0)` refers to the same type.
- A `Scheme(List(0), TVar(0) -> TVar(0))` is `∀T0. T0 -> T0`: each use can pick a *fresh* `T0`.

### The four moving pieces

#### 1. `unify(t1, t2)` — Robinson unification

Given two types, produce a substitution that makes them equal. Both types are walked in parallel, resolving variables against the current substitution as we go.

```
unify(Int, Int)               =  { }                         (already equal)
unify(T0, Int)                =  { T0 ↦ Int }
unify(T0 -> T0, Int -> Bool)  =  fails  (T0 can't be Int and Bool at once)
unify(Int -> T0, T1 -> Bool)  =  { T1 ↦ Int, T0 ↦ Bool }
unify(T0, T0 -> Int)          =  { T0 ↦ T0 -> Int }          (see limitations)
```

The last case is the classic "infinite type" situation. A production compiler would reject it via an **occurs-check**; this implementation skips the check for simplicity (see "Known limitations" below).

#### 2. `instantiate(scheme)` — use a polymorphic binding

Replace each quantified variable in a scheme with a fresh `TVar`. This is what happens every time you *use* a `let`-bound name:

```
scheme:        ∀T0. T0 -> T0
instantiate →  T7 -> T7      (T7 is fresh)
```

Each call to `instantiate` mints its own fresh variables, so the same `id` can be used at `Int` in one place and `Bool` in another without the two uses interfering.

#### 3. `generalize(env, t)` — the inverse of instantiate

Given a type and the surrounding environment, quantify every type variable that is free in `t` but **not** free in `env`. The result is a scheme.

```
env =  { }
t   =  T0 -> T0
generalize →  ∀T0. T0 -> T0       (T0 is free in t, not in env → quantify it)

env =  { x : T0 }                 (T0 is already "used" by x)
t   =  T0 -> T0
generalize →  T0 -> T0            (T0 stays monomorphic, can't generalize)
```

The "free in env" check is what prevents you from accidentally quantifying a variable that's already pinned down somewhere else — which would be unsound.

#### 4. `infer(expr, env, gen)` — recurse over the AST

Walk the tree, calling `unify` / `instantiate` / `generalize` at the right moments.

### The inference rules, with examples

#### Literals

```
infer(42)    =  Int
infer(true)  =  Bool
```

Trivial.

#### Variables

Look the name up in the environment and `instantiate` its scheme.

```
env = { id : ∀T0. T0 -> T0 }
infer(id)  →  instantiate(∀T0. T0 -> T0)  →  T7 -> T7
```

If the name isn't in the env, throw "unbound variable".

#### Lambdas

Give the parameter a fresh type variable, infer the body, return a function type.

```
infer(fun x -> x + 1)
  T_x = fresh()                  -- T_x = T0
  body_type = infer(x + 1, { x : T0 })
              = Int              -- + forces both sides to Int, so T0 := Int
  return  TFun(T0, Int)
  after subst:  Int -> Int
```

Note that the parameter type is monomorphic — it's a `Type`, not a `Scheme`. That's deliberate: lambda-bound variables don't get generalized, only `let`-bound ones do. This asymmetry is the whole point of HM.

#### Application

Infer both sides, unify the function type with `arg -> fresh`, return the fresh.

```
infer((fun x -> x) 42)
  fun_type = infer(fun x -> x)   =  T0 -> T0
  arg_type = infer(42)           =  Int
  result   = fresh()             =  T1
  unify(T0 -> T0, Int -> T1)    →  { T0 ↦ Int, T1 ↦ Int }
  return T1  →  Int
```

#### `let` — where the polymorphism happens

Infer the value, **generalize** it over the surrounding env, bind the scheme, infer the body.

```
infer(let id = fun x -> x in id 42)
  val_type = infer(fun x -> x)            =  T0 -> T0
  scheme   = generalize({}, T0 -> T0)     =  ∀T0. T0 -> T0
  env'     = { id : ∀T0. T0 -> T0 }
  body     = infer(id 42, env')
               id_type = instantiate(scheme)   =  T1 -> T1
               unify(T1 -> T1, Int -> T2)     →  { T1 ↦ Int, T2 ↦ Int }
               return T2  =  Int
  return Int
```

This is why `let id = fun x -> x in ...` lets you use `id` at `Int` in one place and `Bool` in another: each use calls `instantiate` and gets a *fresh* `T1`, so the two uses don't conflict.

If you wrote the same thing with a lambda instead of a let — `(fun id -> ...) (fun x -> x)` — the parameter `id` would be a plain `Type`, not a `Scheme`, and using it at two different types would fail. That's not a bug; it's the defining feature of HM.

#### `if`

Unify the condition with `Bool`, infer both branches, unify them with each other, return the then-branch.

```
infer(if true then 1 else 2)
  cond = infer(true) = Bool
  unify(Bool, Bool)  ✓
  then_t = infer(1) = Int
  else_t = infer(2) = Int
  unify(then_t, else_t)  ✓
  return Int
```

A more interesting case — shared type variable across branches:

```
infer(fun x -> if true then x else 5)
  T_x = T0
  then_t = infer(x) = T0
  else_t = infer(5) = Int
  unify(T0, Int)   →  { T0 ↦ Int }
  return TFun(T0, Int)  →  Int -> Int
```

The unification of the branches propagates back to the parameter type.

#### `let rec`

Bind the name to a fresh type variable *before* inferring the value, so the value can refer to itself. Then unify, generalize, and infer the body.

```
infer(let rec fact = fun n -> if n == 0 then 1 else n * fact (n - 1) in fact 5)
  T_fact = fresh()  =  T0
  env_rec = { fact : T0 }                              -- monomorphic during inference
  val_type = infer(fun n -> ..., env_rec)
             = Int -> Int                              -- recursive call forces T0 := Int -> Int
  unify(T0, Int -> Int)  ✓
  scheme = generalize({}, Int -> Int)  =  Int -> Int   (no free vars to quantify)
  infer(fact 5, { fact : Int -> Int })  =  Int
```

The recursion works because `fact` is in scope (as `T0`) when we infer the lambda body. The first recursive call unifies `T0` with `Int -> Int`, which is exactly what we want.

#### Binary operators

`+ - * /` unify both operands with `Int` and return `Int`. `== != < >` do the same but return `Bool`. So `true == false` is a type error — comparisons are `Int -> Int -> Bool`, not polymorphic.

### A worked example: composing two functions

```
let compose = fun f g x -> f (g x) in compose
```

Walk through the inference step by step.

**Step 1.** `fun f g x -> f (g x)` desugars to `fun f -> fun g -> fun x -> f (g x)`.

**Step 2.** Assign fresh variables: `f : T0, g : T1, x : T2`.

**Step 3.** Infer `g x`:

- `g : T1`, `x : T2`, fresh result `T3`.
- `unify(T1, T2 -> T3)` → `{ T1 ↦ T2 -> T3 }`.
- `g x : T3`.

**Step 4.** Infer `f (g x)`:

- `f : T0`, arg `T3`, fresh result `T4`.
- `unify(T0, T3 -> T4)` → `{ T0 ↦ T3 -> T4 }`.
- `f (g x) : T4`.

**Step 5.** Build the function type from the inside out:

- `fun x -> f (g x) : T2 -> T4`.
- `fun g -> ... : T1 -> T2 -> T4`, which after substitution is `(T2 -> T3) -> T2 -> T4`.
- `fun f -> ... : T0 -> T1 -> T2 -> T4`, which after substitution is `(T3 -> T4) -> (T2 -> T3) -> T2 -> T4`.

**Step 6.** `let compose = ...` generalizes. There are no free variables in the surrounding env, so we quantify `T2, T3, T4` (T0 and T1 got resolved away during unification).

Final type:

```
∀T2 T3 T4. (T3 -> T4) -> (T2 -> T3) -> T2 -> T4
```

Which is exactly what you'd expect for `compose`: take a function `a -> b`, a function `c -> a`, and a value `c`, return `b`.

### Why imperative Algorithm W?

The textbook presentation threads `(Type, Substitution)` through every recursive call:

```scala
def infer(env, expr): (Type, Substitution) = expr match
  case App(fn, arg) =>
    val (fnT,  s1) = infer(env, fn)
    val (argT, s2) = infer(s1(env), arg)
    val resT       = fresh()
    val s3         = unify(apply(s2, fnT), TFun(argT, resT))
    (resT, s3 ∘ s2 ∘ s1)
```

That's correct but noisy — every case has to thread substitutions and compose them explicitly. The implementation here keeps the substitution in a mutable `SubstBox` and uses `unifyM` to update it in place:

```scala
def infer(env, expr): Type = expr match
  case App(fn, arg) =>
    val fnT  = infer(env, fn)
    val argT = infer(env, arg)
    val resT = fresh()
    unifyM(fnT, TFun(argT, resT))
    resT
```

Same algorithm, less ceremony. The trade-off is implicit state — you have to remember that every `infer` call may mutate the shared substitution. For a 700-line codebase that's a fine trade; for a larger compiler you'd probably want the explicit version.

## Known limitations

- **No occurs-check in `unify`.** Recursive types like `T0 = T0 -> Int` are accepted instead of rejected. Don't rely on this; it's a simplification.
- **Comparisons only work on `Int`.** `true == false` is a type error. There's no polymorphic equality.
- **`let rec` values must be functions at runtime.** The type checker accepts `let rec x = 5 in x`, but the evaluator throws because the back-patching trick only works on closures.
- **No negative literals.** `-5` doesn't parse; use `0 - 5`.
- **No floats, strings, tuples, lists, records, ADTs, pattern matching, type annotations, or comments.** The surface is intentionally small.
- **No mutual recursion.** `let ... and ...` is not supported.

## Tests

91 tests across four files:

- `ParserTest.scala` — 21 tests on precedence, associativity, lambda desugaring, error cases.
- `TypeInferenceTest.scala` — 12 tests on lexer behavior and parser precedence.
- `TypeCheckerTest.scala` — 36 tests on inference for every AST form, plus direct tests of `unify`, `generalize`, `instantiate`, `freeTypeVars`, and `composeSub`.
- `EvaluatorTest.scala` — 22 tests on arithmetic, closures, `if`, `let rec` factorial, and various runtime errors.

Run them with `sbt test`.

## Implementation notes

A few choices that aren't obvious from the spec:

- **`let rec` via back-patching closures.** Recursive functions are implemented by mutating the closure's captured `EnvBox` after creation, so the closure can see itself when called. This avoids a separate `RecClosure` value type and keeps the environment model uniform.
- **Currying via parser desugaring.** `fun x y -> e` becomes nested `Lambda`s with `foldRight`, so multi-parameter functions need no separate AST node.
- **Operator precedence baked into the grammar chain** (`Cmp → Add → Mul → App → Atom`), not a precedence table. Simpler to read, harder to extend.
- **Idiomatic Scala 3.** `enum`s for AST / tokens / types / values, optional-brace syntax, top-level type aliases. No implicits, no extensions, no magic.

## License

MIT.
