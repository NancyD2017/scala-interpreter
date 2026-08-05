package interpreter

enum Expr {
  case Num(value: Int)
  case Bool(value: Boolean)
  case Var(name: String)
  case Lambda(param: String, body: Expr)
  case App(fun: Expr, arg: Expr)
  case Let(name: String, value: Expr, body: Expr)
  case LetRec(name: String, value: Expr, body: Expr)
  case If(expr: Expr, left: Expr, right: Expr)
  case BinOP(expr: String, left: Expr, right: Expr)
}

