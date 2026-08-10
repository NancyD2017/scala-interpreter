package interpreter

type TypeEnv = Map[String, Type]

enum Type:
  case TInt
  case TBool
  case TVar(id: Int)
  case TFun(from: Type, to: Type)