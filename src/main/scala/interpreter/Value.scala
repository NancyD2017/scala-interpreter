package interpreter

enum Value {
  case IntVal(value: Int)
  case BoolVal(value: Boolean)
  case ClosureVal(param: String, body: Expr, envBox: EnvBox)
}
