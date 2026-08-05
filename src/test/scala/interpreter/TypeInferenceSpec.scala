package interpreter


class TypeInferenceSpec extends munit.FunSuite {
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
//import Type.*
//import Expr.*
//import Scheme.*
//import TypeInference.*
//
//// ============================================================
////  Тесты для алгоритма вывода типов
//// ============================================================
//
//class TypeInferenceSpec extends munit.FunSuite:
//
//  /** Разобрать и вывести тип выражения. */
//  def t(src: String): String =
//    Type.pretty(TypeInference.inferTop(Parser(src)))
//
//  /** Переименовать переменные типа в порядке их появления в a, b, c, ...
//    * для канонического сравнения типов (имена переменных у HM не важны).
//    */
//  def canonicalize(t: String): String =
//    val alpha = "abcdefghijklmnopqrstuvwxyz"
//    val mapping = scala.collection.mutable.Map.empty[Char, Char]
//    var nextIdx = 0
//    val sb = new StringBuilder
//    var i = 0
//    while i < t.length do
//      val c = t(i)
//      if c.isLower && c != 't' && (i == 0 || !t(i - 1).isLetterOrDigit) &&
//         (i + 1 >= t.length || !t(i + 1).isLetterOrDigit) then
//        // это одиночная строчная буква = имя переменной типа
//        sb.append(mapping.getOrElseUpdate(c, { val r = alpha.charAt(nextIdx); nextIdx += 1; r }))
//      else if c == 't' && i + 1 < t.length && t(i + 1).isDigit then
//        // имя вроде t5 — переименуем как переменную
//        val key = c
//        sb.append(mapping.getOrElseUpdate(key, { val r = alpha.charAt(nextIdx); nextIdx += 1; r }))
//        // пропускаем цифры
//        i += 1
//        while i + 1 < t.length && t(i + 1).isDigit do i += 1
//      else
//        sb.append(c)
//      i += 1
//    sb.toString
//
//  test("целочисленный литерал") {
//    assertEquals(t("42"), "Int")
//  }
//
//  test("булев литерал") {
//    assertEquals(t("true"), "Bool")
//  }
//
//  test("арифметика") {
//    assertEquals(t("1 + 2 * 3"), "Int")
//  }
//
//  test("сравнение") {
//    assertEquals(t("1 == 2"), "Bool")
//    assertEquals(t("1 < 2"), "Bool")
//  }
//
//  test("if требует Bool в условии и одинаковые ветви") {
//    assertEquals(t("if true then 1 else 2"), "Int")
//    assertEquals(t("if 1 < 2 then true else false"), "Bool")
//  }
//
//  test("лямбда: тождество") {
//    assertEquals(t("fun x -> x"), "a -> a")
//  }
//
//  test("лямбда: константная функция") {
//    assertEquals(t("fun x -> fun y -> x"), "a -> b -> a")
//  }
//
//  test("аппликация") {
//    assertEquals(t("(fun x -> x + 1) 41"), "Int")
//  }
//
//  test("let с полиморфизмом") {
//    assertEquals(t("let id = fun x -> x in id 42"), "Int")
//    assertEquals(t("let id = fun x -> x in id"), "a -> a")
//  }
//
//  test("полиморфная id используется на двух типах") {
//    assertEquals(t("let id = fun x -> x in if id true then id 1 else id 2"), "Int")
//  }
//
//  test("let сugar: несколько параметров") {
//    assertEquals(t("let add x y = x + y in add 1 2"), "Int")
//    assertEquals(t("let add x y = x + y in add"), "Int -> Int -> Int")
//  }
//
//  test("композиция") {
//    // Структурно тип: (X -> Y) -> (Z -> X) -> Z -> Y
//    // Конкретные имена переменных зависят от порядка обхода.
//    val obtained = t("let compose f g x = f (g x) in compose")
//    // Проверим структуру: 3 стрелки верхнего уровня, тип полиморфный
//    assert(obtained.contains("->"), s"Ожидалась стрелка в типе: $obtained")
//    // Сравним канонически: переименуем все переменные в a, b, c, d в порядке появления
//    assertEquals(canonicalize(obtained), "(a -> b) -> (c -> a) -> c -> b")
//  }
//
//  test("let rec: факториал") {
//    assertEquals(
//      t("let rec fact n = if n == 0 then 1 else n * fact (n - 1) in fact"),
//      "Int -> Int"
//    )
//  }
//
//  test("let rec: Фибоначчи") {
//    assertEquals(
//      t("let rec fib n = if n < 2 then n else fib (n - 1) + fib (n - 2) in fib 10"),
//      "Int"
//    )
//  }
//
//  test("ошибка типа: применение не-функции") {
//    intercept[TypeError] { t("1 2") }
//  }
//
//  test("ошибка типа: if с разными ветвями") {
//    intercept[TypeError] { t("if true then 1 else false") }
//  }
//
//  test("ошибка типа: if с не-Bool условием") {
//    intercept[TypeError] { t("if 1 then 2 else 3") }
//  }
//
//  test("ошибка типа: необъявленная переменная") {
//    intercept[TypeError] { t("foo") }
//  }
//
//  test("ошибка типа: бесконечный тип") {
//    // fun x -> x x  порождает a = a -> b — должно быть отвергнуто
//    intercept[TypeError] { t("fun x -> x x") }
//  }
//
//  test("ошибка типа: + на Bool") {
//    intercept[TypeError] { t("true + 1") }
//  }
//
//  test("мономорфизм лямбды: тип фиксируется первым применением") {
//    // (fun x -> x) 1 возвращает Int — корректный пример
//    assertEquals(t("(fun x -> x) 1"), "Int")
//  }
//
//  test("let-полиморфизм: id работает на разных типах") {
//    assertEquals(t("let id = fun x -> x in id true"), "Bool")
//    assertEquals(t("let id = fun x -> x in id 1"), "Int")
//  }
//end TypeInferenceSpec
//
//class EvaluatorSpec extends munit.FunSuite:
//
//  import Evaluator.*
//  import Value.*
//
//  def v(src: String): Value = Evaluator.evalTop(Parser(src))
//
//  test("литералы") {
//    assertEquals(v("42"), VInt(42))
//    assertEquals(v("true"), VBool(true))
//  }
//
//  test("арифметика") {
//    assertEquals(v("1 + 2 * 3"), VInt(7))
//    assertEquals(v("(1 + 2) * 3"), VInt(9))
//    assertEquals(v("10 - 4 - 3"), VInt(3))
//    assertEquals(v("20 / 4 / 2"), VInt(2))
//  }
//
//  test("сравнения") {
//    assertEquals(v("1 < 2"), VBool(true))
//    assertEquals(v("1 == 2"), VBool(false))
//    assertEquals(v("3 != 4"), VBool(true))
//  }
//
//  test("if-выражение") {
//    assertEquals(v("if 1 < 2 then 100 else 200"), VInt(100))
//    assertEquals(v("if false then 100 else 200"), VInt(200))
//  }
//
//  test("let и лямбда") {
//    assertEquals(v("let x = 10 in x + 5"), VInt(15))
//    assertEquals(v("let f = fun x -> x * 2 in f 21"), VInt(42))
//  }
//
//  test("let-функция с сахаром") {
//    assertEquals(v("let add x y = x + y in add 2 3"), VInt(5))
//  }
//
//  test("let rec: факториал") {
//    assertEquals(
//      v("let rec fact n = if n == 0 then 1 else n * fact (n - 1) in fact 5"),
//      VInt(120)
//    )
//  }
//
//  test("let rec: Фибоначчи") {
//    assertEquals(
//      v("let rec fib n = if n < 2 then n else fib (n - 1) + fib (n - 2) in fib 10"),
//      VInt(55)
//    )
//  }
//
//  test("полиморфная id на разных типах") {
//    assertEquals(
//      v("let id = fun x -> x in if id true then id 10 else id 20"),
//      VInt(10)
//    )
//  }
//
//  test("композиция") {
//    assertEquals(
//      v("let compose f g x = f (g x) in let inc n = n + 1 in let dbl n = n * 2 in compose inc dbl 5"),
//      VInt(11)
//    )
//  }
//
//  test("каррирование") {
//    assertEquals(
//      v("let add x y = x + y in let add5 = add 5 in add5 10"),
//      VInt(15)
//    )
//  }
//end EvaluatorSpec
//
//class ParserSpec extends munit.FunSuite:
//
//  import Expr.*
//
//  def p(src: String): Expr = Parser(src)
//
//  test("целые и булевы") {
//    assertEquals(p("42"), LitInt(42))
//    assertEquals(p("true"), LitBool(true))
//  }
//
//  test("переменная") {
//    assertEquals(p("x"), Var("x"))
//  }
//
//  test("приоритет арифметики") {
//    assertEquals(p("1 + 2 * 3"), BinOp("+", LitInt(1), BinOp("*", LitInt(2), LitInt(3))))
//  }
//
//  test("левоассоциативность минуса") {
//    assertEquals(
//      p("10 - 4 - 3"),
//      BinOp("-", BinOp("-", LitInt(10), LitInt(4)), LitInt(3))
//    )
//  }
//
//  test("аппликация левоассоциативна") {
//    assertEquals(
//      p("f x y"),
//      App(App(Var("f"), Var("x")), Var("y"))
//    )
//  }
//
//  test("лямбда") {
//    assertEquals(p("fun x -> x"), Lam("x", Var("x")))
//  }
//
//  test("let") {
//    assertEquals(p("let x = 1 in x"), Let("x", LitInt(1), Var("x")))
//  }
//
//  test("let с параметрами") {
//    assertEquals(
//      p("let add x y = x + y in add 1 2"),
//      Let("add", Lam("x", Lam("y", BinOp("+", Var("x"), Var("y")))), App(App(Var("add"), LitInt(1)), LitInt(2)))
//    )
//  }
//
//  test("let rec с параметрами") {
//    p("let rec fact n = if n == 0 then 1 else n * fact (n - 1) in fact 5") match
//      case LetRec("fact", Lam("n", _), _) => () // OK
//      case other => fail(s"Ожидался LetRec, получено $other")
//  }
//
//  test("if") {
//    assertEquals(
//      p("if true then 1 else 2"),
//      If(LitBool(true), LitInt(1), LitInt(2))
//    )
//  }
//
//  test("скобки") {
//    assertEquals(p("(1 + 2) * 3"), BinOp("*", BinOp("+", LitInt(1), LitInt(2)), LitInt(3)))
//  }
//
//  test("комментарии") {
//    assertEquals(p("-- comment\n42"), LitInt(42))
//    assertEquals(p("{- block -} 42"), LitInt(42))
//    assertEquals(p("{- outer {- inner -} outer -} 42"), LitInt(42))
//  }
//end ParserSpec
