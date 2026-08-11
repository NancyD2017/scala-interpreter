package interpreter

class TypeCheckerTest extends munit.FunSuite {
  test("infer type of number literal") {
    assertEquals(TypeChecker.infer(Expr.Num(1), Map.empty, new TypeVarGen), Type.TInt)
  }
  test("infer type of boolean literal") {
    assertEquals(TypeChecker.infer(Expr.Bool(true), Map.empty, new TypeVarGen), Type.TBool)
  }
  test("infer type of variable from environment") {
    assertEquals(TypeChecker.infer(Expr.Var("d"), Map("d" -> Scheme(List(0), Type.TInt)), new TypeVarGen), Type.TInt)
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
  test("unify identical concrete types") {
    assertEquals(TypeChecker.unify(Type.TInt, Type.TInt), Map.empty)
  }

  test("unify mismatched concrete types throws") {
    intercept[RuntimeException] {
      TypeChecker.unify(Type.TInt, Type.TBool)
    }
  }

  test("unify type variable with concrete type") {
    assertEquals(TypeChecker.unify(Type.TVar(0), Type.TInt), Map(0 -> Type.TInt))
  }

  test("unify function types") {
    val t1 = Type.TFun(Type.TVar(0), Type.TVar(0))
    val t2 = Type.TFun(Type.TInt, Type.TVar(1))
    val subst = TypeChecker.unify(t1, t2)
    assertEquals(TypeChecker.applySubst(subst, Type.TVar(1)), Type.TInt)
  }

  test("applySubst replaces known type variable") {
    val subst = Map(0 -> Type.TInt)
    assertEquals(TypeChecker.applySubst(subst, Type.TVar(0)), Type.TInt)
  }

  test("applySubst leaves unknown type variable untouched") {
    val subst = Map(0 -> Type.TInt)
    assertEquals(TypeChecker.applySubst(subst, Type.TVar(1)), Type.TVar(1))
  }

  test("applySubst recurses into function types") {
    val subst = Map(0 -> Type.TInt, 1 -> Type.TBool)
    val t = Type.TFun(Type.TVar(0), Type.TVar(1))
    assertEquals(TypeChecker.applySubst(subst, t), Type.TFun(Type.TInt, Type.TBool))
  }

  test("infer type of applying identity lambda to a number") {
    val gen = new TypeVarGen()
    val expr = Expr.App(Expr.Lambda("x", Expr.Var("x")), Expr.Num(42))
    assertEquals(TypeChecker.infer(expr, Map.empty, gen), Type.TInt)
  }

  test("infer type of applying identity lambda to a boolean") {
    val gen = new TypeVarGen()
    val expr = Expr.App(Expr.Lambda("x", Expr.Var("x")), Expr.Bool(true))
    assertEquals(TypeChecker.infer(expr, Map.empty, gen), Type.TBool)
  }

  test("applying non-function type throws") {
    val gen = new TypeVarGen()
    intercept[RuntimeException] {
      TypeChecker.infer(Expr.App(Expr.Num(5), Expr.Num(3)), Map.empty, gen)
    }
  }

  test("freeTypeVars of concrete type is empty") {
    assertEquals(TypeChecker.freeTypeVars(Type.TInt), Set.empty[Int])
  }

  test("freeTypeVars of type variable is itself") {
    assertEquals(TypeChecker.freeTypeVars(Type.TVar(3)), Set(3))
  }

  test("freeTypeVars of function type unions both sides") {
    val t = Type.TFun(Type.TVar(0), Type.TVar(1))
    assertEquals(TypeChecker.freeTypeVars(t), Set(0, 1))
  }

  test("freeTypeVars of scheme excludes quantified vars") {
    val scheme = Scheme(List(0), Type.TFun(Type.TVar(0), Type.TVar(1)))
    assertEquals(TypeChecker.freeTypeVars(scheme), Set(1))
  }

  test("generalize quantifies all free vars not in environment") {
    val t = Type.TFun(Type.TVar(0), Type.TVar(0))
    val scheme = TypeChecker.generalize(Map.empty, t)
    assertEquals(scheme.vars.toSet, Set(0))
  }

  test("instantiate produces fresh variables each time") {
    val gen = new TypeVarGen()
    val scheme = Scheme(List(0), Type.TFun(Type.TVar(0), Type.TVar(0)))
    val t1 = TypeChecker.instantiate(scheme, gen)
    val t2 = TypeChecker.instantiate(scheme, gen)
    assertNotEquals(t1, t2)
  }

  test("let-bound identity function is polymorphic") {
    // let id = fun x -> x in id 42 = INT
    val gen = new TypeVarGen()
    val expr = Expr.Let("id", Expr.Lambda("x", Expr.Var("x")),
      Expr.App(Expr.Var("id"), Expr.Num(42)))
    assertEquals(TypeChecker.infer(expr, Map.empty, gen), Type.TInt)
  }

  test("let-bound identity function used at two different types") {
    // let id = fun x -> x in if true then id 1 == 1 else id true=
    val gen = new TypeVarGen()
    val idExpr = Expr.Lambda("x", Expr.Var("x"))
    val exprInt = Expr.Let("id", idExpr, Expr.App(Expr.Var("id"), Expr.Num(1)))
    val exprBool = Expr.Let("id", idExpr, Expr.App(Expr.Var("id"), Expr.Bool(true)))
    assertEquals(TypeChecker.infer(exprInt, Map.empty, gen), Type.TInt)
    assertEquals(TypeChecker.infer(exprBool, Map.empty, gen), Type.TBool)
  }
}