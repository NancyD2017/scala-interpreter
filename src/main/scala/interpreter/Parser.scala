package interpreter

type ParseResult = (Expr, List[Token])

object Parser {

  def parse(tokens: List[Token]): Expr = {
    val (expr, rest) = parseExpr(tokens)
    rest match {
      case Token.EOF :: Nil => expr
      case other => throw new RuntimeException(s"Unexpected tokens after expression: $other")
    }
  }

  def parseAtom(tokens: List[Token]): (Expr, List[Token]) = {
    tokens match {
      case Token.NUM(n) :: rest =>
        (Expr.Num(n), rest)
      case Token.TRUE :: rest =>
        (Expr.Bool(true), rest)
      case Token.FALSE :: rest =>
        (Expr.Bool(false), rest)
      case Token.LPAREN :: rest =>
        val (inner, afterExpr) = parseExpr(rest)
        afterExpr match {
          case Token.RPAREN :: afterParen => (inner, afterParen)
          case other => throw new RuntimeException(s"Expected ')' but got $other")
        }
      case Token.IDENT(name) :: rest =>
        (Expr.Var(name), rest)
      case other =>
        throw new RuntimeException(s"Unexpected tokens in atom: $other")
    }
  }

  def parseExpr(tokens: List[Token]): ParseResult = {
    tokens match {
      case Token.LET :: Token.REC :: rest =>
        parseLetRec(rest)
      case Token.LET :: rest =>
        parseLet(rest)
      case Token.FUN :: rest =>
        parseLambda(rest)
      case Token.IF :: rest =>
        parseIf(rest)
      case _ =>
        parseCmp(tokens)
    }
  }

  def parseLetRec(tokens: List[Token]): ParseResult = {
    tokens match {
      case Token.IDENT(name) :: Token.EQ :: rest =>
        val (valueExpr, afterValue) = parseExpr(rest)
        afterValue match {
          case Token.IN :: afterIn =>
            val (bodyExpr, afterBody) = parseExpr(afterIn)
            (Expr.LetRec(name, valueExpr, bodyExpr), afterBody)
          case other =>
            throw new RuntimeException(s"Expected 'in' after let-value, got $other")
          case other =>
            throw new RuntimeException(s"Expected identifier after 'let', got $other")
        }
    }
  }


  def parseLet(tokens: List[Token]): ParseResult = {
    tokens match {
      case Token.IDENT(name) :: Token.EQ :: rest =>
        val (valueExpr, afterValue) = parseExpr(rest)
        afterValue match {
          case Token.IN :: afterIn =>
            val (bodyExpr, afterBody) = parseExpr(afterIn)
            (Expr.Let(name, valueExpr, bodyExpr), afterBody)
          case other =>
            throw new RuntimeException(s"Expected 'in' after let-value, got $other")
          case other =>
            throw new RuntimeException(s"Expected identifier after 'let', got $other")
        }
    }
  }

  def parseIf(tokens: List[Token]): (Expr, List[Token]) =
    val (condExpr, afterCond) = parseExpr(tokens)
    afterCond match
      case Token.THEN :: afterThen =>
        val (thenExpr, afterThenExpr) = parseExpr(afterThen)
        afterThenExpr match
          case Token.ELSE :: afterElse =>
            val (elseExpr, afterElseExpr) = parseExpr(afterElse)
            (Expr.If(condExpr, thenExpr, elseExpr), afterElseExpr)
          case other =>
            throw new RuntimeException(s"Expected 'else' after then-branch, got $other")
      case other =>
        throw new RuntimeException(s"Expected 'then' after if-condition, got $other")

  def parseMul(tokens: List[Token]) : (Expr, List[Token]) = {
    val (first, afterFirst) = parseApp(tokens)
    parseMulRest(first, afterFirst)
  }

  def parseMulRest(left: Expr, tokens: List[Token]): (Expr, List[Token]) = {
    tokens match {
      case Token.MULTIPLIER :: rest =>
        val (right, afterRight) = parseApp(rest)
        parseMulRest(Expr.BinOP("*", left, right), afterRight)
      case Token.DIVISOR :: rest =>
        val (right, afterRight) = parseApp(rest)
        parseMulRest(Expr.BinOP("/", left, right), afterRight)
      case _ =>
        (left, tokens)
    }
  }

  def parseAdd(tokens: List[Token]): (Expr, List[Token]) = {
    val (first, afterFirst) = parseMul(tokens)
    parseAddRest(first, afterFirst)
  }

  def parseAddRest(left: Expr, tokens: List[Token]): (Expr, List[Token]) = {
    tokens match {
      case Token.PLUS :: rest =>
        val (right, afterRight) = parseMul(rest)
        parseAddRest(Expr.BinOP("+", left, right), afterRight)
      case Token.MINUS :: rest =>
        val (right, afterRight) = parseMul(rest)
        parseAddRest(Expr.BinOP("-", left, right), afterRight)
      case _ =>
        (left, tokens)
    }
  }

  def parseCmp(tokens: List[Token]): (Expr, List[Token]) = {
    val (left, afterLeft) = parseAdd(tokens)
    afterLeft match {
      case Token.EQEQ :: rest =>
        val (right, afterRight) = parseAdd(rest)
        (Expr.BinOP("==", left, right), afterRight)
      case Token.GT :: rest =>
        val (right, afterRight) = parseAdd(rest)
        (Expr.BinOP(">", left, right), afterRight)
      case Token.LT :: rest =>
        val (right, afterRight) = parseAdd(rest)
        (Expr.BinOP("<", left, right), afterRight)
      case Token.NEQ :: rest =>
        val (right, afterRight) = parseAdd(rest)
        (Expr.BinOP("!=", left, right), afterRight)
      case _ =>
        (left, afterLeft)
    }
  }

  def parseLambda(tokens: List[Token]): (Expr, List[Token]) = {
    val (params, rest) = parseParams(tokens)
    if params.isEmpty then
      throw new RuntimeException(s"Expected at least one parameter after 'fun', got $tokens")
    rest match {
      case Token.ARROW :: afterLambda =>
        val (right, left) = parseExpr(afterLambda)
        val curried = params.foldRight(right) {(param, acc) => Expr.Lambda(param, acc)}
        (curried, left)
      case other =>
        throw new RuntimeException(s"Expected '->' after lambda parameters, got $other")
    }
  }

  def parseParams(tokens: List[Token]): (List[String], List[Token]) = {
    tokens match {
      case Token.IDENT(name) :: rest =>
        val (restParams, afterRest) = parseParams(rest)
        ((name :: restParams), afterRest)
      case _ =>
        (Nil, tokens)
    }
  }

  def parseApp(tokens: List[Token]): (Expr, List[Token]) = {
    val (left, right) = parseAtom(tokens)
    parseAppRest(left, right)
  }

  def parseAppRest(left: Expr, tokens: List[Token]): (Expr, List[Token]) = {
    tokens match {
      case t :: _ if (canStartAtom(t)) =>
        val (arg, afterArg) = parseAtom(tokens)
        parseAppRest(Expr.App(left, arg), afterArg)
      case _ =>
        (left, tokens)
    }
  }

  def canStartAtom(token: Token): Boolean = {
    token match {
      case Token.NUM(_) | Token.IDENT(_) | Token.TRUE | Token.FALSE | Token.LPAREN => true
      case _ => false
    }
  }
}