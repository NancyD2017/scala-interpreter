package interpreter

object TypeChecker {
  def infer(expr: Expr, typeEnv: TypeEnv, gen: TypeVarGen): Type =
    expr match
      case Expr.Num(_) => Type.TInt
      case Expr.Bool(_) => Type.TBool
      case Expr.Var(name) =>
        typeEnv.get(name) match
          case Some(t) => t
          case None => throw new RuntimeException(s"Unbound variable: $name")
      case Expr.Lambda(param, body) =>
        val paramType: Type = gen.fresh()
        val newTypeEnv: TypeEnv = typeEnv + (param -> paramType)
        val bodyType: Type = infer(body, newTypeEnv, gen)
        Type.TFun(paramType, bodyType)
      case other =>
        throw new RuntimeException(s"Cannot infer type yet: $other")

}
