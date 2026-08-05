package interpreter

class EvaluatorSpec  extends munit.FunSuite{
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
  test("evaluate number literal") {
    assertEquals(Evaluator.run(Expr.Num(14)), Value.IntVal(14))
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
}
