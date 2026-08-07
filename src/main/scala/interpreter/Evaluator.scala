package interpreter

import interpreter.Value.IntVal

type Env = Map[String, Value]
class EnvBox(var env: Env)

object Evaluator {
  def run(expr: Expr): Value = eval(expr, Map.empty)

  def eval(expr: Expr, env: Env): Value = {
    expr match {
      case Expr.Num(n) => 
        Value.IntVal(n)
      case Expr.Bool(b) => 
        Value.BoolVal(b)
      case Expr.Var(name) =>
        env.getOrElse(name, throw RuntimeException(s"Unbound variable: $name"))
      case Expr.Let(name, valueExpr, bodyExpr) =>
        val value = eval(valueExpr, env)
        val envNew = env + (name -> value)
        eval(bodyExpr, envNew)
      case Expr.BinOP(op, left, right) =>
        val leftVal = eval(left, env)
        val rightVal = eval(right, env)
        evalBinOp(op, leftVal, rightVal)
      case Expr.Lambda(param, body) =>
        Value.ClosureVal(param, body, new EnvBox(env))
      case Expr.App(funExpr, argExpr) =>
        val funEval = eval(funExpr, env)
        val argEval = eval(argExpr, env)
        funEval match
          case Value.ClosureVal(p, b, e) =>
            eval(b, e.env + (p -> argEval))
          case other =>
            throw RuntimeException(s"Cannot apply non-function value: $other")
      case Expr.If(body, left, right) =>
        eval(body, env) match
          case Value.BoolVal(true) => eval(left, env)
          case Value.BoolVal(false) => eval(right, env)
          case other => throw new RuntimeException(s"Condition must be Bool, got: $other")
      case Expr.LetRec(name, valueExpr, bodyExpr) =>
        val closureValue = eval(valueExpr, env)
        closureValue match
          case cv @ Value.ClosureVal(_, _, envBox) =>
            envBox.env = envBox.env + (name -> cv)
          case _ =>
            throw new RuntimeException("let rec value must be a function")
        val recEnv = env + (name -> closureValue)
        eval(bodyExpr, recEnv)
      case other => 
        throw RuntimeException(s"Cannot evaluate yet: $other")
    }
  }

  def evalBinOp(op: String, left: Value, right: Value): Value = {
    (op, left, right) match {
      case ("+", Value.IntVal(l), Value.IntVal(r)) => Value.IntVal(l + r)
      case ("-", Value.IntVal(l), Value.IntVal(r)) => Value.IntVal(l - r)
      case ("*", Value.IntVal(l), Value.IntVal(r)) => Value.IntVal(l * r)
      case ("/", Value.IntVal(l), Value.IntVal(r)) =>
        if (r == 0) throw RuntimeException("Division by zero")
        Value.IntVal(l / r)
      case ("==", Value.IntVal(l), Value.IntVal(r)) => Value.BoolVal(l == r)
      case ("!=", Value.IntVal(l), Value.IntVal(r)) => Value.BoolVal(l != r)
      case (">", Value.IntVal(l), Value.IntVal(r)) => Value.BoolVal(l > r)
      case ("<", Value.IntVal(l), Value.IntVal(r)) => Value.BoolVal(l < r)
      case (op, l, r) => throw new RuntimeException(s"Type mismatch or unsupported operator '$op' for values $l, $r")
    }
  }
}