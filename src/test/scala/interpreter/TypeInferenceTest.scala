package interpreter


class TypeInferenceTest extends munit.FunSuite {
  test("Let is distinct from App(Lambda)"){
    val letExpr = Expr.Let("a", Expr.Num(8), Expr.BinOP("*", Expr.Var("a"), Expr.Num(5)))
    val AppExpr = Expr.App(Expr.Lambda("a", Expr.BinOP("*", Expr.Var("a"), Expr.Num(5))), Expr.Num(8))
    assertNotEquals(letExpr, AppExpr)
  }

  test("Lexer decrypts number as num"){
    var number = "123"
    val basicToken = Token.NUM(123)
    assertEquals(Lexer.tokenize(number), List(basicToken, Token.EOF))
    number = "+123"
    assertEquals(Lexer.tokenize(number), List(Token.PLUS, basicToken, Token.EOF))
    number = "123 *"
    assertEquals(Lexer.tokenize(number), List(basicToken, Token.MULTIPLIER, Token.EOF))
  }

  test("Lexer decrypts valid chars correctly") {
    assertEquals(Lexer.tokenize("-"), List(Token.MINUS, Token.EOF))
    assertEquals(Lexer.tokenize("+"), List(Token.PLUS, Token.EOF))
    assertEquals(Lexer.tokenize("*"), List(Token.MULTIPLIER, Token.EOF))
    assertEquals(Lexer.tokenize("/"), List(Token.DIVISOR, Token.EOF))
    assertEquals(Lexer.tokenize("("), List(Token.LPAREN, Token.EOF))
    assertEquals(Lexer.tokenize(")"), List(Token.RPAREN, Token.EOF))
    assertEquals(Lexer.tokenize("->"), List(Token.ARROW, Token.EOF))
  }

  test("Lexer decrypts spaces correctly") {
    var space = " "
    assertEquals(Lexer.tokenize(space), List(Token.EOF))
    space = "\n 5 + 2"
    assertEquals(Lexer.tokenize(space), List(Token.NUM(5), Token.PLUS, Token.NUM(2), Token.EOF))
    space = "14 * 3\t"
    assertEquals(Lexer.tokenize(space), List(Token.NUM(14), Token.MULTIPLIER, Token.NUM(3), Token.EOF))
  }

  test("Lexer throws exception on detecting unnoted symbols") {
    intercept[RuntimeException] {
      Lexer.tokenize("💻")
    }
    intercept[RuntimeException] {
      Lexer.tokenize("8304 & 2")
    }
    intercept[RuntimeException] {
      Lexer.tokenize("+ - $")
    }
  }

  test("Lexer decrypts identifiers correctly") {
    var identifier = "value"
    assertEquals(Lexer.tokenize(identifier), List(Token.IDENT(identifier), Token.EOF))
    identifier = "int2"
    assertEquals(Lexer.tokenize(identifier), List(Token.IDENT(identifier), Token.EOF))
    identifier = "program_var"
    assertEquals(Lexer.tokenize(identifier), List(Token.IDENT(identifier), Token.EOF))
    identifier = "_var"
    intercept[RuntimeException] {
      Lexer.tokenize(identifier)
    }
    println(Lexer.tokenize("let x = 5 in x + 1"))
    println(Lexer.tokenize("fun x -> x"))
    identifier = "12var"
    intercept[RuntimeException] {
      Lexer.tokenize(identifier)
    }
  }

  test("single number") {
    assertEquals(Parser.parse(Lexer.tokenize("42")), Expr.Num(42))
  }

  test("simple addition") {
    val expected = Expr.BinOP("+", Expr.Num(1), Expr.Num(2))
    assertEquals(Parser.parse(Lexer.tokenize("1 + 2")), expected)
  }

  test("precedence: multiplication before addition") {
    val expected = Expr.BinOP("+", Expr.Num(2), Expr.BinOP("*", Expr.Num(3), Expr.Num(4)))
    assertEquals(Parser.parse(Lexer.tokenize("2 + 3 * 4")), expected)
  }

  test("left associativity of subtraction") {
    // 10 - 3 - 2  ~ (10 - 3) - 2 = 5, not 10 - (3 - 2) = 9
    val expected = Expr.BinOP("-", Expr.BinOP("-", Expr.Num(10), Expr.Num(3)), Expr.Num(2))
    assertEquals(Parser.parse(Lexer.tokenize("10 - 3 - 2")), expected)
  }

  test("parentheses override precedence") {
    val expected = Expr.BinOP("*", Expr.BinOP("+", Expr.Num(2), Expr.Num(3)), Expr.Num(4))
    assertEquals(Parser.parse(Lexer.tokenize("(2 + 3) * 4")), expected)
  }

  test("comparison") {
    val expected = Expr.BinOP("<", Expr.Num(1), Expr.Num(2))
    assertEquals(Parser.parse(Lexer.tokenize("1 < 2")), expected)
  }
}
