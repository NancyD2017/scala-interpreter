package interpreter

import interpreter.Expr.Var

class ParserTest extends munit.FunSuite {
  test("simple variable") {
    val tokens = Lexer.tokenize("x")
    assertEquals(Parser.parse(tokens), Expr.Var("x"))
  }

  test("let expression") {
    val tokens = Lexer.tokenize("let x = 5 in x + 1")
    val expected = Expr.Let("x", Expr.Num(5), Expr.BinOP("+", Expr.Var("x"), Expr.Num(1)))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("nested let") {
    val tokens = Lexer.tokenize("let x = 1 in let y = 2 in x + y")
    val expected = Expr.Let("x", Expr.Num(1), Expr.Let("y", Expr.Num(2), Expr.BinOP("+", Expr.Var("x"), Expr.Var("y"))))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("let rec expression") {
    val tokens = Lexer.tokenize("let rec x = 5 in x")
    val expected = Expr.LetRec("x", Expr.Num(5), Expr.Var("x"))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("missing 'in' throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("let x = 5"))
    }
  }

  test("comparison operators all work") {
    assertEquals(Parser.parse(Lexer.tokenize("1 == 2")), Expr.BinOP("==", Expr.Num(1), Expr.Num(2)))
    assertEquals(Parser.parse(Lexer.tokenize("1 != 2")), Expr.BinOP("!=", Expr.Num(1), Expr.Num(2)))
  }

  test("simple lambda function") {
    val tokens = Lexer.tokenize("fun n -> 15 * n")
    val expected = Expr.Lambda("n", Expr.BinOP("*", Expr.Num(15), Expr.Var("n")))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("double lambda function") {
    val tokens = Lexer.tokenize("fun n y -> y * n")
    val expected = Expr.Lambda("n", Expr.Lambda("y", Expr.BinOP("*", Expr.Var("y"), Expr.Var("n"))))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("lambda without arrow throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("fun x y"))
    }
  }

  test("lambda without any parameter throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("fun -> x"))
    }
  }

  test("lambda without body throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("fun x ->"))
    }
  }

  test("lambda with keyword as parameter name throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("fun let -> x"))
    }
  }

  test("simple application") {
    val tokens = Lexer.tokenize("f x")
    val expected = Expr.App(Expr.Var("f"), Expr.Var("x"))
    assertEquals(Parser.parse(tokens), expected)
  }
  test("simple if expression") {
    val tokens = Lexer.tokenize("if true then 1 else 2")
    val expected = Expr.If(Expr.Bool(true), Expr.Num(1), Expr.Num(2))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("if with comparison condition") {
    val tokens = Lexer.tokenize("if 1 == 1 then 2 else 3")
    val expected = Expr.If(Expr.BinOP("==", Expr.Num(1), Expr.Num(1)), Expr.Num(2), Expr.Num(3))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("if without then throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("if true 1 else 2"))
    }
  }

  test("if without else throws") {
    intercept[RuntimeException] {
      Parser.parse(Lexer.tokenize("if true then 1"))
    }
  }

  test("application with number argument") {
    val tokens = Lexer.tokenize("id 42")
    val expected = Expr.App(Expr.Var("id"), Expr.Num(42))
    assertEquals(Parser.parse(tokens), expected)
  }

  test("application is left-associative: add 1 2") {
    val expected = Expr.App(Expr.App(Expr.Var("add"), Expr.Num(1)), Expr.Num(2))
    assertEquals(Parser.parse(Lexer.tokenize("add 1 2")), expected)
  }

  test("application binds tighter than multiplication") {
    val expected = Expr.BinOP("*", Expr.App(Expr.Var("f"), Expr.Var("x")), Expr.Num(2))
    assertEquals(Parser.parse(Lexer.tokenize("f x * 2")), expected)
  }

  test("application on parenthesized lambda") {
    val expected = Expr.App(
      Expr.Lambda("x", Expr.BinOP("+", Expr.Var("x"), Expr.Num(1))),
      Expr.Num(5)
    )
    assertEquals(Parser.parse(Lexer.tokenize("(fun x -> x + 1) 5")), expected)
  }
}
