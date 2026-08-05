package interpreter

object Main {
  def main(args: Array[String]): Unit = {
    val idFunc = Expr.Lambda("x", Expr.Var("x"))
    println(idFunc)
  }
}