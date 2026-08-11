package interpreter

type Substitution = Map[Int, Type]

object TypeChecker {
  def infer(expr: Expr, typeEnv: TypeEnv, gen: TypeVarGen): Type =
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
        val bodyType: Type = infer(body, newTypeEnv, gen)
        Type.TFun(paramType, bodyType)
      case Expr.App(fun, arg) =>
        val argType = infer(arg, typeEnv, gen)
        val funType = infer(fun, typeEnv, gen)
        val newGen = gen.fresh()
        val s = unify(funType, Type.TFun(argType, newGen))
        applySubst(s, newGen)
      case Expr.Let(name, value, body) =>
        val valueType = infer(value, typeEnv, gen)
        val scheme = generalize(typeEnv, valueType)
        val newTypeEnv = typeEnv + (name -> scheme)
        infer(body, newTypeEnv, gen)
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
}
