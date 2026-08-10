package interpreter

class TypeCheckerTest extends munit.FunSuite {
  test("infer type of number literal") {
    assertEquals(TypeChecker.infer(Expr.Num(1), Map.empty, new TypeVarGen), Type.TInt)
  }
  test("infer type of boolean literal") {
    assertEquals(TypeChecker.infer(Expr.Bool(true), Map.empty, new TypeVarGen), Type.TBool)
  }
  test("infer type of variable from environment") {
    assertEquals(TypeChecker.infer(Expr.Var("d"), Map("d" -> Type.TInt), new TypeVarGen), Type.TInt)
  }
  test("unbound variable throws during type inference") {
    intercept[RuntimeException]{
      TypeChecker.infer(Expr.Var("d"), Map.empty, new TypeVarGen)
    }
  }
  test("infer type of identity lambda") {
    val gen = new TypeVarGen()
    val t = TypeChecker.infer(Expr.Lambda("x", Expr.Var("x")), Map.empty, gen)
    t match
      case Type.TFun(param, body) => assertEquals(param, body)
      case other => fail(s"Expected TFun, got $other")
  }
  test("infer type of lambda using its parameter in arithmetic") {
    intercept[RuntimeException]{
      val gen = new TypeVarGen()
      TypeChecker.infer(Expr.Lambda("x", Expr.BinOP("+", Expr.Var("x"), Expr.Num(1))), Map.empty, gen)
    }
  }
}