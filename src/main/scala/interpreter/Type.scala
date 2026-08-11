package interpreter

type TypeEnv = Map[String, Scheme]

enum Type:
  case TInt
  case TBool
  case TVar(id: Int)
  case TFun(from: Type, to: Type)