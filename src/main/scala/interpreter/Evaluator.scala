package interpreter

import interpreter.Value.IntVal

type Env = Map[String, Value]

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