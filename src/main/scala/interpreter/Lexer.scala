package interpreter

import scala.collection.mutable.ListBuffer

object Lexer {
  val keywords: Map[String, Token] = Map(
    "let" -> Token.LET,
    "if" -> Token.IF,
    "then" -> Token.THEN,
    "else" -> Token.ELSE,
    "true" -> Token.TRUE,
    "false" -> Token.FALSE,
    "rec" -> Token.REC,
    "in" -> Token.IN,
    "fun" -> Token.FUN
  )

  def tokenize(line: String): List[Token] = {
    val tokens = ListBuffer.empty[Token]
    var pos = 0
    while (pos < line.length){
      val c = line(pos)
      c match {
        case ' ' | '\t' | '\n' =>
          pos += 1
        case '-' if pos + 1 < line.length && line(pos+1) == '>' =>
          tokens += Token.ARROW
          pos += 2
        case '!' =>
          if (pos + 1 < line.length && line(pos+1) == '=') {
            tokens += Token.NEQ
            pos += 2
          }
          else throw new RuntimeException("expected '=' after '!' but got '" + line.substring(pos + 1) + "' at position " + pos)
        case '-' =>
          tokens += Token.MINUS
          pos += 1
        case '+' =>
          tokens += Token.PLUS
          pos += 1
        case '*' =>
          tokens += Token.MULTIPLIER
          pos += 1
        case '/' =>
          tokens += Token.DIVISOR
          pos += 1
        case '(' =>
          tokens += Token.LPAREN
          pos += 1
        case ')' =>
          tokens += Token.RPAREN
          pos += 1
        case '>' =>
          tokens += Token.GT
          pos += 1
        case '<' =>
          tokens += Token.LT
          pos += 1
        case '=' =>
          if (pos + 1 < line.length && line(pos+1) == '='){
            tokens += Token.EQEQ
            pos += 2
          } else {
            tokens += Token.EQ
            pos += 1
          }
        case d if (d.isDigit) =>
          val start = pos
          while (pos < line.length && line(pos).isDigit){
            pos += 1
          }
          if pos < line.length && line(pos).isLetter then
            throw new RuntimeException("Invalid identifier name with starting digit '" + line.substring(start, pos + 1) + "...' at position " + pos)
          tokens += Token.NUM(line.substring(start, pos).toInt)
        case i if (i.isLetter) =>
          val start = pos
          while (pos < line.length && (line(pos).isLetterOrDigit || line(pos) == '_')){
            pos += 1
          }
          val word = line.substring(start, pos)
          tokens += keywords.getOrElse(word, Token.IDENT(word))
        case _ =>
          throw new RuntimeException("Unexpected character '" + c + "' at position " + pos)
      }
    }
    tokens += Token.EOF
    tokens.toList
  }
}