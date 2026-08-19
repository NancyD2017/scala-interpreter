package interpreter

object TypeChecker {
  def infer(expr: Expr, typeEnv: TypeEnv, gen: TypeVarGen): Type =
    val box = new SubstBox()
    val t = inferType(expr, typeEnv, gen, box)
    applySubst(box.subst, t)

  private def inferType(expr: Expr, typeEnv: TypeEnv, gen: TypeVarGen, box: SubstBox): Type =
    expr match
      case Expr.Num(_) => Type.TInt
      case Expr.Bool(_) => Type.TBool
      case Expr.Var(name) =>
        typeEnv.get(name) match
          case Some(scheme) => instantiate(scheme, gen)
          case None => throw new RuntimeException(s"Unbound variable: $name")
      case Expr.Lambda(param, body) =>
        val paramType: Type = gen.fresh()
        val newTypeEnv: TypeEnv = typeEnv + (param -> Scheme(Nil, paramType))
        val bodyType: Type = inferType(body, newTypeEnv, gen, box)
        Type.TFun(applySubst(box.subst, paramType), bodyType)
      case Expr.App(fun, arg) =>
        val argType = inferType(arg, typeEnv, gen, box)
        val funType = inferType(fun, typeEnv, gen, box)
        val newGen = gen.fresh()
        unifyM(funType, Type.TFun(argType, newGen), box)
        applySubst(box.subst, newGen)
      case Expr.Let(name, value, body) =>
        val valueType = inferType(value, typeEnv, gen, box)
        val resolvedValueType = applySubst(box.subst, valueType)
        val scheme = generalize(typeEnv, resolvedValueType)
        val newTypeEnv = typeEnv + (name -> scheme)
        inferType(body, newTypeEnv, gen, box)
      case Expr.BinOP(op, left, right) =>
        val leftType = inferType(left, typeEnv, gen, box)
        val rightType = inferType(right, typeEnv, gen, box)
        unifyM(leftType, Type.TInt, box)
        unifyM(rightType, Type.TInt, box)
        if arithmeticOps.contains(op) then Type.TInt
        else if logicOps.contains(op) then Type.TBool
        else throw new RuntimeException(s"Unknown operator: $op")
      case Expr.If(cond, thenBranch, elseBranch) =>
        val condType = inferType(cond, typeEnv, gen, box)
        unifyM(condType, Type.TBool, box)
        val thenType = inferType(thenBranch, typeEnv, gen, box)
        val elseType = inferType(elseBranch, typeEnv, gen, box)
        unifyM(thenType, elseType, box)
        applySubst(box.subst, thenType)
      case Expr.LetRec(name, valueExpr, bodyExpr) =>
        val tempType = gen.fresh()
        val tempTypeEnv = typeEnv + (name -> Scheme(Nil, tempType))
        val valueType = inferType(valueExpr, tempTypeEnv, gen, box)
        unifyM(tempType, valueType, box)
        val resolvedType = applySubst(box.subst, valueType)
        val scheme = generalize(typeEnv, resolvedType)
        val newTypeEnv = typeEnv + (name -> scheme)
        inferType(bodyExpr, newTypeEnv, gen, box)
      case other =>
        throw new RuntimeException(s"Cannot infer type yet: $other")

  def unify(t1: Type, t2: Type): Substitution =
    (t1, t2) match
      case (Type.TInt, Type.TInt) => Map.empty
      case (Type.TBool, Type.TBool) => Map.empty
      case (Type.TVar(id), t) => Map(id -> t)
      case(t, Type.TVar(id)) => Map(id -> t)
      case (Type.TFun(from1, to1), Type.TFun(from2, to2)) =>
        val sub1 = unify(from1, from2)
        val sub2 = unify(applySubst(sub1, to1), applySubst(sub1, to2))
        composeSub(sub2, sub1)
      case (a,b) => throw new RuntimeException(s"Cannot unify $a with $b")

  def composeSub(s1: Substitution, s2: Substitution): Substitution =
    s1.view.mapValues(t => applySubst(s2, t)).toMap ++ s2

  def applySubst(substitution: Substitution, value: Type): Type =
    value match
      case Type.TInt | Type.TBool => value
      case Type.TVar(id) =>
        substitution.getOrElse(id, value)
      case Type.TFun(from, to) =>
        Type.TFun(applySubst(substitution, from), applySubst(substitution, to))
        
  def instantiate(scheme: Scheme, gen: TypeVarGen): Type = {
    val freshVars = scheme.vars.map(_ -> gen.fresh())
    val subst = freshVars.toMap
    applySubst(subst, scheme.t)
  }
  
  def generalize(env: TypeEnv, t: Type): Scheme =
    val envVars = freeTypeVars(env)
    val tVars = freeTypeVars(t)
    val quantified = tVars -- envVars
    Scheme(quantified.toList, t)

  def freeTypeVars(t: Type): Set[Int] =
    t match
      case Type.TInt => Set.empty
      case Type.TBool => Set.empty
      case Type.TVar(id) => Set(id)
      case Type.TFun(from, to) => freeTypeVars(from) ++ freeTypeVars(to)

  def freeTypeVars(scheme: Scheme): Set[Int] =
    freeTypeVars(scheme.t) -- scheme.vars.toSet

  def freeTypeVars(typeEnv: TypeEnv): Set[Int] =
    typeEnv.values.flatMap(freeTypeVars).toSet

  def unifyM(t1: Type, t2: Type, box: SubstBox): Unit =
    val resolved1 = applySubst(box.subst, t1)
    val resolved2 = applySubst(box.subst, t2)
    val newSubst = unify(resolved1, resolved2)
    box.subst = composeSub(newSubst, box.subst)
}
