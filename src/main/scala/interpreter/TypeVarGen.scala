package interpreter

class TypeVarGen:
  private var counter = 0
  def fresh(): Type =
    val v = Type.TVar(counter)
    counter+=1
    v
