package interpreter

class EvaluatorTest extends munit.FunSuite{
  test("evaluate number literal") {
    assertEquals(Evaluator.run(Expr.Num(5)), Value.IntVal(5))
  }
  test("evaluate boolean literal") {
    assertEquals(Evaluator.run(Expr.Bool(true)), Value.BoolVal(true))
  }
  test("evaluate addition") {
    assertEquals(Evaluator.run(Expr.BinOP("-", Expr.Num(7), Expr.Num(3))), Value.IntVal(4))
  }
  test("evaluate nested arithmetic") {
    assertEquals(Evaluator.run(Expr.BinOP("*", Expr.BinOP("+", Expr.Num(6), Expr.Num(2)), Expr.Num(3))), Value.IntVal(24))
  }
  test("evaluate comparison") {
    assertEquals(Evaluator.run(Expr.BinOP(">", Expr.Num(15), Expr.Num(12))), Value.BoolVal(true))
  }
  test("division by zero throws") {
    intercept[RuntimeException] {
      (Evaluator.run(Expr.BinOP("/", Expr.Num(7), Expr.Num(0))))
    }
  }
  test("type mismatch throws: adding int and bool") {
    intercept[RuntimeException] {
      (Evaluator.run(Expr.BinOP("+", Expr.Num(7), Expr.Bool(false))))
    }
  }
  test("simple let") {
    assertEquals(Evaluator.run(Expr.Let("x", Expr.Num(3), Expr.BinOP("-", Expr.Num(11), Expr.Var("x")))), Value.IntVal(8))
  }
  test("nested let with shadowing") {
    assertEquals(Evaluator.run(Expr.Let("a", Expr.Num(4), Expr.BinOP("*", Expr.Let("a", Expr.Num(6), Expr.Var("a")), Expr.Var("a")))), Value.IntVal(24))
  }
  test("let chain") {
    assertEquals(Evaluator.run(Expr.Let("a", Expr.Num(2), Expr.Let("b", Expr.Num(8), Expr.BinOP("+", Expr.Var("a"), Expr.Var("b"))))), Value.IntVal(10))
  }
  test("unbound variable throws") {
    intercept[RuntimeException] {
      Evaluator.run(Expr.Var("x"))
    }
  }
  test("let value cannot reference itself") {
    intercept[RuntimeException] {
      Evaluator.run(Expr.Let("x", Expr.Var("x"), Expr.BinOP("-", Expr.Num(11), Expr.Var("x"))))
    }
  }
  test("simple lambda application") {
    val expr = Expr.App(Expr.Lambda("x", Expr.BinOP("+", Expr.Var("x"), Expr.Num(1))), Expr.Num(5))
    assertEquals(Evaluator.run(expr), Value.IntVal(6))
    }
  test("curried function application") {
    val addCurried = Expr.Lambda("x", Expr.Lambda("y", Expr.BinOP("+", Expr.Var("x"), Expr.Var("y"))))
    val expr = Expr.App(Expr.App(addCurried, Expr.Num(3)), Expr.Num(4))
    assertEquals(Evaluator.run(expr), Value.IntVal(7))
  }
  test("closure captures defining environment, not call-time environment") {
    assertEquals(Evaluator.run(Expr.Let("x", Expr.Num(10),
      Expr.Let("addX", Expr.Lambda("y", Expr.BinOP("+", Expr.Var("x"), Expr.Var("y"))),
        Expr.Let("x", Expr.Num(999),
          Expr.App(Expr.Var("addX"), Expr.Num(5)))))), Value.IntVal(15))
  }
  test("apply non-function throws") {
    intercept[RuntimeException] {
      Evaluator.run(Expr.App(Expr.Num(1), Expr.Num(2)))
    }
  }
  test("let with lambda value") {
    val expr = Expr.Let("id", Expr.Lambda("x", Expr.Var("x")), Expr.App(Expr.Var("id"), Expr.Num(42)))
    assertEquals(Evaluator.run(expr), Value.IntVal(42))
  }
  test("regular let with lambda is unaffected by LetRec's EnvBox mechanism") {
    assertEquals(Evaluator.run(Expr.Let("double", Expr.Lambda("x", Expr.BinOP("*", Expr.Var("x"), Expr.Num(2))), Expr.App(Expr.Var("double"), Expr.Num(5)))), Value.IntVal(10))}
  test("simple if"){
    assertEquals(Evaluator.run(Expr.If(Expr.BinOP("==",
      Expr.BinOP("*", Expr.Num(5), Expr.Num(2)), Expr.Num(10)), Expr.Num(10), Expr.Num(5))), Value.IntVal(10))
  }
  test("nested if") {
    assertEquals(Evaluator.run(Expr.If(Expr.BinOP("<",
      Expr.Let("x", Expr.Num(0), Expr.BinOP("-", Expr.Num(11), Expr.Var("x"))), Expr.Num(4)), Expr.Num(4), Expr.Num(11))), Value.IntVal(11))
  }
  test("exceptional if"){
    intercept[RuntimeException] {
      Evaluator.run(Expr.If(Expr.Num(1), Expr.Bool(true), Expr.Bool(false)))
    }
  }
  test("let rec factorial"){
    //let rec fact = fun n -> if n == 0 then 1 else n * fact (n - 1) in fact 5
    assertEquals(Evaluator.run(Expr.LetRec("fact",
      Expr.Lambda("n", Expr.If(Expr.BinOP("==", Expr.Var("n"), Expr.Num(0)), Expr.Num(1),
        Expr.BinOP("*", Expr.Var("n"), Expr.App(Expr.Var("fact"), Expr.BinOP("-", Expr.Var("n"), Expr.Num(1)))))), Expr.App(Expr.Var("fact"), Expr.Num(5)))), Value.IntVal(120))
  }
}
