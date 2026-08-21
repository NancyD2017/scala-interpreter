package interpreter

import scala.io.StdIn.readLine

object Main {
  def main(args: Array[String]): Unit =
    println(
      """|scala-interpreter with type inference (Hindley-Milner)
        |Insert your expression or ':quit' to exit
        |Use ':env' to find about environment
        |""".stripMargin)
    repl(Map.empty, Map.empty)

  def repl(env: Env, typeEnv: TypeEnv): Unit =
    print("λ> ")
    val input = readLine()
    input match
      case null | ":quit" => print("see you!")
      case "" => repl(env, typeEnv)
      case ":env" =>
        printEnv(typeEnv)
        repl(env, typeEnv)
      case cmd if cmd.startsWith(":let ") =>
        val (newEnv, newTypeEnv) = handleTopLevelLet(cmd.stripPrefix(":let ").trim, env, typeEnv)
        repl(newEnv, newTypeEnv)
      case _ =>
        processLine(input, env, typeEnv)
        repl(env, typeEnv)

  def handleTopLevelLet(assignment: String, env: Env, typeEnv: TypeEnv): (Env, TypeEnv) =
    assignment.split("=", 2).map(_.trim) match
      case Array(name, exprStr) if name.nonEmpty && exprStr.nonEmpty =>
        try
          val tokens = Lexer.tokenize(exprStr)
          val expr = Parser.parse(tokens)
          val gen = new TypeVarGen()
          val exprType = TypeChecker.infer(expr, typeEnv, gen)
          val scheme = TypeChecker.generalize(typeEnv, exprType)
          val value = Evaluator.eval(expr, env)
          println(s"   $name : ${formatType(exprType)} = ${formatValue(value)}")
          (env + (name -> value), typeEnv + (name -> scheme))
        catch
          case e: RuntimeException =>
            println(s"Error: ${e.getMessage}")
            (env, typeEnv)
      case _ =>
        println("   Expected format: :let name = expr")
        (env, typeEnv)

  def processLine(input: String, env: Env, typeEnv: TypeEnv): Unit =
    try
      val tokens = Lexer.tokenize(input)
      val expr = Parser.parse(tokens)
      val gen = new TypeVarGen()
      val typeEval = TypeChecker.infer(expr, typeEnv, gen)
      val result = Evaluator.eval(expr, env)
      println(s"   => ${formatValue(result)} : ${formatType(typeEval)}")
    catch
      case e: RuntimeException =>
        println(s"Error: ${e.getMessage}")
        (env, typeEnv)

  def formatType(someType: Type): String =
    someType match
      case Type.TInt => "Int"
      case Type.TBool => "Bool"
      case Type.TVar(id) => s"T$id"
      case Type.TFun(left, right) => s"${formatTypeParen(left)} -> ${formatType(right)}"

  def formatValue(value: Value): String =
    value match
      case Value.IntVal(n) => n.toString
      case Value.BoolVal(b) => b.toString
      case Value.ClosureVal(v, _, _) => s"<fun $v -> ...>"

  def formatTypeParen(t: Type): String =
    t match
      case Type.TFun(_, _) => s"(${formatType(t)})"
      case _ => formatType(t)

  def printEnv(typeEnv: TypeEnv): Unit =
    if (typeEnv.isEmpty) println("   (empty)")
    else typeEnv.foreach{ case (name, scheme) =>
      val quantifiers =
        if (scheme.vars.nonEmpty) s"forall ${scheme.vars.map(id => s"T$id").mkString(" ")}."
        else ""
      println(s"   $name : $quantifiers${formatType(scheme.t)}")
    }
}